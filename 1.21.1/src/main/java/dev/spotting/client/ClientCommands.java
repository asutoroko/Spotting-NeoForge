package dev.spotting.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.spotting.Messages;
import dev.spotting.Rules;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

final class ClientCommands {
    private static final List<String> MODES = List.of("auto", "zh", "en", "ja", "off");
    private static final List<String> PREVIEW_SAMPLES = List.of(
            "creeper", "zombie", "skeleton", "enderman", "ender_dragon",
            "warden", "wither", "villager", "wolf", "monster");

    private ClientCommands() {}

    static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("spotting")
                .then(Commands.literal("voice")
                        .executes(ctx -> showVoice())
                        .then(Commands.argument("language", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(MODES, builder))
                                .executes(ctx -> setVoice(StringArgumentType.getString(ctx, "language")))))
                .then(Commands.literal("preview")
                        .executes(ctx -> preview("creeper"))
                        .then(Commands.argument("target", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(PREVIEW_SAMPLES, builder))
                                .executes(ctx -> preview(StringArgumentType.getString(ctx, "target"))))));
    }

    private static int showVoice() {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        var mode = ClientSettings.SPEC.isLoaded()
                ? ClientSettings.VOICE_LANGUAGE.get()
                : ClientSettings.VoiceLanguage.AUTO;
        String active = Rules.resolveVoiceLanguage(mode.name(), mc.getLanguageManager().getSelected());
        String activeLabel = active == null ? "OFF" : active.toUpperCase(Locale.ROOT);
        mc.player.displayClientMessage(
                Component.translatableWithFallback(
                        "command.spotting.voice.current",
                        "Spotting voice: %1$s (active: %2$s)",
                        mode.name(), activeLabel).withStyle(ChatFormatting.AQUA),
                false);
        return 1;
    }

    private static int setVoice(String raw) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        ClientSettings.VoiceLanguage parsed;
        try {
            parsed = ClientSettings.VoiceLanguage.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            mc.player.displayClientMessage(
                    Component.translatableWithFallback(
                            "command.spotting.voice.invalid",
                            "Unknown voice language '%1$s'. Use: auto, zh, en, ja, off.",
                            raw).withStyle(ChatFormatting.RED),
                    false);
            return 0;
        }
        if (ClientSettings.SPEC.isLoaded()) {
            ClientSettings.VOICE_LANGUAGE.set(parsed);
            ClientSettings.SPEC.save();
        }
        String active = Rules.resolveVoiceLanguage(parsed.name(), mc.getLanguageManager().getSelected());
        String activeLabel = active == null ? "OFF" : active.toUpperCase(Locale.ROOT);
        mc.player.displayClientMessage(
                Component.translatableWithFallback(
                        "command.spotting.voice.set",
                        "Spotting voice set to %1$s (active: %2$s)",
                        parsed.name(), activeLabel).withStyle(ChatFormatting.GREEN),
                false);
        if (active != null) {
            preview("creeper");
        }
        return 1;
    }

    private static int preview(String target) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null) return 0;
        var mode = ClientSettings.SPEC.isLoaded()
                ? ClientSettings.VOICE_LANGUAGE.get()
                : ClientSettings.VoiceLanguage.AUTO;
        String active = Rules.resolveVoiceLanguage(mode.name(), mc.getLanguageManager().getSelected());
        if (active == null) {
            player.displayClientMessage(
                    Component.translatableWithFallback(
                            "command.spotting.voice.muted",
                            "Spotting voice is currently OFF. Use /spotting voice <auto|zh|en|ja> to enable it.")
                            .withStyle(ChatFormatting.YELLOW),
                    false);
            return 0;
        }
        String clean = target.toLowerCase(Locale.ROOT).trim();
        ClientPlatform.speak(new Messages.Callout(
                player.getId(), clean, player.getX(), player.getEyeY(), player.getZ(), 48));
        return 1;
    }
}
