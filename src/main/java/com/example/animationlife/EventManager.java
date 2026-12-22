package com.example.animationlife;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** What happens when the preparation countdown ends: darkness, a horde, and a Warden. */
public final class EventManager {
    private static final int HORDE_SECONDS = 120;
    private static final String[] MOBS = {"zombie", "skeleton", "spider", "creeper", "zombie", "skeleton", "enderman", "witch"};
    private static final Map<UUID, Integer> HORDE = new HashMap<>();
    private static final Random RANDOM = new Random();

    private EventManager() { }

    public static void start(MinecraftServer server, ServerPlayer player) {
        QuestManager.runCommand(server, player, "time set midnight");
        QuestManager.runCommand(server, player, "weather thunder 12000");
        QuestManager.runCommand(server, player, "effect give @s minecraft:darkness 40 0 true");
        QuestManager.runCommand(server, player, "playsound minecraft:entity.wither.spawn master @s");
        player.sendSystemMessage(Component.literal("§4الدنيا ضلمت... الوحوش حواليك من كل مكان!"));
        burst(server, player, 24);
        // the Warden comes for the player
        String tags = "{Tags:[\"av_warden\"],CustomName:\"Dark Warden\"}";
        QuestManager.runCommand(server, player,
            "execute if dimension minecraft:overworld positioned ~10 ~ ~ positioned over world_surface run summon minecraft:warden ~ ~ ~ " + tags);
        QuestManager.runCommand(server, player,
            "execute unless dimension minecraft:overworld run summon minecraft:warden ~10 ~ ~ " + tags);
        HORDE.put(player.getUUID(), HORDE_SECONDS);
    }

    /** Called once per second. */
    public static void tick(MinecraftServer server, ServerPlayer player) {
        int left = HORDE.getOrDefault(player.getUUID(), 0);
        if (left <= 0) return;
        left--;
        if (left % 15 == 0) burst(server, player, 8);
        if (left % 10 == 0) QuestManager.runCommand(server, player, "effect give @s minecraft:darkness 15 0 true");
        HORDE.put(player.getUUID(), left);
    }

    private static void burst(MinecraftServer server, ServerPlayer player, int count) {
        for (int i = 0; i < count; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2;
            double radius = 8 + RANDOM.nextInt(14);
            int dx = (int) Math.round(Math.cos(angle) * radius);
            int dz = (int) Math.round(Math.sin(angle) * radius);
            String mob = MOBS[RANDOM.nextInt(MOBS.length)];
            String nbt = "{Tags:[\"av_horde\"]}";
            QuestManager.runCommand(server, player, "execute if dimension minecraft:overworld positioned ~" + dx + " ~ ~" + dz
                + " positioned over world_surface run summon minecraft:" + mob + " ~ ~ ~ " + nbt);
            QuestManager.runCommand(server, player, "execute unless dimension minecraft:overworld run summon minecraft:" + mob
                + " ~" + dx + " ~ ~" + dz + " " + nbt);
        }
    }
}
