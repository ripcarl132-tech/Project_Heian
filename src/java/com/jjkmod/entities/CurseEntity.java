package com.jjkmod.entities;

import com.jjkmod.abilities.TechniqueDamage;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.phys.Vec3;

/** Maldición: persigue, ataca cuerpo a cuerpo y, desde el grado 2, lanza ráfagas de energía. */
public class CurseEntity extends Monster {
    private final CurseGrade grade;

    public CurseEntity(EntityType<? extends CurseEntity> type, Level level, CurseGrade grade) {
        super(type, level);
        this.grade = grade;
        this.xpReward = 0;
    }

    public CurseGrade grade() {
        return grade;
    }

    public static AttributeSupplier.Builder createAttributes(CurseGrade g) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, g.health())
                .add(Attributes.ATTACK_DAMAGE, g.damage())
                .add(Attributes.MOVEMENT_SPEED, g.speed())
                .add(Attributes.FOLLOW_RANGE, 24 + g.ordinal() * 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, g.knockbackResistance());
    }

    public static boolean checkSpawn(EntityType<? extends CurseEntity> type, ServerLevelAccessor level,
                                     MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!Monster.checkMonsterSpawnRules(type, level, reason, pos, random)) {
            return false;
        }
        for (CurseGrade g : CurseGrade.values()) {
            if (BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath().equals(g.id())) {
                return random.nextInt(g.rarity()) == 0;
            }
        }
        return true;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        if (grade.ordinal() >= CurseGrade.GRADE_2.ordinal()) {
            goalSelector.addGoal(2, new BlastGoal(this));
        }
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && source.getEntity() instanceof Player) {
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, grade.ordinal() >= 2 ? 1 : 0));
        }
        return hurt;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && grade.ordinal() >= CurseGrade.GRADE_1.ordinal() && level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY(), target.getZ(), 2, 0.5, 0.2, 0.5, 0);
            for (LivingEntity near : server.getEntitiesOfClass(LivingEntity.class,
                    target.getBoundingBox().inflate(3), e -> e != this && e != target && e instanceof Player)) {
                TechniqueDamage.hurt(near, damageSources().mobAttack(this), (float) grade.damage() * 0.5f);
                near.push(0, 0.5, 0);
            }
        }
        return hit;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && random.nextInt(3) == 0) {
            level().addParticle(grade.ordinal() >= 2 ? ParticleTypes.DRAGON_BREATH : ParticleTypes.SMOKE,
                    getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0, 0.02, 0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    /** Ráfaga de energía maldita con aviso previo. */
    private static final class BlastGoal extends Goal {
        private final CurseEntity mob;
        private int windup;
        private int cooldown = 40;

        BlastGoal(CurseEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = mob.getTarget();
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            return target != null && target.isAlive() && mob.hasLineOfSight(target)
                    && mob.distanceToSqr(target) > 16 && mob.distanceToSqr(target) < 17 * 17;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.getTarget() != null && windup < 20;
        }

        @Override
        public void start() {
            windup = 0;
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null || !(mob.level() instanceof ServerLevel level)) {
                return;
            }
            mob.getLookControl().setLookAt(target, 30, 30);
            windup++;
            level.sendParticles(ParticleTypes.DRAGON_BREATH, mob.getX(), mob.getEyeY(), mob.getZ(), 2, 0.3, 0.3, 0.3, 0.01);
            if (windup == 20) {
                Vec3 from = mob.getEyePosition();
                Vec3 to = target.getEyePosition();
                for (int i = 0; i <= 12; i++) {
                    Vec3 p = from.lerp(to, i / 12.0);
                    level.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0);
                    level.sendParticles(ParticleTypes.DRAGON_BREATH, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                }
                TechniqueDamage.hurt(target, mob.damageSources().mobAttack(mob), (float) mob.grade.damage() * 0.8f);
                cooldown = 60 + mob.getRandom().nextInt(60);
            }
        }

        @Override
        public void stop() {
            windup = 0;
        }
    }
}
