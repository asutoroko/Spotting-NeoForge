package dev.spotting.mixin;

import dev.spotting.client.SpottingClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class GlowMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("RETURN"), cancellable = true)
    private void spotting$outline(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() && SpottingClient.glowing(entity)) result.setReturnValue(true);
    }
}
