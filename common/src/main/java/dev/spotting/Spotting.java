package dev.spotting;

import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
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
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Spotting.ID)
public final class Spotting {
    public static final String ID = "spotting";
    private final Map<UUID, Mark> marks = new HashMap<>();
    private final Map<UUID, Long> ready = new HashMap<>();
    private long tick;

    public Spotting(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, Settings.SPEC);
        bus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(this::onTick);
        NeoForge.EVENT_BUS.addListener(this::onLogout);
        NeoForge.EVENT_BUS.addListener(this::onStop);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        var channel = event.registrar("1");
        channel.playToServer(Messages.Request.TYPE, Messages.Request.CODEC, (message, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) spot(player);
        });
        channel.playToClient(Messages.Outline.TYPE, Messages.Outline.CODEC,
                (message, ctx) -> Messages.onOutline.accept(message));
        channel.playToClient(Messages.Callout.TYPE, Messages.Callout.CODEC,
                (message, ctx) -> Messages.onCallout.accept(message));
    }

    private void spot(ServerPlayer player) {
        UUID id = player.getUUID();
        if (!player.isAlive() || player.isSpectator() || tick < ready.getOrDefault(id, 0L)) return;
        // At most one ray per player per tick. A miss incurs no gameplay cooldown.
        ready.put(id, tick + 1);
        LivingEntity target = aim(player, Settings.TRACE.get());
        if (target == null) return;
        ready.put(id, tick + Math.max(1, Settings.COOLDOWN.get() * 20));

        Mark mark = marks.computeIfAbsent(target.getUUID(), ignored -> new Mark(target));
        mark.expires = tick + Settings.DURATION.get() * 20L;
        mark.sync(tick, true);
        NeoForge.EVENT_BUS.post(new Spotted(player, target, mark.viewers));

        int radius = Settings.VOICE_RADIUS.get();
        if (radius == 0) return;
        var type = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
        String name = Rules.voiceName(type.getNamespace(), type.getPath());
        var audio = new Messages.Callout(name, player.getX(), player.getEyeY(), player.getZ(), radius);
        for (Player listener : player.level().players()) {
            if (listener instanceof ServerPlayer other && Rules.within(other.distanceToSqr(player), radius)) {
                PacketDistributor.sendToPlayer(other, audio);
            }
        }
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
        long expires;
        int lastRadius;

        Mark(LivingEntity target) { this.target = target; }

        // Keep the recipient list current even when the target moves or someone
        // joins late. Only send packets on entry, exit, refresh or expiration.
        boolean sync(long now, boolean refresh) {
            int radius = Settings.RADIUS.get();
            boolean active = expires > now && target.isAlive() && !target.isRemoved();
            viewers.removeIf(viewer -> {
                if (active && inRange(viewer, radius)) return false;
                if (!viewer.isRemoved()) {
                    PacketDistributor.sendToPlayer(viewer, new Messages.Outline(target.getUUID(), 0, radius));
                }
                return true;
            });
            if (!active) return false;
            for (var candidate : target.level().players()) {
                if (candidate instanceof ServerPlayer viewer && inRange(viewer, radius)) {
                    if (viewers.add(viewer) || refresh || lastRadius != radius) {
                        PacketDistributor.sendToPlayer(viewer,
                                new Messages.Outline(target.getUUID(), (int) (expires - now), radius));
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
