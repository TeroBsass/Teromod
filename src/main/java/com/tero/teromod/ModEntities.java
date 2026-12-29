package com.tero.teromod;

import com.tero.teromod.boss.AbyssalSovereign;
import com.tero.teromod.nethen.Nethen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = TeroMod.MODID)
public final class ModEntities {
    public static final DeferredRegister.Entities ENTITIES =
            DeferredRegister.createEntities(TeroMod.MODID);

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(TeroMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Nethen>> NETHEN =
            ENTITIES.registerEntityType("nethen", Nethen::new, MobCategory.MONSTER,
                    builder -> builder.sized(0.9F, 3.5F)
                            .eyeHeight(3.0F).clientTrackingRange(10)
            );

    public static final DeferredItem<SpawnEggItem> NETHEN_SPAWN_EGG =
            ITEMS.registerItem("nethen_spawn_egg",
                    props -> new SpawnEggItem(props.spawnEgg(NETHEN.get())));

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
