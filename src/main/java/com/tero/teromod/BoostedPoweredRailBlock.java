package com.tero.teromod;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;

/**
 * A powered rail with a higher speed level (2 or 3; the vanilla powered rail is level 1).
 *
 * It is a real {@link PoweredRailBlock} (not an activator rail). It joins the vanilla powered rails (the block
 * is in the minecraft:rails tag) and takes power from them: the vanilla code only passes power on between
 * rails of the very same block, so {@link #findPoweredRailSignal} is replaced by a copy that accepts the
 * vanilla powered rail and the boosted ones of any level. The other direction (a boosted rail powering a
 * vanilla one) is not covered, the vanilla block would need a mixin for that.
 * The extra speed is added by {@link RailBoostHandler}.
 */
public class BoostedPoweredRailBlock extends PoweredRailBlock {
    private final int railLevel;

    public BoostedPoweredRailBlock(int railLevel, BlockBehaviour.Properties properties) {
        super(properties, true); // true = a powered rail, not an activator rail
        this.railLevel = railLevel;
    }

    /** 2 or 3. */
    public int getRailLevel() {
        return railLevel;
    }

    /** How much faster than a vanilla powered rail a cart moves along this rail. */
    public double getRailSpeed() {
        return railLevel >= 3 ? RailBoostHandler.LEVEL_3_SPEED : RailBoostHandler.LEVEL_2_SPEED;
    }

    @Override
    protected boolean findPoweredRailSignal(Level level, BlockPos pos, BlockState state, boolean searchForward,
            int searchDepth) {
        if (searchDepth >= 8) {
            return false;
        }
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        boolean checkBelow = true;
        RailShape shape = state.getValue(SHAPE);
        switch (shape) {
            case NORTH_SOUTH -> {
                if (searchForward) {
                    z++;
                } else {
                    z--;
                }
            }
            case EAST_WEST -> {
                if (searchForward) {
                    x--;
                } else {
                    x++;
                }
            }
            case ASCENDING_EAST -> {
                if (searchForward) {
                    x--;
                } else {
                    x++;
                    y++;
                    checkBelow = false;
                }
                shape = RailShape.EAST_WEST;
            }
            case ASCENDING_WEST -> {
                if (searchForward) {
                    x--;
                    y++;
                    checkBelow = false;
                } else {
                    x++;
                }
                shape = RailShape.EAST_WEST;
            }
            case ASCENDING_NORTH -> {
                if (searchForward) {
                    z++;
                } else {
                    z--;
                    y++;
                    checkBelow = false;
                }
                shape = RailShape.NORTH_SOUTH;
            }
            case ASCENDING_SOUTH -> {
                if (searchForward) {
                    z++;
                    y++;
                    checkBelow = false;
                } else {
                    z--;
                }
                shape = RailShape.NORTH_SOUTH;
            }
            default -> {
                return false;
            }
        }
        if (isPoweredRailInLine(level, new BlockPos(x, y, z), searchForward, searchDepth, shape)) {
            return true;
        }
        return checkBelow && isPoweredRailInLine(level, new BlockPos(x, y - 1, z), searchForward, searchDepth, shape);
    }

    /** Like the vanilla check, but any powered rail counts (vanilla one or a boosted one), not only this block. */
    private boolean isPoweredRailInLine(Level level, BlockPos pos, boolean searchForward, int searchDepth,
            RailShape shape) {
        BlockState other = level.getBlockState(pos);
        if (RailBoostHandler.railLevel(other) == 0) {
            return false;
        }
        RailShape otherShape = other.getValue(SHAPE);
        if (shape == RailShape.EAST_WEST && (otherShape == RailShape.NORTH_SOUTH
                || otherShape == RailShape.ASCENDING_NORTH || otherShape == RailShape.ASCENDING_SOUTH)) {
            return false;
        }
        if (shape == RailShape.NORTH_SOUTH && (otherShape == RailShape.EAST_WEST
                || otherShape == RailShape.ASCENDING_EAST || otherShape == RailShape.ASCENDING_WEST)) {
            return false;
        }
        if (!other.getValue(POWERED)) {
            return false;
        }
        return level.hasNeighborSignal(pos)
                || findPoweredRailSignal(level, pos, other, searchForward, searchDepth + 1);
    }
}
