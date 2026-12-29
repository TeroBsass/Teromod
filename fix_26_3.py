#!/usr/bin/env python3
"""Fixes the 10 compile errors of Teromod on the 26.3 MDK. Run from the project root:  python fix_26_3.py
Safe to run twice: a file that is already fixed is skipped."""
import re, sys
from pathlib import Path

BASE = Path("src/main/java/com/tero/teromod")
problems = []

def edit(rel, steps):
    path = BASE / rel
    if not path.exists():
        problems.append(f"{rel}: file not found (run the script from the project root)")
        return
    raw = path.read_bytes().decode("utf-8")
    nl = "\r\n" if "\r\n" in raw else "\n"
    text = raw.replace("\r\n", "\n")
    for desc, old, new, is_regex in steps:
        if new in text:
            continue  # already fixed
        if is_regex:
            text2, n = re.subn(old, new, text)
        else:
            n = text.count(old)
            text2 = text.replace(old, new)
        if n == 0:
            problems.append(f"{rel}: '{desc}' not found, not changed")
        else:
            text = text2
            print(f"{rel}: {desc} ({n}x)")
    path.write_bytes(text.replace("\n", nl).encode("utf-8"))

# ---------------------------------------------------------------- DragonAltarBlock
edit("DragonAltarBlock.java", [
    ("BlockGetter import", "import net.minecraft.core.BlockPos;\n",
     "import net.minecraft.core.BlockPos;\nimport net.minecraft.world.level.BlockGetter;\n", False),
    ("@NonNull on a qualified type", "@NonNull net.minecraft.world.level.BlockGetter level", "@NonNull BlockGetter level", False),
    ("displayClientMessage -> sendOverlayMessage",
     'player.displayClientMessage(Component.translatable("message.teromod.altar_busy"), true);',
     'player.sendOverlayMessage(Component.translatable("message.teromod.altar_busy"));', False),
])

# ---------------------------------------------------------------- DragonAltarBlockEntity
edit("DragonAltarBlockEntity.java", [
    ("displayClientMessage -> sendOverlayMessage",
     'player.displayClientMessage(Component.translatable("message.teromod.altar_boss_exists"), true);',
     'player.sendOverlayMessage(Component.translatable("message.teromod.altar_boss_exists"));', False),
])

# ---------------------------------------------------------------- DragonAltarMenu
edit("DragonAltarMenu.java", [
    ("placeItemBackInInventory",
     "player.getInventory().placeItemBackInInventory(container.removeItemNoUpdate(0));",
     "{\n                ItemStack returned = container.removeItemNoUpdate(0);\n"
     "                if (!returned.isEmpty() && !player.getInventory().add(returned)) {\n"
     "                    player.drop(returned, false);\n                }\n            }", False),
])

# ---------------------------------------------------------------- AbyssalSovereign
HELPERS = '''    // ---- helpers for the 26.3 API (invulnerableTime is private there and hurtMarked is gone)

    private static java.lang.reflect.Field invulnerableTimeField;
    private static boolean invulnerableTimeFailed;

    /** Lets the next hit through the invulnerability window that follows a hit. */
    private static void resetInvulnerability(LivingEntity entity) {
        if (invulnerableTimeFailed) {
            return;
        }
        try {
            if (invulnerableTimeField == null) {
                invulnerableTimeField = Entity.class.getDeclaredField("invulnerableTime");
                invulnerableTimeField.setAccessible(true);
            }
            invulnerableTimeField.setInt(entity, 0);
        } catch (ReflectiveOperationException | RuntimeException e) {
            invulnerableTimeFailed = true; // the two half-hits then simply share one invulnerability window
        }
    }

    /** Players decide their own movement, so a knockback has to be sent to them; other entities sync by themselves. */
    private static void syncMotion(Entity entity) {
        if (entity instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(), player.getDeltaMovement()));
        }
    }

    // ---- damage dealing'''
edit("boss/AbyssalSovereign.java", [
    ("packet import", "import net.minecraft.network.chat.Component;\n",
     "import net.minecraft.network.chat.Component;\nimport net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;\n", False),
    ("BlockPos.getCenter", "arenaPos().above(7).getCenter()", "Vec3.atCenterOf(arenaPos().above(7))", False),
    ("invulnerableTime", "victim.invulnerableTime = 0;", "resetInvulnerability(victim);", False),
    ("hurtMarked (victim)", "victim.hurtMarked = true;", "syncMotion(victim);", False),
    ("hurtMarked (e)", r"(?<![\w.])e\.hurtMarked = true;", "syncMotion(e);", True),
    ("hurtMarked (block)", "block.hurtMarked = true;", "syncMotion(block);", False),
    ("helper methods", "    // ---- damage dealing", HELPERS, False),
])

if problems:
    print("\nCHECK THESE BY HAND:")
    for p in problems:
        print(" -", p)
    sys.exit(1)
print("\nDone.")
