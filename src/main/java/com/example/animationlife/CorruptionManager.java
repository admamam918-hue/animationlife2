package com.example.animationlife;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * After the crystal is broken the overworld slowly turns into "Herobrine's world" around the player:
 * leaves vanish, pyramids rise from the sea, and hostile mobs become stronger.
 * Everything gets stronger the farther the player is from the world spawn (0,0).
 */
public final class CorruptionManager {
    private static final String TAG = "av_corrupt";
    private static final int SEA_LEVEL = 63;
    /** Distance (blocks) at which leaves vanish almost instantly. */
    private static final double LEAF_FULL_DISTANCE = 1000.0;
    /** Distance (blocks) at which sea pyramids appear at the highest rate. */
    private static final double PYRAMID_FULL_DISTANCE = 1500.0;
    private static int ticks;

    private CorruptionManager() { }

    public static void corrupt(ServerPlayer player) {
        if (isCorrupt(player)) return;
        player.addTag(TAG);
        player.sendSystemMessage(Component.literal("§4العالم بدأ يتغيّر... ارجع إلى العالم العادي وانظر."));
    }

    // addTag returns false when the tag was already there
    private static boolean isCorrupt(ServerPlayer player) {
        if (player.addTag(TAG)) {
            player.removeTag(TAG);
            return false;
        }
        return true;
    }

    public static void tick(MinecraftServer server) {
        if (++ticks % 20 != 0) return;           // once per second
        boolean everyTwoSeconds = (ticks / 20) % 2 == 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.level().dimension() != Level.OVERWORLD) continue;
            if (!isCorrupt(player)) continue;
            ServerLevel level = (ServerLevel) player.level();
            double x = player.getX(), z = player.getZ();
            double dist = Math.sqrt(x * x + z * z);

            removeLeaves(level, player, Mth.clamp(dist / LEAF_FULL_DISTANCE, 0.03, 1.0));
            if (everyTwoSeconds && level.getRandom().nextDouble() < Mth.clamp(dist / PYRAMID_FULL_DISTANCE, 0.08, 0.7)) {
                tryPyramid(level, player);
            }
            strengthenMobs(server, player);
        }
    }

    private static void removeLeaves(ServerLevel level, ServerPlayer player, double chance) {
        RandomSource random = level.getRandom();
        BlockPos origin = player.blockPosition();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 1500; i++) {
            pos.set(origin.getX() + random.nextInt(49) - 24,
                    origin.getY() + random.nextInt(35) - 10,
                    origin.getZ() + random.nextInt(49) - 24);
            if (!level.hasChunkAt(pos)) continue;
            if (level.getBlockState(pos).is(BlockTags.LEAVES) && random.nextDouble() < chance) {
                level.removeBlock(pos, false);
            }
        }
    }

    private static void tryPyramid(ServerLevel level, ServerPlayer player) {
        RandomSource random = level.getRandom();
        double angle = random.nextDouble() * Math.PI * 2;
        double radius = 32 + random.nextInt(48);
        int cx = Mth.floor(player.getX() + Math.cos(angle) * radius);
        int cz = Mth.floor(player.getZ() + Math.sin(angle) * radius);
        BlockPos center = new BlockPos(cx, SEA_LEVEL, cz);
        if (!level.hasChunkAt(center)) return;
        if (!level.getBiome(center).is(BiomeTags.IS_OCEAN)) return;
        if (!level.getBlockState(center).is(Blocks.WATER)) return;

        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, cx, cz);
        if (floor > SEA_LEVEL - 3 || floor < 45) return;    // only reasonably shallow sea
        int height = SEA_LEVEL + 3 - floor;                 // peak rises 3 blocks above the water
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                if (!level.hasChunkAt(new BlockPos(cx + dx * height, SEA_LEVEL, cz + dz * height))) return;
            }
        }
        // hollow stepped pyramid: one ring of blocks per layer
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int layer = 0; layer <= height; layer++) {
            int half = height - layer;
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != half) continue;
                    pos.set(cx + dx, floor - 1 + layer, cz + dz);
                    level.setBlock(pos, (layer == height ? Blocks.CHISELED_SANDSTONE : layer % 4 == 3 ? Blocks.CUT_SANDSTONE : Blocks.SANDSTONE).defaultBlockState(), 2);
                }
            }
        }
    }

    private static void strengthenMobs(MinecraftServer server, ServerPlayer player) {
        String mobs = "@e[type=#animationlife:hostile,distance=..64,tag=!av_buffed]";
        QuestManager.runCommand(server, player, "effect give " + mobs + " minecraft:strength infinite 1 true");
        QuestManager.runCommand(server, player, "effect give " + mobs + " minecraft:resistance infinite 0 true");
        QuestManager.runCommand(server, player, "effect give " + mobs + " minecraft:speed infinite 0 true");
        QuestManager.runCommand(server, player, "tag " + mobs + " add av_buffed");
    }
}
