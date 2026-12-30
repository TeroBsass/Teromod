package com.tero.teromod.nethen;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Comparator;
import java.util.function.Consumer;

@EventBusSubscriber
public class NethenCommand {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("nethen")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("anim")
                    .then(Commands.argument("name", StringArgumentType.word())
                        .executes(c -> {
                            String name = StringArgumentType.getString(c, "name");
                            return run(c.getSource(), boss -> boss.show(name));
                        })))
                .then(Commands.literal("walk").executes(c -> {
                    Vec3 to = c.getSource().getPosition();
                    return run(c.getSource(), boss -> boss.walkTo(to));
                }))
                .then(Commands.literal("look")
                        .then(Commands.argument("cloth", BoolArgumentType.bool())
                                .then(Commands.argument("blindfold", BoolArgumentType.bool())
                                    .executes(c -> {
                                        boolean cloth = BoolArgumentType.getBool(c, "cloth");
                                        boolean blind = BoolArgumentType.getBool(c, "blindfold");
                                        return run(c.getSource(), boss -> boss.look(cloth, blind));
                                    }))))
                        .then(Commands.literal("face").executes(c -> {
                            Vec3 me = c.getSource().getPosition();
                            return run(c.getSource(), boss -> boss.turn((float) Math.toDegrees(Math.atan2(me.z - boss.getZ(), me.x - boss.getX())) - 90));
                        }))
                        .then(Commands.literal("turn")
                                .then(Commands.argument("angle", com.mojang.brigadier.arguments.FloatArgumentType.floatArg())
                                        .executes(c -> {
                                            float angle = com.mojang.brigadier.arguments.FloatArgumentType.getFloat(c, "angle");
                                            return run(c.getSource(), boss -> boss.turn(angle));
                                        })))
                .then(Commands.literal("stop")
                        .executes(c -> run(c.getSource(), Nethen::stopShow))));
    }

    private static int run(CommandSourceStack source, Consumer<Nethen> action) {
        Vec3 pos = source.getPosition();
        var boss = source.getLevel()
                .getEntitiesOfClass(Nethen.class, new AABB(pos, pos).inflate(64))
                .stream()
                .min(Comparator.comparingDouble(b -> b.distanceToSqr(pos)));
        if (boss.isEmpty()) {
            source.sendFailure(Component.literal("Nethen isn't near"));
            return 0;
        }
        action.accept(boss.get());
        return 1;
    }
}
