package dev.spotting.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.spotting.Messages;
import dev.spotting.Rules;
import dev.spotting.Spotting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

final class ClientPlatform {
    static void registerConfigScreen(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    static void registerEvents(IEventBus forgeBus) {
        forgeBus.addListener(ClientCommands::register);
    }

    static KeyMapping register(RegisterKeyMappingsEvent event) {
        var key = new KeyMapping("key.spotting.spot", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_C, "key.categories.spotting");
        event.register(key);
        return key;
    }

    static void request() {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.isAlive() || player.isSpectator()) return;
        if (ClientSettings.SPEC.isLoaded() && ClientSettings.SWING_HAND.get()) {
            player.swing(InteractionHand.MAIN_HAND);
        }
        PacketDistributor.sendToServer(Messages.Request.INSTANCE);
    }

    static void speak(Messages.Callout voice) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        String configured = ClientSettings.SPEC.isLoaded()
                ? ClientSettings.VOICE_LANGUAGE.get().name()
                : ClientSettings.VoiceLanguage.AUTO.name();
        String lang = Rules.resolveVoiceLanguage(configured, mc.getLanguageManager().getSelected());
        if (lang == null) return;
        var sounds = mc.getSoundManager();
        String prefix = "voice/" + lang + "/";
        var key = ResourceLocation.fromNamespaceAndPath(Spotting.ID, prefix + voice.name());
        if (sounds.getSoundEvent(key) == null) {
            key = ResourceLocation.fromNamespaceAndPath(Spotting.ID, prefix + "monster");
        }
        // Vanilla uses max(1, volume) * attenuation_distance for positional audio.
        double volMul = ClientSettings.SPEC.isLoaded() ? ClientSettings.VOICE_VOLUME.get() : 1.0;
        float volume = (float) (Math.max(1f, voice.radius() / 48f) * volMul);
        float pitch = ClientSettings.SPEC.isLoaded() ? ClientSettings.VOICE_PITCH.get().floatValue() : 1.0f;
        sounds.play(new SimpleSoundInstance(SoundEvent.createVariableRangeEvent(key), SoundSource.VOICE,
                volume, pitch, RandomSource.create(), voice.x(), voice.y(), voice.z()));
    }

    static void onNotice(Messages.Notice notice) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.level == null) return;

        boolean pingEnabled = !ClientSettings.SPEC.isLoaded() || ClientSettings.TACTICAL_PING.get();
        if (pingEnabled) {
            float pingPitch = switch (notice.threat()) {
                case Rules.THREAT_BOSS -> 0.95f;
                case Rules.THREAT_HOSTILE -> 1.35f;
                case Rules.THREAT_NEUTRAL -> 1.55f;
                default -> 1.75f;
            };
            float pingVolume = notice.isSpotter() ? 0.25f : 0.16f;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(
                    SoundEvents.AMETHYST_BLOCK_CHIME, pingPitch, pingVolume));
        }

        var mode = ClientSettings.SPEC.isLoaded() ? ClientSettings.NOTICE_MODE.get() : ClientSettings.NoticeMode.CHAT;
        if (mode == ClientSettings.NoticeMode.OFF) return;

        Component spotter = Component.literal(notice.spotterName()).withStyle(ChatFormatting.WHITE);
        Component target = formatTarget(notice);
        Component message;
        if (!ClientSettings.SPEC.isLoaded() || ClientSettings.SHOW_DISTANCE_DIRECTION.get()) {
            double dx = notice.x() - player.getX();
            double dy = notice.y() - player.getY();
            double dz = notice.z() - player.getZ();
            int meters = (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
            if (dx * dx + dz * dz >= 2.25) {
                String dirKey = Rules.compassDirection(dx, dz);
                Component dir = Component.translatableWithFallback(
                        "direction.spotting." + dirKey, dirKey.toUpperCase());
                message = Component.translatableWithFallback(
                        "chat.spotting.discovered.detail",
                        "%1$s spotted %2$s (%3$sm · %4$s)",
                        spotter, target, meters, dir);
            } else {
                message = Component.translatableWithFallback(
                        "chat.spotting.discovered.distance",
                        "%1$s spotted %2$s (%3$sm)",
                        spotter, target, meters);
            }
        } else {
            message = Component.translatableWithFallback(
                    "chat.spotting.discovered",
                    "%1$s spotted %2$s",
                    spotter, target);
        }

        if (mode == ClientSettings.NoticeMode.CHAT || mode == ClientSettings.NoticeMode.BOTH) {
            player.displayClientMessage(message, false);
        }
        if (mode == ClientSettings.NoticeMode.ACTION_BAR || mode == ClientSettings.NoticeMode.BOTH) {
            player.displayClientMessage(message, true);
        }
    }

    static void onCooldown(long remainingTicks) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null) return;
        String seconds = Rules.formatCooldownSeconds(remainingTicks);
        player.displayClientMessage(
                Component.translatableWithFallback(
                        "hud.spotting.cooldown",
                        "Spotting on cooldown (%1$ss)",
                        seconds).withStyle(ChatFormatting.GRAY),
                true);
        if (!ClientSettings.SPEC.isLoaded() || ClientSettings.TACTICAL_PING.get()) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(
                    SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 0.15f));
        }
    }

    private static Component formatTarget(Messages.Notice notice) {
        Style style = Style.EMPTY
                .withColor(Rules.threatColor(notice.threat()))
                .withBold(notice.threat() == Rules.THREAT_BOSS);
        if (notice.threat() == Rules.THREAT_PLAYER) {
            return Component.literal(notice.customName()).withStyle(style);
        }
        MutableComponent species = Component.translatableWithFallback(
                notice.descriptionId(), notice.registryId());
        if (notice.customName().isEmpty()) {
            return species.withStyle(style);
        }
        return Component.literal(notice.customName())
                .append(" (")
                .append(species)
                .append(")")
                .withStyle(style);
    }
}
