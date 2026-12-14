package dev.spotting;

import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

final class WireChecks {
    static void verify() {
        check(Messages.Request.CODEC, Messages.Request.INSTANCE);
        UUID id = UUID.randomUUID();
        check(Messages.Outline.CODEC, new Messages.Outline(id, 300, 500, Rules.THREAT_HOSTILE));
        check(Messages.Outline.CODEC, new Messages.Outline(id, 0, 500, Rules.THREAT_BOSS));
        check(Messages.Callout.CODEC, new Messages.Callout(42, "creeper", 10.5, 72.625, -40.25, 48));
        check(Messages.Notice.CODEC, new Messages.Notice(
                "Alex", true, "entity.minecraft.creeper", "minecraft:creeper", "",
                Rules.THREAT_HOSTILE, 12.5, 64.0, -8.25, 40));
    }

    private static <T> void check(StreamCodec<FriendlyByteBuf, T> codec, T value) {
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            codec.encode(buf, value);
            if (!value.equals(codec.decode(buf)) || buf.isReadable()) {
                throw new AssertionError("Invalid payload round trip: " + value);
            }
        } finally {
            buf.release();
        }
    }
}
