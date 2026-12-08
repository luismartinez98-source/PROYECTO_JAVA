
package com.questbook.mod.quest;

public class QuestTest {

    public static void main(String[] args) {

        // 1. Create the quest manager
        QuestManager manager = new QuestManager();

        // 2. Create a new quest
        Quest woodQuest = new Quest(
                "first_steps",
                "First Steps",
                "Collect 5 blocks of wood."
        );

        // 3. Create and add an objective
        QuestObjective woodObjective = new QuestObjective(
                ObjectiveType.BREAK_BLOCK,
                "minecraft:oak_log",
                "Break 5 oak logs",
                5
        );

        woodQuest.addObjective(woodObjective);

        // 4. Register the quest
        manager.registerQuest(woodQuest);

        System.out.println("=== QUEST REGISTERED ===");
        System.out.println("Available quests: "
                + manager.getAvailableQuests().size());

        // 5. Activate the quest
        manager.activateQuest("first_steps");

        System.out.println("\n=== QUEST ACTIVATED ===");
        System.out.println("Active quests: "
                + manager.getActiveQuests().size());

        // 6. Simulate collecting 5 blocks of wood
        woodObjective.addProgress(5);

        System.out.println("\n=== OBJECTIVE PROGRESS ===");
        System.out.println("Current progress: "
                + woodObjective.getCurrentAmount()
                + "/"
                + woodObjective.getRequiredAmount());

        // 7. Update the quest status
        manager.updateQuestStatus("first_steps");

        System.out.println("\n=== QUEST COMPLETED ===");
        System.out.println("Available quests: "
                + manager.getAvailableQuests().size());
        System.out.println("Active quests: "
                + manager.getActiveQuests().size());
        System.out.println("Completed quests: "
                + manager.getCompletedQuests().size());

        System.out.println("\nQuest status: "
                + manager.getQuestProgress("first_steps").isCompleted());
    }
}
