package com.jjkmod.items;

import com.jjkmod.abilities.WeaponAbilities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;

/** Katana Divide Almas: cada golpe añade daño que ignora la armadura. */
public class SoulKatanaItem extends CursedWeaponItem {
    public SoulKatanaItem(Tier tier, Properties properties) {
        super(tier, properties, ToolGrade.SPECIAL, 200, WeaponAbilities::soulSlash,
                "Pasiva: cada golpe divide el alma (daño que ignora armadura)",
                "Clic derecho: corte del alma (30 EM)", "Recarga: 10 s");
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        if (target.isAlive() && target.level() instanceof ServerLevel level) {
            target.invulnerableTime = 0;
            target.hurt(attacker.damageSources().indirectMagic(attacker, attacker), 3 + target.getMaxHealth() * 0.05f);
            level.sendParticles(ParticleTypes.SOUL, target.getX(), target.getY(0.5), target.getZ(), 8, 0.3, 0.5, 0.3, 0.04);
        }
        return result;
    }
}
