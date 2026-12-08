
package com.questbook.mod.event;

import com.questbook.mod.QuestBook;
import com.questbook.mod.quest.ObjectiveType;
import com.questbook.mod.quest.Quest;
import com.questbook.mod.quest.QuestObjective;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class QuestEvents {

    public static void register() {

        // EVENT 1: Detect when a player breaks a block
        PlayerBlockBreakEvents.AFTER.register(
                (world, player, pos, state, blockEntity) -> {

                    // Get the identifier of the broken block
                    String blockId = BuiltInRegistries.BLOCK
                            .getKey(state.getBlock())
                            .toString();

                    // Update matching quest objectives
                    QuestBook.QUEST_MANAGER.addProgress(
                            ObjectiveType.BREAK_BLOCK,
                            blockId,
                            1
                    );

                    // Only display messages to a server player
                    if (!(player instanceof ServerPlayer serverPlayer)) {
                        return;
                    }

                    if (blockId.equals("minecraft:oak_log")) {

                        Quest quest = QuestBook.QUEST_MANAGER
                                .getQuest("first_steps");

                        if (quest != null) {

                            QuestObjective objective =
                                    quest.getObjectives().get(0);

                            serverPlayer.displayClientMessage(
                                    Component.literal(
                                            "First Steps: "
                                                    + objective.getCurrentAmount()
                                                    + "/"
                                                    + objective.getRequiredAmount()
                                    ),
                                    false
                            );

                            if (QuestBook.QUEST_MANAGER
                                    .getQuestProgress("first_steps")
                                    .isCompleted()) {

                                serverPlayer.displayClientMessage(
                                        Component.literal(
                                                "Quest completed!"
                                        ),
                                        false
                                );
                            }
                        }
                    }
                }
        );

        // EVENT 2: Detect when a living entity dies
        ServerLivingEntityEvents.AFTER_DEATH.register(
                (entity, damageSource) -> {

                    // Check whether a player caused the death
                    if (!(damageSource.getEntity()
                            instanceof ServerPlayer killer)) {
                        return;
                    }

                    // Get the identifier of the killed entity
                    String entityId = BuiltInRegistries.ENTITY_TYPE
                            .getKey(entity.getType())
                            .toString();

                    // Update matching quest objectives
                    QuestBook.QUEST_MANAGER.addProgress(
                            ObjectiveType.KILL_ENTITY,
                            entityId,
                            1
                    );

                    // Display progress for Zombie Hunter
                    if (entityId.equals("minecraft:zombie")) {

                        Quest quest = QuestBook.QUEST_MANAGER
                                .getQuest("zombie_hunter");

                        if (quest != null) {

                            QuestObjective objective =
                                    quest.getObjectives().get(0);

                            killer.displayClientMessage(
                                    Component.literal(
                                            "Zombie Hunter: "
                                                    + objective.getCurrentAmount()
                                                    + "/"
                                                    + objective.getRequiredAmount()
                                    ),
                                    false
                            );

                            if (QuestBook.QUEST_MANAGER
                                    .getQuestProgress("zombie_hunter")
                                    .isCompleted()) {

                                killer.displayClientMessage(
                                        Component.literal(
                                                "Zombie Hunter completed!"
                                        ),
                                        false
                                );
                            }
                        }
                    }
                }
        );
    }
}
