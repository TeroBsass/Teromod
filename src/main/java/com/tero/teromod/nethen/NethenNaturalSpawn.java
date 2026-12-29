package com.tero.teromod.nethen;

import com.tero.teromod.ModEntities;
import com.tero.teromod.TeroMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Босс сам появляется на ровной открытой поляне в 24-48 блоках от игрока. */
@EventBusSubscriber(modid = TeroMod.MODID)
public final class NethenNaturalSpawn {
    private static final String KEY = "teromod_next_nethen";
    private static final long COOLDOWN = 72000; // 1 час игры; для теста поставьте 600

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.tickCount % 200 != 0 || player.isSpectator()) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD || level.getDifficulty() == Difficulty.PEACEFUL) return;
        if (!level.canSeeSky(player.blockPosition())) return;

        long now = level.getGameTime();
        if (now < player.getPersistentData().getLongOr(KEY, 0L)) return;
        if (!level.getEntities(ModEntities.NETHEN.get(), e -> e.isAlive()).isEmpty()) return;

        RandomSource random = player.getRandom();
        for (int i = 0; i < 12; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int dist = 24 + random.nextInt(25);
            int x = player.getBlockX() + (int) (Math.cos(angle) * dist);
            int z = player.getBlockZ() + (int) (Math.sin(angle) * dist);
            if (!isAreaLoaded(level, x, player.getBlockY(), z)) continue;

            BlockPos pos = new BlockPos(x,
                    level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (!isGoodArena(level, pos)) continue;

            if (ModEntities.NETHEN.get().spawn(level, pos, EntitySpawnReason.EVENT) != null) {
                player.getPersistentData().putLong(KEY, now + COOLDOWN);
            }
            return;
        }
    }

    private static boolean isAreaLoaded(ServerLevel level, int x, int y, int z) {
        return level.isLoaded(new BlockPos(x - 8, y, z - 8)) && level.isLoaded(new BlockPos(x + 8, y, z - 8))
                && level.isLoaded(new BlockPos(x - 8, y, z + 8)) && level.isLoaded(new BlockPos(x + 8, y, z + 8));
    }

    private static boolean isGoodArena(ServerLevel level, BlockPos center) {
        // нет деревьев в радиусе 8 блоков
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-8, -2, -8), center.offset(8, 10, 8))) {
            BlockState state = level.getBlockState(p);
            if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) return false;
        }
        // ровная сухая площадка
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (Math.abs(y - center.getY()) > 1) return false;
                BlockPos ground = new BlockPos(x, y - 1, z);
                if (!level.getFluidState(ground).isEmpty()) return false;
                if (!level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)) return false;
            }
        }
        return true;
    }

    private NethenNaturalSpawn() {
    }
}
