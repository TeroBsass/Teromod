package com.tero.teromod;

import com.mojang.serialization.Codec;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, TeroMod.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> BOSS_ALIVE =
            ATTACHMENTS.register("natural_boss_alive", () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL.fieldOf("value")).build());

    // Время мира в тиках. 1200 = первое появление не раньше чем через минуту
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> NEXT_SPAWN =
            ATTACHMENTS.register("next_natural_spawn", () -> AttachmentType.builder(() -> 1200L)
                    .serialize(Codec.LONG.fieldOf("value")).build());
}
