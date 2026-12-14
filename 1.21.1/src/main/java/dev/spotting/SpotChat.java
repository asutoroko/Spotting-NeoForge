package dev.spotting;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = Spotting.ID)
public final class SpotChat {
    private SpotChat() {}

    @SubscribeEvent
    public static void announce(Spotting.Spotted event) {
        Component message = Component.translatableWithFallback(
                "chat.spotting.discovered", "%1$s spotted %2$s",
                event.spotter.getName(), targetName(event.target));
        event.spotter.sendSystemMessage(message);
        for (ServerPlayer viewer : event.viewers) {
            if (viewer != event.spotter) viewer.sendSystemMessage(message);
        }
    }

    private static Component targetName(LivingEntity target) {
        if (target instanceof Player) return target.getName();
        var type = target.getType();
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        // Resolve the species in each listener's language, even for modded entities.
        var species = Component.translatableWithFallback(type.getDescriptionId(), id.toString());
        if (!target.hasCustomName()) return species;
        return target.getName().copy().append(" (").append(species).append(")");
    }
}
