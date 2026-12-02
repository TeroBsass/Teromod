package com.tero.teromod;

import com.tero.teromod.boss.AbyssalSovereign;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = TeroMod.MODID)
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, TeroMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<AbyssalSovereign>> ABYSSAL_SOVEREIGN =
            ENTITIES.register("abyssal_sovereign", () -> EntityType.Builder
                    .of(AbyssalSovereign::new, MobCategory.MONSTER)
                    .sized(1.1F, 3.4F)
                    .fireImmune()
                    .clientTrackingRange(12)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE,
                            Identifier.fromNamespaceAndPath(TeroMod.MODID, "abyssal_sovereign"))));

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ABYSSAL_SOVEREIGN.get(), AbyssalSovereign.createAttributes().build());
    }

    private ModEntities() {
    }
}
