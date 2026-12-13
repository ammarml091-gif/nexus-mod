package com.wirakilat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class Skills {
    private static final int[] COOLDOWN = {20, 30, 60, 40, 40, 300, 160};
    private static final Map<UUID, long[]> READY = new HashMap<>();
    private static final DustParticleOptions PURPLE = new DustParticleOptions(0x9B3CFF, 1.4F);

    static void use(ServerPlayer p, int skill) {
        if (skill < 0 || skill >= COOLDOWN.length || p.isSpectator() || !p.isAlive()) return;
        if (!NexusMod.fullSet(p)) {
            say(p, "Wear the full Nexus Armor first");
            return;
        }
        ServerLevel s = p.serverLevel();
        long now = s.getServer().getTickCount();
        long[] ready = READY.computeIfAbsent(p.getUUID(), id -> new long[COOLDOWN.length]);
        // tick server bermula semula dari 0 bila world dibuka semula
        if (now < ready[skill] && ready[skill] - now <= COOLDOWN[skill]) {
            say(p, "Cooldown " + ((ready[skill] - now) / 20 + 1) + "s");
            return;
        }
        ready[skill] = now + COOLDOWN[skill];
        switch (skill) {
            case 0 -> cannon(s, p);
            case 1 -> slash(s, p);
            case 2 -> vortex(s, p);
            case 3 -> blink(s, p);
            case 4 -> thunder(s, p);
            case 5 -> guard(p);
            case 6 -> gravity(s, p);
        }
    }

    private static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    private static List<LivingEntity> near(ServerLevel s, ServerPlayer p, Vec3 at, double radius) {
        return s.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), e -> e != p);
    }

    private static void hurt(ServerLevel s, ServerPlayer p, LivingEntity e, float amount) {
        e.hurtServer(s, s.damageSources().indirectMagic(p, p), amount);
    }

    private static void dust(ServerLevel s, Vec3 at, int count, double spread) {
        s.sendParticles(PURPLE, at.x, at.y, at.z, count, spread, spread, spread, 0);
    }

    private static void cannon(ServerLevel s, ServerPlayer p) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        for (double d = 1; d <= 32; d += 0.25) {
            Vec3 at = eye.add(look.scale(d));
            if (!s.getBlockState(BlockPos.containing(at)).canBeReplaced()) break;
            dust(s, at.add(0, -0.2, 0), 3, 0.02);
            for (LivingEntity e : near(s, p, at, 0.6)) hurt(s, p, e, 8.0F);
        }
    }

    private static void slash(ServerLevel s, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 side = new Vec3(-look.z, 0, look.x).normalize();
        for (double d = 2; d <= 9; d += 1) {
            for (double w = -2; w <= 2; w += 0.4) {
                dust(s, p.getEyePosition().add(look.scale(d - w * w * 0.25)).add(side.scale(w)).add(0, -0.3, 0), 1, 0);
            }
            for (LivingEntity e : near(s, p, p.getEyePosition().add(look.scale(d)), 1.6)) hurt(s, p, e, 7.0F);
        }
    }

    private static void vortex(ServerLevel s, ServerPlayer p) {
        Vec3 at = p.pick(16, 1.0F, false).getLocation().subtract(p.getLookAngle());
        dust(s, at.add(0, 1, 0), 200, 1.2);
        s.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1, at.z, 150, 0.5, 0.5, 0.5, 0.3);
        for (LivingEntity e : near(s, p, at, 8)) {
            e.setDeltaMovement(at.subtract(e.position()).normalize().scale(1.1).add(0, 0.25, 0));
            e.hurtMarked = true;
            hurt(s, p, e, 6.0F);
        }
    }

    private static void blink(ServerLevel s, ServerPlayer p) {
        Vec3 at = p.pick(24, 1.0F, false).getLocation().subtract(p.getLookAngle());
        dust(s, p.position().add(0, 1, 0), 60, 0.5);
        p.teleportTo(at.x, at.y, at.z);
        p.resetFallDistance();
        dust(s, at.add(0, 1, 0), 60, 0.5);
    }

    private static void thunder(ServerLevel s, ServerPlayer p) {
        HitResult hit = p.pick(48, 1.0F, false);
        if (hit.getType() == HitResult.Type.MISS) return;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(s, EntitySpawnReason.TRIGGERED);
        if (bolt == null) return;
        bolt.moveTo(hit.getLocation());
        s.addFreshEntity(bolt);
    }

    private static void guard(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 4));
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 2));
        say(p, "Void Guard active");
    }

    private static void gravity(ServerLevel s, ServerPlayer p) {
        for (LivingEntity e : near(s, p, p.position(), 10)) {
            e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 2));
            dust(s, e.position().add(0, 1, 0), 30, 0.4);
        }
    }
}
