package com.example.animationlife;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class QuestManager {
    // 4 قلاع في كل عالم (النذر)
    public static final int[][] CASTLE_CENTERS = {
        { 200, 64, 200 },
        { -200, 64, 200 },
        { 200, 64, -200 },
        { -200, 64, -200 }
    };

    private static final int[][] SEAL_OFFSETS = {
        { -7, 0 }, // السماء (Lapis)
        { 0, 7 },  // الشمس (Gold)
        { 7, 0 }   // العشب (Emerald)
    };

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static int tickCounter = 0;

    public static void tick(MinecraftServer server) {
        tickCounter++;
        boolean isSecond = (tickCounter % 20 == 0);
        if (!isSecond) {
            return;
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            State st = STATES.computeIfAbsent(player.getUUID(), id -> new State());
            update(server, player, st);
        }
    }

    private static void ensureAllCastles(MinecraftServer server, ServerPlayer player) {
        for (int[] c : CASTLE_CENTERS) {
            String cmd = String.format(
                "execute in minecraft:the_nether positioned %d %d %d if loaded ~-24 ~ ~-24 if loaded ~18 ~ ~18 if loaded ~-24 ~ ~18 if loaded ~18 ~ ~-24 unless block ~ ~-3 ~ minecraft:chiseled_polished_blackstone run function animationlife:build_castle",
                c[0], c[1], c[2]
            );
            runCommand(server, player, cmd);
        }
    }

    private static int findCastleIndex(ServerPlayer player, boolean inNether) {
        if (!inNether) return -1;
        int px = player.blockPosition().getX();
        int py = player.blockPosition().getY();
        int pz = player.blockPosition().getZ();
        for (int i = 0; i < CASTLE_CENTERS.length; i++) {
            int[] c = CASTLE_CENTERS[i];
            if (Math.abs(px - c[0]) <= 16 && Math.abs(py - c[1]) <= 12 && Math.abs(pz - c[2]) <= 16) {
                return i;
            }
        }
        return -1;
    }

    private static void update(MinecraftServer server, ServerPlayer player, State st) {
        boolean inNether = player.level().dimension() == Level.NETHER;

        if (inNether) {
            ensureAllCastles(server, player);
            if (!st.toldCoords) {
                st.toldCoords = true;
                player.sendSystemMessage(Component.literal(
                    "توجد 4 قلاع في النذر عند: (200,64,200) | (-200,64,200) | (200,64,-200) | (-200,64,-200)"
                ));
            }
        }

        if (wearingFullSet(player)) {
            runCommand(server, player, "effect give @s minecraft:fire_resistance 5 0 true");
            runCommand(server, player, "effect give @s minecraft:strength 5 1 true");
            runCommand(server, player, "effect give @s minecraft:resistance 5 0 true");
            if (st.stage == 0) {
                st.stage = 1;
                player.sendSystemMessage(Component.literal("صوت غامض: الدرع اكتمل... توجه لإحدى القلاع الأربع في النذر."));
            }
        }

        int castleIdx = findCastleIndex(player, inNether);
        boolean inside = castleIdx != -1;
        if (inside) {
            st.activeCastle = castleIdx;
        }
        int[] center = CASTLE_CENTERS[st.activeCastle];

        if (st.stage == 1 && inside) {
            st.stage = 2;
            st.seal = 0;
            st.lastPad = -1;
            runCommand(server, player, String.format(
                "execute unless entity @e[tag=av_herobrine] run summon minecraft:mannequin %d %d %d {profile:{texture:'animationlife:entity/herobrine.png',model:'slim'},Tags:[\"av_herobrine\"],CustomName:\"Herobrine\",CustomNameVisible:1b,Invulnerable:1b,immovable:1b,hide_description:1b}",
                center[0], center[1], center[2] + 5
            ));
            player.sendSystemMessage(Component.literal("Herobrine: عدت أخيراً. اعبر الأختام بالترتيب: السماء، ثم الشمس، ثم العشب."));
            runCommand(server, player, "playsound minecraft:entity.lightning_bolt.thunder master @s");
        }

        if (st.stage == 2 && inside) {
            int px = player.blockPosition().getX();
            int pz = player.blockPosition().getZ();
            int currentPad = -1;
            for (int i = 0; i < SEAL_OFFSETS.length; i++) {
                int sx = center[0] + SEAL_OFFSETS[i][0];
                int sz = center[2] + SEAL_OFFSETS[i][1];
                if (Math.abs(px - sx) <= 1 && Math.abs(pz - sz) <= 1) {
                    currentPad = i;
                }
            }
            if (currentPad != -1 && currentPad != st.lastPad) {
                st.lastPad = currentPad;
                if (currentPad == st.seal) {
                    st.seal++;
                    player.sendSystemMessage(Component.literal("انفتح الختم " + st.seal + " / 3"));
                    if (st.seal >= 3) {
                        st.stage = 3;
                        st.survived = 0;
                        st.hunterCooldown = 0;
                        player.sendSystemMessage(Component.literal("Herobrine: أحسنت. الآن اصمد داخل القلعة 45 ثانية."));
                    }
                } else {
                    st.seal = 0;
                    player.sendSystemMessage(Component.literal("ترتيب خاطئ! ابدأ من جديد."));
                }
            }
        }

        if (st.stage == 3 && inside) {
            st.survived++;
            if (st.hunterCooldown > 0) {
                st.hunterCooldown--;
            } else {
                st.hunterCooldown = 14;
                runCommand(server, player, String.format(
                    "summon minecraft:wither_skeleton %d %d %d {Tags:[\"av_303\"],CustomName:\"Entity 303\",CustomNameVisible:1b,PersistenceRequired:1b,DeathLootTable:\"minecraft:empty\"}",
                    center[0] + 6, center[1], center[2] + 6
                ));
                runCommand(server, player, "effect give @s minecraft:darkness 6 0 true");
                runCommand(server, player, "playsound minecraft:entity.warden.nearby_closer master @s");
                player.sendSystemMessage(Component.literal("Entity 303 ظهر!"));
            }
            runCommand(server, player, "execute if entity @e[tag=av_303,distance=..4] run effect give @s minecraft:slowness 2 1 true");

            if (st.survived >= 45) {
                st.stage = 4;
                runCommand(server, player, "kill @e[tag=av_303]");
                player.sendSystemMessage(Component.literal("Herobrine: صمدت. قف قرب المذبح، امسك شظية كريستال وانحنِ (Sneak)."));
            }
        }

        if (st.stage == 4 && inside) {
            double dist = Math.hypot(player.getX() - (center[0] + 0.5), player.getZ() - (center[2] + 0.5));
            ItemStack held = player.getMainHandItem();
            if (dist <= 2.5 && player.isShiftKeyDown() && !held.isEmpty() && held.is(ModContent.CRYSTAL_SHARD)) {
                held.shrink(1);
                st.stage = 5;
                runCommand(server, player, "give @s minecraft:diamond 5");
                runCommand(server, player, "kill @e[tag=av_herobrine]");
                player.sendSystemMessage(Component.literal("Herobrine: انتهى الاختبار... حتى الآن."));
            }
        }
    }

    private static boolean wearingFullSet(ServerPlayer player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(ModContent.CRYSTAL_HELMET)
            && player.getItemBySlot(EquipmentSlot.CHEST).is(ModContent.CRYSTAL_CHESTPLATE)
            && player.getItemBySlot(EquipmentSlot.LEGS).is(ModContent.CRYSTAL_LEGGINGS)
            && player.getItemBySlot(EquipmentSlot.FEET).is(ModContent.CRYSTAL_BOOTS);
    }

    /** Runs a command as the player, at the player's position and dimension. */
    static void runCommand(MinecraftServer server, ServerPlayer player, String cmd) {
        server.getCommands().performPrefixedCommand(
            server.createCommandSourceStack().withSuppressedOutput(),
            "execute as " + player.getStringUUID() + " at @s run " + cmd
        );
    }

    private static class State {
        boolean toldCoords = false;
        int stage = 0;
        int activeCastle = 0;
        int seal = 0;
        int lastPad = -1;
        int survived = 0;
        int hunterCooldown = 0;
    }
}
