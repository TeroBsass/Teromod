package com.tero.teromod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Powered rail speed levels.
 *
 * <ul>
 *   <li>Level 1 is the vanilla powered rail and always what you place.</li>
 *   <li>A Rail Booster used on it (right click) makes it level 2, a Rail Turbo Booster makes it level 3
 *       (the maximum). The rail keeps its shape, power and water.</li>
 *   <li>A powered rail of level 2 or 3 makes a cart that rides on it faster than on a vanilla one.</li>
 * </ul>
 */
@EventBusSubscriber(modid = TeroMod.MODID)
public class RailBoostHandler {
    /** Speed of a cart on a level 2 / level 3 rail, as a multiple of its vanilla speed. */
    public static final double LEVEL_2_SPEED = 2.6;
    public static final double LEVEL_3_SPEED = 4.0;
    /** The extra distance added per tick is never longer than this (blocks), so a cart cannot skip over rails. */
    public static final double MAX_EXTRA_STEP = 1.2;

    /** 1 for the vanilla powered rail, 2 or 3 for ours, 0 for anything else. */
    public static int railLevel(BlockState state) {
        if (state.is(Blocks.POWERED_RAIL)) {
            return 1;
        }
        return state.getBlock() instanceof BoostedPoweredRailBlock rail ? rail.getRailLevel() : 0;
    }

    @SubscribeEvent
    public static void onMinecartTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractMinecart cart) || cart.level().isClientSide()) {
            return;
        }
        BlockState state = cart.level().getBlockState(cart.blockPosition());
        if (!(state.getBlock() instanceof BoostedPoweredRailBlock rail) || !state.getValue(PoweredRailBlock.POWERED)) {
            return;
        }
        Vec3 motion = cart.getDeltaMovement();
        if (motion.horizontalDistanceSqr() < 0.0025) {
            return; // standing or crawling: nothing to speed up
        }
        // The cart itself is capped at the vanilla top speed, so the extra distance is added on top of it.
        Vec3 extra = motion.scale(rail.getRailSpeed() - 1.0);
        double length = extra.length();
        if (length > MAX_EXTRA_STEP) {
            extra = extra.scale(MAX_EXTRA_STEP / length);
        }
        cart.move(MoverType.SELF, extra);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        int target = stack.is(ModItems.RAIL_BOOSTER.get()) ? 2 : stack.is(ModItems.RAIL_TURBO_BOOSTER.get()) ? 3 : 0;
        if (target == 0) {
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        int current = railLevel(state);
        if (current == 0 || current >= target) {
            return; // not a powered rail, or it is already at this level or higher
        }

        if (!level.isClientSide()) {
            BlockState upgraded = (target == 2 ? ModBlocks.POWERED_RAIL_FAST : ModBlocks.POWERED_RAIL_TURBO)
                    .get().defaultBlockState()
                    .setValue(PoweredRailBlock.SHAPE, state.getValue(PoweredRailBlock.SHAPE))
                    .setValue(PoweredRailBlock.POWERED, state.getValue(PoweredRailBlock.POWERED))
                    .setValue(PoweredRailBlock.WATERLOGGED, state.getValue(PoweredRailBlock.WATERLOGGED));
            level.setBlock(pos, upgraded, 3);
            if (!event.getEntity().getAbilities().instabuild) {
                stack.shrink(1);
            }
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9F, target == 2 ? 1.2F : 1.6F);
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.25F, 1.5F);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 14, 0.3, 0.1, 0.3, 0.1);
            }
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
