package dev.spotting;

import com.mojang.serialization.Codec;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@Mod(Spotting.ID)
public final class Spotting {
    public static final String ID = "spotting";
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> SPOT_COUNT =
            ATTACHMENTS.register("spot_count", () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT)
                    .copyOnDeath()
                    .build());

    private final Map<UUID, Mark> marks = new HashMap<>();
    private final Map<UUID, Long> ready = new HashMap<>();
    private long tick;

    public Spotting(IEventBus bus, ModContainer container) {
        ATTACHMENTS.register(bus);
        container.registerConfig(ModConfig.Type.SERVER, Settings.SPEC);
        bus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(this::onTick);
        NeoForge.EVENT_BUS.addListener(this::onLogout);
        NeoForge.EVENT_BUS.addListener(this::onStop);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        var channel = event.registrar("3");
        channel.playToServer(Messages.Request.TYPE, Messages.Request.CODEC, (message, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) spot(player);
        });
        channel.playToClient(Messages.Outline.TYPE, Messages.Outline.CODEC,
                (message, ctx) -> Messages.onOutline.accept(message));
        channel.playToClient(Messages.Callout.TYPE, Messages.Callout.CODEC,
                (message, ctx) -> Messages.onCallout.accept(message));
        channel.playToClient(Messages.Notice.TYPE, Messages.Notice.CODEC,
                (message, ctx) -> Messages.onNotice.accept(message));
    }

    private void spot(ServerPlayer player) {
        UUID id = player.getUUID();
        if (!player.isAlive() || player.isSpectator() || tick < ready.getOrDefault(id, 0L)) return;
        // At most one ray per player per tick. A miss incurs no gameplay cooldown.
        ready.put(id, tick + 1);
        LivingEntity target = aim(player, Settings.TRACE.get());
        if (target == null) return;
        int configuredCdTicks = Settings.COOLDOWN.get() * 20;
        ready.put(id, tick + Math.max(1, configuredCdTicks));

        int totalSpots = player.getData(SPOT_COUNT) + 1;
        player.setData(SPOT_COUNT, totalSpots);
        if (totalSpots >= 100) grantAdvancement(player, "spot_100");
        if (totalSpots >= 1000) grantAdvancement(player, "spot_1000");

        byte threat = classify(target);
        Mark mark = marks.computeIfAbsent(target.getUUID(), ignored -> new Mark(target, threat));
        mark.threat = threat;
        mark.expires = tick + Settings.DURATION.get() * 20L;
        mark.sync(tick, true);
        NeoForge.EVENT_BUS.post(new Spotted(player, target, mark.viewers));

        var type = target.getType();
        var typeKey = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        String spotterName = player.getName().getString();
        String descId = target instanceof Player ? "" : type.getDescriptionId();
        String regId = typeKey.toString();
        String customName = target instanceof Player
                ? target.getName().getString()
                : (target.hasCustomName() ? target.getName().getString() : "");

        var selfNotice = new Messages.Notice(
                spotterName, true, descId, regId, customName, threat,
                target.getX(), target.getY(), target.getZ(), configuredCdTicks);
        PacketDistributor.sendToPlayer(player, selfNotice);

        var otherNotice = new Messages.Notice(
                spotterName, false, descId, regId, customName, threat,
                target.getX(), target.getY(), target.getZ(), 0);
        for (ServerPlayer viewer : mark.viewers) {
            if (viewer != player && !viewer.isRemoved()) {
                PacketDistributor.sendToPlayer(viewer, otherNotice);
            }
        }

        int radius = Settings.VOICE_RADIUS.get();
        if (radius == 0) return;
        String name = Rules.voiceName(typeKey.getNamespace(), typeKey.getPath());
        var audio = new Messages.Callout(player.getId(), name, player.getX(), player.getEyeY(), player.getZ(), radius);
        for (Player listener : player.level().players()) {
            if (listener instanceof ServerPlayer other && Rules.within(other.distanceToSqr(player), radius)) {
                PacketDistributor.sendToPlayer(other, audio);
            }
        }
    }

    private static void grantAdvancement(ServerPlayer player, String path) {
        var server = player.getServer();
        if (server == null) return;
        var holder = server.getAdvancements().get(Platform.id(path));
        if (holder == null) return;
        var progress = player.getAdvancements().getOrStartProgress(holder);
        if (!progress.isDone()) {
            player.getAdvancements().award(holder, "spot_count");
        }
    }

    static byte classify(LivingEntity target) {
        if (target instanceof Player) return Rules.THREAT_PLAYER;
        if (target.getType().is(Tags.EntityTypes.BOSSES)
                || (target instanceof Enemy && target.getMaxHealth() >= 100.0f)) {
            return Rules.THREAT_BOSS;
        }
        if (target instanceof NeutralMob neutral) {
            return neutral.isAngry() ? Rules.THREAT_HOSTILE : Rules.THREAT_NEUTRAL;
        }
        if (target instanceof Enemy || target.getType().getCategory() == MobCategory.MONSTER) {
            return Rules.THREAT_HOSTILE;
        }
        return Rules.THREAT_FRIENDLY;
    }

    // The request carries no target, coordinates or distance. The server picks the
    // closest living hit and checks the intervening blocks only when there is one.
    static LivingEntity aim(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        var bounds = new AABB(eye, end).inflate(1.0);
        double best = range * range;
        LivingEntity nearest = null;
        Vec3 impact = null;
        for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, bounds)) {
            if (entity == player || !entity.isAlive() || entity.isSpectator()
                    || entity.isInvisibleTo(player)
                    || entity instanceof ArmorStand || entity == player.getVehicle()) continue;
            var box = entity.getBoundingBox().inflate(0.1);
            var hit = box.contains(eye) ? eye : box.clip(eye, end).orElse(null);
            if (hit == null) continue;
            double distance = hit.distanceToSqr(eye);
            if (distance <= best) {
                best = distance;
                nearest = entity;
                impact = hit;
            }
        }
        if (impact == null) return null;
        var obstruction = player.level().clip(new ClipContext(eye, impact,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return obstruction.getType() == HitResult.Type.MISS ? nearest : null;
    }

    private void onTick(ServerTickEvent.Post event) {
        tick++;
        marks.values().removeIf(mark -> !mark.sync(tick, false));
        if (tick % 20 == 0) ready.values().removeIf(until -> until <= tick);
    }

    private void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            marks.values().forEach(mark -> mark.viewers.remove(player));
        }
    }

    private void onStop(ServerStoppedEvent event) {
        marks.clear();
        ready.clear();
        tick = 0;
    }

    // Fires once for a successful request, never for a viewer entering range later.
    public static final class Spotted extends Event {
        public final ServerPlayer spotter;
        public final LivingEntity target;
        public final Set<ServerPlayer> viewers;

        private Spotted(ServerPlayer spotter, LivingEntity target, Set<ServerPlayer> viewers) {
            this.spotter = spotter;
            this.target = target;
            this.viewers = Set.copyOf(viewers);
        }
    }

    private static final class Mark {
        final LivingEntity target;
        final Set<ServerPlayer> viewers = new HashSet<>();
        byte threat;
        long expires;
        int lastRadius;

        Mark(LivingEntity target, byte threat) {
            this.target = target;
            this.threat = threat;
        }

        // Keep the recipient list current even when the target moves or someone
        // joins late. Only send packets on entry, exit, refresh or expiration.
        boolean sync(long now, boolean refresh) {
            int radius = Settings.RADIUS.get();
            boolean active = expires > now && target.isAlive() && !target.isRemoved();
            boolean threatChanged = false;
            if (active) {
                byte currentThreat = classify(target);
                threatChanged = currentThreat != threat;
                threat = currentThreat;
            }
            viewers.removeIf(viewer -> {
                if (active && inRange(viewer, radius)) return false;
                if (!viewer.isRemoved()) {
                    PacketDistributor.sendToPlayer(viewer, new Messages.Outline(target.getUUID(), 0, radius, threat));
                }
                return true;
            });
            if (!active) return false;
            for (var candidate : target.level().players()) {
                if (candidate instanceof ServerPlayer viewer && inRange(viewer, radius)) {
                    if (viewers.add(viewer) || refresh || lastRadius != radius || threatChanged) {
                        PacketDistributor.sendToPlayer(viewer,
                                new Messages.Outline(target.getUUID(), (int) (expires - now), radius, threat));
                    }
                }
            }
            lastRadius = radius;
            return true;
        }

        boolean inRange(ServerPlayer viewer, int radius) {
            return !viewer.isRemoved() && viewer.level() == target.level()
                    && Rules.within(viewer.distanceToSqr(target), radius);
        }
    }
}
