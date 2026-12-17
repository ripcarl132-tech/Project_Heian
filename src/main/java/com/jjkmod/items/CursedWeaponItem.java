package com.jjkmod.items;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Arma con rango y una habilidad de clic derecho. La habilidad se ejecuta solo en el servidor. */
public class CursedWeaponItem extends SwordItem {
    private final ToolGrade grade;
    private final int cooldownTicks;
    private final Predicate<ServerPlayer> ability;
    private final String[] lines;

    public CursedWeaponItem(Tier tier, Properties properties, ToolGrade grade, int cooldownTicks,
                            Predicate<ServerPlayer> ability, String... lines) {
        super(tier, properties);
        this.grade = grade;
        this.cooldownTicks = cooldownTicks;
        this.ability = ability;
        this.lines = lines;
    }

    public ToolGrade grade() {
        return grade;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (player instanceof ServerPlayer serverPlayer && ability.test(serverPlayer)) {
            player.getCooldowns().addCooldown(this, cooldownTicks);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Herramienta maldita · " + grade.displayName()).withStyle(ChatFormatting.DARK_PURPLE));
        for (String line : lines) {
            tooltip.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
