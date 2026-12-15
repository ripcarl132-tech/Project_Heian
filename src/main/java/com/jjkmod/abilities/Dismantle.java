package com.jjkmod.abilities;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Corte en forma de media luna que viaja hacia donde mira el jugador. */
final class Dismantle {
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.9f, 0.05f, 0.15f), 1.1f);
    private static final DustParticleOptions BLACK = new DustParticleOptions(new Vector3f(0.02f, 0f, 0f), 1.3f);
    private static final List<Slash> ACTIVE = new ArrayList<>();

    private static final class Slash {
        ServerPlayer owner;
        ServerLevel level;
        Vec3 pos;
        Vec3 dir;
        float damage;
        int age;
    }

    static void cast(ServerPlayer player, float damage) {
        Slash slash = new Slash();
        slash.owner = player;
        slash.level = player.serverLevel();
        slash.pos = player.getEyePosition().add(0, -0.2, 0);
        slash.dir = player.getLookAngle();
        slash.damage = damage;
        ACTIVE.add(slash);
        player.swing(InteractionHand.MAIN_HAND, true);
        slash.level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1f, 0.6f);
    }

    static void tick() {
        Iterator<Slash> it = ACTIVE.iterator();
        while (it.hasNext()) {
            if (!advance(it.next())) {
                it.remove();
            }
        }
    }

    private static boolean advance(Slash s) {
        Vec3 next = s.pos.add(s.dir.scale(1.6));
        if (++s.age > 12 || !s.level.isLoaded(BlockPos.containing(next))
                || s.level.getBlockState(BlockPos.containing(next)).blocksMotion()) {
            return false;
        }
        Vec3 side = s.dir.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(s.dir);
        for (int i = -8; i <= 8; i++) {
            double t = i / 8.0;
            Vec3 p = next.add(side.scale(t)).add(up.scale(t * 0.8)).subtract(s.dir.scale(t * t * 0.9));
            s.level.sendParticles(Math.abs(i) < 5 ? BLACK : RED, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            s.level.sendParticles(RED, p.x - s.dir.x * 0.2, p.y - s.dir.y * 0.2, p.z - s.dir.z * 0.2, 1, 0, 0, 0, 0);
        }
        for (LivingEntity target : s.level.getEntitiesOfClass(LivingEntity.class,
                new AABB(s.pos, next).inflate(0.8), e -> e != s.owner && e.isAlive())) {
            target.hurt(s.owner.damageSources().playerAttack(s.owner), s.damage);
            s.level.sendParticles(ParticleTypes.SWEEP_ATTACK,
                    target.getX(), target.getY(0.5), target.getZ(), 3, 0.3, 0.3, 0.3, 0);
            return false;
        }
        s.pos = next;
        return true;
    }
}
