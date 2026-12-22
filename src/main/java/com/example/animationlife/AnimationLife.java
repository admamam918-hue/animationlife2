package com.example.animationlife;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AnimationLife implements ModInitializer {
    public static final String MOD_ID = "animationlife";
    public static final int PREP_DURATION_SECONDS = 20 * 60; // 20 دقيقة (1200 ثانية)

    private static final Map<UUID, PrepState> PREP_STATES = new HashMap<>();

    @Override
    public void onInitialize() {
        ModContent.initialize();

        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            if (!state.is(ModContent.CRYSTAL_BLOCK)) {
                return true;
            }
            if (!player.isCreative() && !player.getMainHandItem().is(ModContent.CAN_BREAK_CRYSTAL)) {
                player.sendSystemMessage(Component.literal("الكريستال لا ينكسر إلا بفأس ألماس أو أقوى."));
                return false;
            }
            return true;
        });

        // عند كسر الكريستال بأداة مناسبة: إسقاط 64 شظية، ظهور Herobrine، وبدء مؤقت تجهيز 20 دقيقة
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (!state.is(ModContent.CRYSTAL_BLOCK)) {
                return;
            }
            if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
                return;
            }

            // Herobrine appears next to the player (named + tagged so the quest can find him)
            QuestManager.runCommand(serverLevel.getServer(), serverPlayer,
                "summon minecraft:mannequin ~2 ~ ~ {profile:{texture:'animationlife:entity/herobrine.png',model:'slim'},Tags:[\"av_herobrine\"],CustomName:\"Herobrine\",CustomNameVisible:1b,Invulnerable:1b,immovable:1b,hide_description:1b}");

            // the world starts to change (leaves, sea pyramids, stronger mobs)
            CorruptionManager.corrupt(serverPlayer);

            // 64 shards straight into the inventory
            QuestManager.runCommand(serverLevel.getServer(), serverPlayer, "give @s animationlife:crystal_shard 64");

            PrepState prep = PREP_STATES.computeIfAbsent(serverPlayer.getUUID(), id -> new PrepState());
            prep.active = true;
            prep.secondsRemaining = PREP_DURATION_SECONDS;

            serverPlayer.sendSystemMessage(
                Component.literal("Herobrine: ظهرت لك! خذ الـ 64 شظية وجهّز حالك خلال 20 دقيقة. العالم العادي لن يبقى كما كان...")
            );
            serverLevel.playSound(
                null,
                pos,
                SoundEvents.ENDER_DRAGON_GROWL,
                SoundSource.HOSTILE,
                0.85f,
                0.85f
            );
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (player.tickCount % 20 == 0) {
                    tickPrep(server, player);
                    EventManager.tick(server, player);
                }
            }
            QuestManager.tick(server);
            CorruptionManager.tick(server);
        });
    }

    private static void tickPrep(MinecraftServer server, ServerPlayer player) {
        PrepState prep = PREP_STATES.get(player.getUUID());
        if (prep == null || !prep.active) {
            return;
        }

        prep.secondsRemaining -= 1;
        if (prep.secondsRemaining > 0) {
            // countdown above the hotbar
            QuestManager.runCommand(server, player, "title @s actionbar {\"text\":\"الوقت المتبقي  "
                + String.format("%02d:%02d", prep.secondsRemaining / 60, prep.secondsRemaining % 60)
                + "\",\"color\":\"gold\"}");
            return;
        }

        prep.active = false;
        prep.secondsRemaining = 0;
        player.sendSystemMessage(Component.literal("Herobrine: انتهى الوقت. هم قادمون..."));
        EventManager.start(server, player);
    }

    private static class PrepState {
        boolean active = false;
        int secondsRemaining = 0;
    }
}
