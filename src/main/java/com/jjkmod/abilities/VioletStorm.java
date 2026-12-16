package com.jjkmod.abilities;

import com.jjkmod.combat.Stats;
import com.jjkmod.data.PlayerData;
import com.jjkmod.entities.BoltEntity;
import com.jjkmod.player.PlayerDataManager;
import com.jjkmod.registry.ModEntities;
import com.jjkmod.registry.ModItems;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Habilidad de Kamutoke: cinco rayos violeta caen del cielo, con aviso previo en el suelo. */
public final class VioletStorm {
    private static final float COST = 40;
    private static final int COOLDOWN = 160;
    private static final int[] DELAYS = {10, 14, 17, 20, 23};
    private static final List<Strike> QUEUE = new ArrayList<>();

    private static final class Strike {
        final ServerLevel level;
        final Vec3 pos;
        final ServerPlayer owner;
        final float damage;
        int delay;

        Strike(ServerLevel level, Vec3 pos, ServerPlayer owner, float damage, int delay) {
            this.level = level;
            this.pos = pos;
            this.owner = owner;
            this.damage = damage;
            this.delay = delay;
        }
    }

    private VioletStorm() {
    }

    public static boolean cast(ServerPlayer player) {
        PlayerData data = PlayerDataManager.get(player);
        if (data.energy() < COST) {
            player.displayClientMessage(Component.literal("Energía maldita insuficiente"), true);
            return false;
        }
        PlayerDataManager.update(player, d -> d.withEnergy(d.energy() - COST));
        Vec3 center = player.pick(32, 0f, false).getLocation();
        ServerLevel level = player.serverLevel();
        RandomSource random = player.getRandom();
        float damage = 12 * Stats.techniqueMultiplier(data);
        for (int i = 0; i < DELAYS.length; i++) {
            Vec3 p = i == 0 ? center : center.add((random.nextDouble() - 0.5) * 8, 0, (random.nextDouble() - 0.5) * 8);
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(p));
            double y = Math.abs(top.getY() - p.y) < 6 ? p.y : top.getY();
            QUEUE.add(new Strike(level, new Vec3(p.x, y, p.z), player, damage, DELAYS[i]));
        }
        player.getCooldowns().addCooldown(ModItems.KAMUTOKE, COOLDOWN);
        AbilityService.sync(player);
        return true;
    }

    public static void tick(MinecraftServer server) {
        Iterator<Strike> it = QUEUE.iterator();
        while (it.hasNext()) {
            Strike s = it.next();
            if (!s.owner.isAlive() || s.owner.hasDisconnected()) {
                it.remove();
                continue;
            }
            if (s.delay % 2 == 0) {
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5;
                    s.level.sendParticles(ParticleTypes.DRAGON_BREATH, s.pos.x + Math.cos(a) * 3.2, s.pos.y + 0.1,
                            s.pos.z + Math.sin(a) * 3.2, 1, 0, 0, 0, 0);
                }
            }
            if (--s.delay <= 0) {
                BoltEntity bolt = new BoltEntity(ModEntities.BOLT, s.level);
                bolt.setup(s.owner, s.damage);
                bolt.setPos(s.pos.x, s.pos.y, s.pos.z);
                s.level.addFreshEntity(bolt);
                it.remove();
            }
        }
    }

    public static void clear() {
        QUEUE.clear();
    }
}
