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
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Spotting.ID, dist = Dist.CLIENT)
public final class SpottingClient {
    private record Visible(long expires, int radius) {}
    private static final Map<UUID, Visible> marks = new HashMap<>();
    private static long clock;
    private KeyMapping spot;

    public SpottingClient(IEventBus bus) {
        bus.addListener(this::keys);
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::logout);
        Messages.onOutline = message -> {
            if (message.ticks() <= 0) marks.remove(message.target());
            else marks.put(message.target(), new Visible(clock + message.ticks(), message.radius()));
        };
        Messages.onCallout = ClientPlatform::speak;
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
        while (spot.consumeClick()) {
            if (mc.screen == null && mc.player != null && mc.level != null && !mc.isPaused()) {
                ClientPlatform.request();
            }
        }
    }

    private void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        marks.clear();
        clock = 0;
    }

    public static boolean glowing(Entity target) {
        if (marks.isEmpty() || !target.isAlive()) return false;
        var mark = marks.get(target.getUUID());
        var player = Minecraft.getInstance().player;
        return mark != null && player != null && target.level() == player.level()
                && Rules.within(player.distanceToSqr(target), mark.radius);
    }
}
