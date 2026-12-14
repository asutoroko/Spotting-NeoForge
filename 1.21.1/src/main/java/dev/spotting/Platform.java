package dev.spotting;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

final class Platform {
    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Spotting.ID, path);
    }

    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(id(name));
    }
}
