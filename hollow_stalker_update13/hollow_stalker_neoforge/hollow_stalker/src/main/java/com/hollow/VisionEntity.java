package com.hollow;

import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

// A hallucination only one player can see. It stands, sometimes walks closer, and does nothing.
public class VisionEntity extends PathfinderMob {
    private static final int LENGTH = 300;   // 15 seconds
    private UUID watched;

    public VisionEntity(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20)
            .add(Attributes.MOVEMENT_SPEED, 0.17).add(Attributes.STEP_HEIGHT, 1.1);
    }

    static void begin(ServerPlayer player, Vec3 near) {
        player.addEffect(new MobEffectInstance(HollowMod.VISION, LENGTH, 0, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, LENGTH, 4, false, false, false));
        player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2, 0.6F);
        VisionEntity vision = HollowMod.VISION_NPC.get().create(player.serverLevel());
        if (vision == null) return;
        vision.moveTo(near.x, near.y, near.z, 0, 0);
        vision.watched = player.getUUID();
        player.serverLevel().addFreshEntity(vision);
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) { return player.getUUID().equals(watched); }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        var player = watched == null ? null : level().getPlayerByUUID(watched);
        if (player == null || tickCount >= LENGTH) { discard(); return; }
        getLookControl().setLookAt(player, 90, 90);
        boolean walking = (tickCount / 60) % 2 == 1 && distanceTo(player) > 3;
        if (walking) getNavigation().moveTo(player, 1.0);
        else getNavigation().stop();
    }

    @Override public boolean hurt(DamageSource source, float amount) { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity entity) {}
    @Override public boolean shouldBeSaved() { return false; }
}
