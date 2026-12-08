
package com.questbook.mod.event;

import com.questbook.mod.QuestBook;
import com.questbook.mod.quest.ObjectiveType;
import com.questbook.mod.quest.Quest;
import com.questbook.mod.quest.QuestObjective;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

public class QuestEvents {

    public static void register() {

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

                    // Display progress for our test quest
                    if (blockId.equals("minecraft:oak_log")) {

                        Quest quest = QuestBook.QUEST_MANAGER
                                .getQuest("first_steps");

                        if (quest != null) {

                            QuestObjective objective =
                                    quest.getObjectives().get(0);

                            player.displayClientMessage(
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

                                player.displayClientMessage(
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
    }
}
