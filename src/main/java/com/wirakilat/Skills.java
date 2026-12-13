package com.wirakilat;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class Skills {
    private static final int[] COOLDOWN = {20, 30, 60, 40, 40, 300, 160};
    private static final Map<UUID, long[]> READY = new HashMap<>();
    private static final Map<UUID, Long> GUARD = new HashMap<>();
    private static final Map<LivingEntity, Integer> LIFTED = new HashMap<>();

    static void register() {
        // Perisai sendiri: batalkan serangan selagi aktif (bukan potion)
        MinecraftForge.EVENT_BUS.addListener((LivingAttackEvent event) -> {
            if (!(event.getEntity() instanceof ServerPlayer p)) return;
            Long end = GUARD.get(p.getUUID());
            if (end != null && p.server.getTickCount() < end
                    && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setCanceled(true);
            }
        });
        // Graviti sendiri: angkat musuh, kemudian hempas ke bawah
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || LIFTED.isEmpty()) return;
            var iterator = LIFTED.entrySet().iterator();
            while (iterator.hasNext()) {
                var entry = iterator.next();
                LivingEntity e = entry.getKey();
                int left = entry.getValue() - 1;
                if (e.isAlive() && left > 0) {
                    e.setDeltaMovement(0, left > 30 ? 0.18 : 0.0, 0);
                    e.hurtMarked = true;
                    entry.setValue(left);
                } else {
                    if (e.isAlive()) {
                        e.setDeltaMovement(0, -1.6, 0);
                        e.hurtMarked = true;
                    }
                    iterator.remove();
                }
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            READY.clear();
            GUARD.clear();
            LIFTED.clear();
        });
    }

    static void use(ServerPlayer p, int skill) {
        if (skill < 0 || skill >= COOLDOWN.length || p.isSpectator() || !p.isAlive()) return;
        if (!NexusMod.fullSet(p)) {
            say(p, "Wear the full Nexus Armor first");
            return;
        }
        long now = p.server.getTickCount();
        long[] ready = READY.computeIfAbsent(p.getUUID(), id -> new long[COOLDOWN.length]);
        if (now < ready[skill]) {
            say(p, "Cooldown " + ((ready[skill] - now) / 20 + 1) + "s");
            return;
        }
        ready[skill] = now + COOLDOWN[skill];
        ServerLevel s = p.serverLevel();
        switch (skill) {
            case 0 -> cannon(s, p);
            case 1 -> slash(s, p);
            case 2 -> vortex(s, p);
            case 3 -> blink(s, p);
            case 4 -> thunder(s, p);
            case 5 -> guard(s, p);
            case 6 -> gravity(s, p);
        }
    }

    private static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    private static void sound(ServerLevel s, ServerPlayer p, SoundEvent sound, float pitch) {
        s.playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
    }

    private static List<LivingEntity> near(ServerLevel s, ServerPlayer p, AABB box) {
        return s.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive());
    }

    private static void hurt(ServerLevel s, ServerPlayer p, LivingEntity e, float amount) {
        e.hurt(s.damageSources().indirectMagic(p, p), amount);
    }

    private static Vec3 aim(ServerPlayer p, double range) {
        return p.pick(range, 1.0F, false).getLocation();
    }

    private static void cannon(ServerLevel s, ServerPlayer p) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 end = eye;
        for (double d = 1; d <= 32; d += 0.5) {
            Vec3 at = eye.add(look.scale(d));
            if (!s.getBlockState(BlockPos.containing(at)).canBeReplaced()) break;
            end = at;
        }
        // Satu carian sahaja, kemudian periksa siapa yang dilalui pancaran
        for (LivingEntity e : near(s, p, new AABB(eye, end).inflate(1))) {
            if (e.getBoundingBox().inflate(0.4).clip(eye, end).isPresent()) hurt(s, p, e, 8.0F);
        }
        Net.fx(p, new Net.FxPacket(0, eye.add(0, -0.3, 0), end, p.getId(), 8));
        sound(s, p, SoundEvents.BEACON_POWER_SELECT, 1.8F);
    }

    private static void slash(ServerLevel s, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 eye = p.getEyePosition();
        for (LivingEntity e : near(s, p, p.getBoundingBox().inflate(8))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() <= 8 && to.normalize().dot(look) > 0.7) hurt(s, p, e, 7.0F);
        }
        Net.fx(p, new Net.FxPacket(1, eye.add(0, -0.4, 0), look, p.getId(), 7));
        sound(s, p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F);
    }

    private static void vortex(ServerLevel s, ServerPlayer p) {
        Vec3 at = aim(p, 16).subtract(p.getLookAngle()).add(0, 1, 0);
        for (LivingEntity e : near(s, p, new AABB(at, at).inflate(7))) {
            hurt(s, p, e, 6.0F);
            e.setDeltaMovement(at.subtract(e.position()).normalize().scale(1.1).add(0, 0.25, 0));
            e.hurtMarked = true;
        }
        Net.fx(p, new Net.FxPacket(2, at, at, p.getId(), 24));
        sound(s, p, SoundEvents.ENDERMAN_TELEPORT, 0.5F);
    }

    private static void blink(ServerLevel s, ServerPlayer p) {
        Vec3 from = p.position();
        Vec3 to = aim(p, 24).subtract(p.getLookAngle());
        p.teleportTo(to.x, to.y, to.z);
        p.resetFallDistance();
        Net.fx(p, new Net.FxPacket(3, from, to, p.getId(), 10));
        sound(s, p, SoundEvents.ENDERMAN_TELEPORT, 1.4F);
    }

    private static void thunder(ServerLevel s, ServerPlayer p) {
        Vec3 at = aim(p, 48);
        for (LivingEntity e : near(s, p, new AABB(at, at).inflate(3))) hurt(s, p, e, 12.0F);
        Net.fx(p, new Net.FxPacket(4, at.add(0, 20, 0), at, p.getId(), 10));
        s.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.6F, 1.5F);
    }

    private static void guard(ServerLevel s, ServerPlayer p) {
        GUARD.put(p.getUUID(), (long) p.server.getTickCount() + 120);
        Net.fx(p, new Net.FxPacket(5, p.position(), p.position(), p.getId(), 120));
        sound(s, p, SoundEvents.BEACON_ACTIVATE, 1.5F);
        say(p, "Void Guard active");
    }

    private static void gravity(ServerLevel s, ServerPlayer p) {
        for (LivingEntity e : near(s, p, p.getBoundingBox().inflate(10))) LIFTED.put(e, 50);
        Net.fx(p, new Net.FxPacket(6, p.position(), p.position(), p.getId(), 20));
        sound(s, p, SoundEvents.BEACON_DEACTIVATE, 0.6F);
    }
}
