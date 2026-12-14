package dev.spotting;

import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class Messages {
    private Messages() {}

    // Bound only by the physical client. No Minecraft client types on the server.
    public static Consumer<Outline> onOutline = ignored -> {};
    public static Consumer<Callout> onCallout = ignored -> {};
    public static Consumer<Notice> onNotice = ignored -> {};

    public record Request() implements CustomPacketPayload {
        public static final Request INSTANCE = new Request();
        static final Type<Request> TYPE = Platform.type("spot");
        static final StreamCodec<FriendlyByteBuf, Request> CODEC = StreamCodec.unit(INSTANCE);
        public Type<Request> type() { return TYPE; }
    }

    public record Outline(UUID target, int ticks, int radius, byte threat) implements CustomPacketPayload {
        static final Type<Outline> TYPE = Platform.type("outline");
        static final StreamCodec<FriendlyByteBuf, Outline> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUUID(p.target);
                    buf.writeVarInt(p.ticks);
                    buf.writeVarInt(p.radius);
                    buf.writeByte(p.threat);
                },
                buf -> new Outline(buf.readUUID(), buf.readVarInt(), buf.readVarInt(), buf.readByte()));
        public Type<Outline> type() { return TYPE; }
    }

    public record Callout(int spotterId, String name, double x, double y, double z, int radius) implements CustomPacketPayload {
        static final Type<Callout> TYPE = Platform.type("callout");
        static final StreamCodec<FriendlyByteBuf, Callout> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.spotterId);
                    buf.writeUtf(p.name);
                    buf.writeDouble(p.x);
                    buf.writeDouble(p.y);
                    buf.writeDouble(p.z);
                    buf.writeVarInt(p.radius);
                },
                buf -> new Callout(buf.readVarInt(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt()));
        public Type<Callout> type() { return TYPE; }
    }

    public record Notice(
            String spotterName,
            boolean isSpotter,
            String descriptionId,
            String registryId,
            String customName,
            byte threat,
            double x,
            double y,
            double z,
            int cooldownTicks
    ) implements CustomPacketPayload {
        static final Type<Notice> TYPE = Platform.type("notice");
        static final StreamCodec<FriendlyByteBuf, Notice> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUtf(p.spotterName);
                    buf.writeBoolean(p.isSpotter);
                    buf.writeUtf(p.descriptionId);
                    buf.writeUtf(p.registryId);
                    buf.writeUtf(p.customName);
                    buf.writeByte(p.threat);
                    buf.writeDouble(p.x);
                    buf.writeDouble(p.y);
                    buf.writeDouble(p.z);
                    buf.writeVarInt(p.cooldownTicks);
                },
                buf -> new Notice(
                        buf.readUtf(),
                        buf.readBoolean(),
                        buf.readUtf(),
                        buf.readUtf(),
                        buf.readUtf(),
                        buf.readByte(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readVarInt()));
        public Type<Notice> type() { return TYPE; }
    }
}
