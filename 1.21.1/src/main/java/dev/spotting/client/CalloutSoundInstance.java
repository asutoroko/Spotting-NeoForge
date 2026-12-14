package dev.spotting.client;

import dev.spotting.Rules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * 3D positional callout sound that tracks the spotter's live eye position every tick
 * so moving teammates' voices stay attached to them with smooth, balanced attenuation.
 */
final class CalloutSoundInstance extends AbstractTickableSoundInstance {
    private static final int MAX_TICKS = 100;

    private final ClientLevel level;
    private final int spotterId;
    private final int radius;
    private final double volumeMultiplier;
    private int ageTicks;

    CalloutSoundInstance(
            ResourceLocation location,
            ClientLevel level,
            int spotterId,
            double fallbackX,
            double fallbackY,
            double fallbackZ,
            int radius,
            double volumeMultiplier,
            float pitch) {
        super(SoundEvent.createVariableRangeEvent(location), SoundSource.VOICE, RandomSource.create());
        this.level = level;
        this.spotterId = spotterId;
        this.radius = radius;
        this.volumeMultiplier = volumeMultiplier;
        this.pitch = pitch;
        this.looping = false;
        this.delay = 0;
        // Keep 3D stereo direction (relative = false) while applying our calibrated
        // distance rolloff curve instead of OpenAL's harsh 0m spike / fixed 48m clamp.
        this.relative = false;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.x = fallbackX;
        this.y = fallbackY;
        this.z = fallbackZ;
        updatePositionAndVolume();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        var mc = Minecraft.getInstance();
        if (mc.level != level || mc.player == null || ++ageTicks > MAX_TICKS) {
            stop();
            return;
        }
        updatePositionAndVolume();
    }

    private void updatePositionAndVolume() {
        Entity spotter = level.getEntity(spotterId);
        if (spotter != null && !spotter.isRemoved()) {
            this.x = spotter.getX();
            this.y = spotter.getEyeY();
            this.z = spotter.getZ();
        }
        var listener = Minecraft.getInstance().player;
        if (listener != null) {
            double distance = listener.getEyePosition().distanceTo(new Vec3(this.x, this.y, this.z));
            this.volume = Rules.teammateVoiceVolume(distance, radius, volumeMultiplier);
        }
    }
}
