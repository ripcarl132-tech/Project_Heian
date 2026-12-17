package com.jjkmod.entities;

import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Shikigami invocado: sigue a su dueño, ataca a sus enemigos y desaparece con el tiempo. */
public class ShikigamiEntity extends PathfinderMob {
    private final ShikigamiKind kind;
    private UUID ownerId;

    public ShikigamiEntity(EntityType<? extends ShikigamiEntity> type, Level level, ShikigamiKind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = 0;
        if (kind.flying()) {
            this.moveControl = new FlyingMoveControl(this, 20, true);
            setNoGravity(true);
        }
    }

    public ShikigamiKind kind() {
        return kind;
    }

    public void setOwner(UUID id) {
        ownerId = id;
    }

    public static AttributeSupplier.Builder createAttributes(ShikigamiKind k) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, k.health())
                .add(Attributes.ATTACK_DAMAGE, k.damage())
                .add(Attributes.MOVEMENT_SPEED, k.speed())
                .add(Attributes.FLYING_SPEED, k.speed() * 1.5)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        // Se ejecuta antes de asignar "kind": el tipo de entidad ya existe y sirve para decidir.
        if (getType().getDescriptionId().endsWith("shikigami_nue")) {
            FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
            navigation.setCanOpenDoors(false);
            navigation.setCanFloat(true);
            return navigation;
        }
        return super.createNavigation(level);
    }

    private Player owner() {
        return ownerId == null ? null : level().getPlayerByUUID(ownerId);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(3, new FollowOwnerGoal(this));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        targetSelector.addGoal(1, new OwnerEnemiesGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (owner() == null || tickCount > kind.lifetimeSeconds() * 20)) {
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.5, getZ(), 20, 0.3, 0.4, 0.3, 0.02);
            }
            discard();
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && level() instanceof ServerLevel server) {
            if (kind == ShikigamiKind.NUE) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY(0.5), target.getZ(), 15, 0.3, 0.4, 0.3, 0.3);
            } else if (kind == ShikigamiKind.ELEPHANT) {
                target.push(0, 0.7, 0);
                server.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY(), target.getZ(), 2, 0.4, 0.1, 0.4, 0);
            }
        }
        return hit;
    }

    /** Se acerca a su dueño si se aleja demasiado. */
    private static final class FollowOwnerGoal extends Goal {
        private final ShikigamiEntity mob;

        FollowOwnerGoal(ShikigamiEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Player owner = mob.owner();
            return owner != null && mob.getTarget() == null && mob.distanceToSqr(owner) > 36;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            Player owner = mob.owner();
            if (owner == null) {
                return;
            }
            if (mob.distanceToSqr(owner) > 400) {
                mob.teleportTo(owner.getX(), owner.getY(), owner.getZ());
            } else {
                mob.getNavigation().moveTo(owner, 1.3);
            }
        }
    }

    /** Ataca a quien golpea o es golpeado por su dueño, o al enemigo más cercano. */
    private static final class OwnerEnemiesGoal extends TargetGoal {
        private final ShikigamiEntity shikigami;

        OwnerEnemiesGoal(ShikigamiEntity mob) {
            super(mob, false);
            this.shikigami = mob;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        private boolean valid(LivingEntity e, Player owner) {
            return e != null && e.isAlive() && e != owner && e != shikigami && !(e instanceof ShikigamiEntity);
        }

        @Override
        public boolean canUse() {
            Player owner = shikigami.owner();
            if (owner == null) {
                return false;
            }
            if (valid(owner.getLastHurtMob(), owner)) {
                targetMob = owner.getLastHurtMob();
                return true;
            }
            if (valid(owner.getLastHurtByMob(), owner)) {
                targetMob = owner.getLastHurtByMob();
                return true;
            }
            LivingEntity nearest = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity e : shikigami.level().getEntitiesOfClass(LivingEntity.class,
                    shikigami.getBoundingBox().inflate(12), x -> x instanceof Enemy && valid(x, owner))) {
                double d = shikigami.distanceToSqr(e);
                if (d < best) {
                    best = d;
                    nearest = e;
                }
            }
            targetMob = nearest;
            return nearest != null;
        }

        @Override
        public void start() {
            shikigami.setTarget(targetMob);
            super.start();
        }
    }
}
