package dev.spotting.mixin;

import dev.spotting.client.SpottingClient;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class OutlineColorMixin {
    @Inject(method = "getTeamColor", at = @At("RETURN"), cancellable = true)
    private void spotting$teamColor(CallbackInfoReturnable<Integer> result) {
        Entity self = (Entity) (Object) this;
        // Guard against integrated server threads touching client state in singleplayer.
        if (self.level() != null && self.level().isClientSide() && self.getTeam() == null) {
            int color = SpottingClient.outlineColor(self);
            if (color >= 0) result.setReturnValue(color);
        }
    }
}
