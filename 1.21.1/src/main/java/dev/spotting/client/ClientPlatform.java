package dev.spotting.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.spotting.Messages;
import dev.spotting.Rules;
import dev.spotting.Spotting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

final class ClientPlatform {
    static KeyMapping register(RegisterKeyMappingsEvent event) {
        var key = new KeyMapping("key.spotting.spot", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_C, "key.categories.spotting");
        event.register(key);
        return key;
    }

    static void request() {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.isAlive() || player.isSpectator()) return;
        player.swing(InteractionHand.MAIN_HAND);
        PacketDistributor.sendToServer(Messages.Request.INSTANCE);
    }

    static void speak(Messages.Callout voice) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        String lang = Rules.voiceLanguage(mc.getLanguageManager().getSelected(), false);
        var sounds = mc.getSoundManager();
        String prefix = "voice/" + lang + "/";
        var key = ResourceLocation.fromNamespaceAndPath(Spotting.ID, prefix + voice.name());
        if (sounds.getSoundEvent(key) == null) {
            key = ResourceLocation.fromNamespaceAndPath(Spotting.ID, prefix + "monster");
        }
        // Vanilla uses max(1, volume) * attenuation_distance for positional audio.
        sounds.play(new SimpleSoundInstance(SoundEvent.createVariableRangeEvent(key), SoundSource.VOICE,
                Math.max(1f, voice.radius() / 48f), 1f, RandomSource.create(), voice.x(), voice.y(), voice.z()));
    }
}
