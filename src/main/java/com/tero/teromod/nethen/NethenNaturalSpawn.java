package com.tero.teromod.nethen;

import com.mojang.logging.LogUtils;
import com.tero.teromod.ModAttachments;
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
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = TeroMod.MODID)
public final class NethenNaturalSpawn {
    private static final int CHECK_EVERY = 200;       // раз в 10 с
    private static final long COOLDOWN = 24000L * 3;  // 3 игровых дня
    private static final int MIN_DISTANCE = 48;
    private static final int MAX_DISTANCE = 72;
    private static final int FLAT_RADIUS = 10;
    private static final int TREE_RADIUS = 16;

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD
                || level.getGameTime() % CHECK_EVERY != 0
                || level.getDifficulty() == Difficulty.PEACEFUL
                || level.getData(ModAttachments.BOSS_ALIVE)
                || level.getGameTime() < level.getData(ModAttachments.NEXT_SPAWN)) {
            return;
        }
        var random = level.getRandom();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            for (int i = 0; i < 24; i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double distance = MIN_DISTANCE + random.nextDouble() * (MAX_DISTANCE - MIN_DISTANCE);
                BlockPos probe = player.blockPosition().offset(
                        (int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance));
                if (!level.isLoaded(probe)) continue;
                BlockPos spot = surface(level, probe);
                if (isGoodField(level, spot)) {
                    spawn(level, spot);
                    return;
                }
            }
        }
    }

    private static BlockPos surface(ServerLevel level, BlockPos pos) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
    }

    private static boolean isGoodField(ServerLevel level, BlockPos spot) {
        var biome = level.getBiome(spot);
        if (!biome.is(Biomes.PLAINS) && !biome.is(Biomes.SUNFLOWER_PLAINS)) return false;
        if (!level.canSeeSky(spot)) return false;

        // ровная сухая площадка
        for (int x = -FLAT_RADIUS; x <= FLAT_RADIUS; x += 2) {
            for (int z = -FLAT_RADIUS; z <= FLAT_RADIUS; z += 2) {
                BlockPos probe = spot.offset(x, 0, z);
                if (!level.isLoaded(probe)) return false;
                BlockPos top = surface(level, probe);
                if (Math.abs(top.getY() - spot.getY()) > 2) return false;
                if (!level.getBlockState(top.below()).getFluidState().isEmpty()) return false;
            }
        }
        // ни одного дерева вокруг
        for (BlockPos pos : BlockPos.betweenClosed(
                spot.offset(-TREE_RADIUS, -2, -TREE_RADIUS),
                spot.offset(TREE_RADIUS, 12, TREE_RADIUS))) {
            if (!level.isLoaded(pos)) return false;
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) return false;
        }
        return true;
    }

    private static void spawn(ServerLevel level, BlockPos spot) {
        Nethen boss = ModEntities.NETHEN.get().create(level, EntitySpawnReason.EVENT);
        if (boss == null) return;
        boss.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5,
                level.getRandom().nextFloat() * 360.0F, 0.0F);
        boss.markNatural();
        level.addFreshEntity(boss);
        level.setData(ModAttachments.BOSS_ALIVE, true);
        // для проверки: координаты пишутся в окно Run
        LogUtils.getLogger().info("Sword Master appeared at {}", spot.toShortString());
    }

    public static void onBossGone(ServerLevel level) {
        level.setData(ModAttachments.BOSS_ALIVE, false);
        level.setData(ModAttachments.NEXT_SPAWN, level.getGameTime() + COOLDOWN);
    }
}
