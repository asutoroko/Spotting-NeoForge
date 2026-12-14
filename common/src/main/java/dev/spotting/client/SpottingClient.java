package dev.spotting.client;

import dev.spotting.Messages;
import dev.spotting.Rules;
import dev.spotting.Spotting;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Spotting.ID, dist = Dist.CLIENT)
public final class SpottingClient {
    private record Visible(long expires, int radius, byte threat) {}
    private static final Map<UUID, Visible> marks = new HashMap<>();
    private static long clock;
    private static long cooldownUntil;
    private static long lastCooldownBeep = -20;
    private KeyMapping spot;

    public SpottingClient(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientSettings.SPEC);
        ClientPlatform.registerConfigScreen(container);
        ClientPlatform.registerEvents(NeoForge.EVENT_BUS);
        bus.addListener(this::keys);
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::logout);
        Messages.onOutline = message -> {
            if (message.ticks() <= 0) marks.remove(message.target());
            else marks.put(message.target(), new Visible(clock + message.ticks(), message.radius(), message.threat()));
        };
        Messages.onCallout = ClientPlatform::speak;
        Messages.onNotice = notice -> {
            if (notice.isSpotter() && notice.cooldownTicks() > 1) {
                cooldownUntil = clock + notice.cooldownTicks();
            }
            ClientPlatform.onNotice(notice);
        };
    }

    private void keys(RegisterKeyMappingsEvent event) {
        spot = ClientPlatform.register(event);
    }

    private void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (!mc.isPaused() && mc.level != null) {
            clock++;
            if (!marks.isEmpty()) marks.values().removeIf(v -> v.expires <= clock);
        }
        if (spot == null) return;
        boolean clicked = false;
        while (spot.consumeClick()) {
            clicked = true;
        }
        if (clicked && mc.screen == null && mc.player != null && mc.level != null && !mc.isPaused()) {
            if (clock < cooldownUntil) {
                boolean playBeep = clock - lastCooldownBeep >= 8;
                if (playBeep) lastCooldownBeep = clock;
                ClientPlatform.onCooldown(cooldownUntil - clock, playBeep);
            } else {
                ClientPlatform.request();
            }
        }
    }

    private void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        marks.clear();
        clock = 0;
        cooldownUntil = 0;
        lastCooldownBeep = -20;
        ClientPlatform.reset();
    }

    public static boolean glowing(Entity target) {
        return activeMark(target) != null;
    }

    public static int outlineColor(Entity target) {
        if (marks.isEmpty() || !ClientSettings.SPEC.isLoaded() || !ClientSettings.COLORED_OUTLINE.get()) return -1;
        var mark = activeMark(target);
        return mark == null ? -1 : Rules.threatColor(mark.threat);
    }

    private static Visible activeMark(Entity target) {
        if (marks.isEmpty() || target == null || !target.isAlive()) return null;
        var mark = marks.get(target.getUUID());
        var player = Minecraft.getInstance().player;
        if (mark != null && player != null && target.level() == player.level()
                && Rules.within(player.distanceToSqr(target), mark.radius)) {
            return mark;
        }
        return null;
    }
}
