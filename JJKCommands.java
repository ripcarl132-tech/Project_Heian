package com.jjkmod.registry;

import com.jjkmod.abilities.AbilityService;
import com.jjkmod.combat.Stats;
import com.jjkmod.data.PlayerData;
import com.jjkmod.entities.CurseGrade;
import com.jjkmod.player.PlayerDataManager;
import com.jjkmod.progression.Grade;
import com.jjkmod.progression.Progression;
import com.jjkmod.progression.ProgressionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import com.jjkmod.ritual.Ritual;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** Comandos de prueba: /jjk datos, /jjk xp <cantidad> y /jjk desbloquear (requieren trucos o ser operador). */
public final class JJKCommands {
    private JJKCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            for (Ritual ritual : Ritual.values()) {
                dispatcher.register(Commands.literal("jjk")
                        .then(Commands.literal("ritual")
                                .requires(source -> source.hasPermission(2)
                                        || source.getServer().isSingleplayer())
                                .executes(context -> {
                                    context.getSource().sendSuccess(() -> Component.literal(
                                            "Uso: /jjk ritual santuario | infinito | diez_sombras"), false);
                                    return 1;
                                })
                                .then(Commands.literal(ritual.id()).executes(context -> {
                                    PlayerDataManager.update(context.getSource().getPlayerOrException(),
                                            d -> d.withRitual(ritual.id()));
                                    context.getSource().sendSuccess(() -> Component.literal(
                                            "Ritual: " + ritual.displayName()), false);
                                    return 1;
                                }))));
            }
                for (CurseGrade grade : CurseGrade.values()) {
                    dispatcher.register(Commands.literal("jjk").then(Commands.literal("maldicion")
                            .requires(source -> source.hasPermission(2) || source.getServer().isSingleplayer())
                            .then(Commands.literal(grade.id().replace("curse_", "")).executes(context -> {
                                ServerPlayer player = context.getSource().getPlayerOrException();
                                ModEntities.CURSES.get(grade).spawn(player.serverLevel(),
                                        player.blockPosition().relative(player.getDirection(), 4), MobSpawnType.COMMAND);
                                context.getSource().sendSuccess(() -> Component.literal(grade.displayName()), false);
                                return 1;
                            }))));
                }
                dispatcher.register(Commands.literal("jjk")
                        .then(Commands.literal("datos").executes(JJKCommands::showData))
                        .then(Commands.literal("ascender").executes(context -> {
                            ProgressionEvents.tryPromote(context.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("desbloquear")
                                .requires(source -> source.hasPermission(2)
                                        || source.getServer().isSingleplayer())
                                .executes(JJKCommands::unlockAll))
                        .then(Commands.literal("xp")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("cantidad", IntegerArgumentType.integer(1, 100000))
                                        .executes(JJKCommands::addXp))));
        });
    }

    private static int showData(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        PlayerData data = PlayerDataManager.get(context.getSource().getPlayerOrException());
        String text = "Ritual: " + data.ritual()
                + "\nGrado: " + data.grade().displayName()
                + "\nNivel: " + data.level() + " | XP: " + data.xp()
                + "\nEnergía maldita: " + (int) data.energy()
                + "\nMaldiciones derrotadas: " + data.cursesDefeated()
                + "\nMisiones completadas: " + data.missionsCompleted();
        context.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    /** Grado especial, nivel máximo y energía llena: abre todas las técnicas del ritual actual. */
    private static int unlockAll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        PlayerData data = PlayerDataManager.update(player, d -> {
            PlayerData special = d.withGrade(Grade.SPECIAL, Math.max(d.missionsCompleted(), 3))
                    .withLevelXp(Progression.maxLevel(Grade.SPECIAL), 0);
            return special.withEnergy(Stats.maxEnergy(special));
        });
        AbilityService.sync(player);
        context.getSource().sendSuccess(() -> Component.literal("Desbloqueado: " + data.grade().displayName()
                + ", nivel " + data.level() + ". Todas las técnicas de tu ritual están disponibles."), false);
        return 1;
    }

    private static int addXp(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int amount = IntegerArgumentType.getInteger(context, "cantidad");
        ServerPlayer player = context.getSource().getPlayerOrException();
        ProgressionEvents.giveXp(player, amount);
        PlayerData data = PlayerDataManager.get(player);
        context.getSource().sendSuccess(() -> Component.literal("Nivel " + data.level() + " | XP "
                + data.xp() + " / " + Progression.xpForNext(data.level())), false);
        return 1;
    }
}
