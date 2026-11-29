package com.tero.teromod;

import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * A powered rail with a higher speed level (2 or 3; the vanilla powered rail is level 1).
 *
 * It is a real {@link PoweredRailBlock} (not an activator rail), so it keeps everything the vanilla one does:
 * it is powered by redstone and by the neighbouring powered rails (also of another level), and NeoForge
 * gives the cart the normal boost on it. The extra speed is added by {@link RailBoostHandler}.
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
    public double getSpeedFactor() {
        return railLevel >= 3 ? RailBoostHandler.LEVEL_3_SPEED : RailBoostHandler.LEVEL_2_SPEED;
    }
}
