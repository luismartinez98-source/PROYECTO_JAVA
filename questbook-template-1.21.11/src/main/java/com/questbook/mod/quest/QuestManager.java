
package com.questbook.mod.quest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QuestManager {

    private final Map<String, Quest> quests;
    private final Map<String, QuestProgress> progress;

    public QuestManager() {
        quests = new HashMap<>();
        progress = new HashMap<>();
    }

    // Registers a new quest
    public void registerQuest(Quest quest) {
        if (quest == null) {
            throw new IllegalArgumentException("Quest cannot be null.");
        }

        if (quests.containsKey(quest.getId())) {
            throw new IllegalArgumentException("Quest already registered.");
        }

        quests.put(quest.getId(), quest);
        progress.put(quest.getId(), new QuestProgress(quest.getId()));
    }

    // Activates an available quest
    public boolean activateQuest(String questId) {
        QuestProgress questProgress = progress.get(questId);

        if (questProgress == null) {
            return false;
        }

        if (questProgress.isActive() || questProgress.isCompleted()) {
            return false;
        }

        questProgress.activate();
        return true;
    }

    // Checks whether an active quest has been completed
    public void updateQuestStatus(String questId) {
        Quest quest = quests.get(questId);
        QuestProgress questProgress = progress.get(questId);

        if (quest == null || questProgress == null) {
            return;
        }

        if (questProgress.isActive() && quest.isCompleted()) {
            questProgress.complete();
        }
    }

    // Returns available quests
    public List<Quest> getAvailableQuests() {
        List<Quest> available = new ArrayList<>();

        for (Quest quest : quests.values()) {
            QuestProgress questProgress = progress.get(quest.getId());

            if (!questProgress.isActive()
                    && !questProgress.isCompleted()) {
                available.add(quest);
            }
        }

        return List.copyOf(available);
    }

    // Returns active quests
    public List<Quest> getActiveQuests() {
        List<Quest> active = new ArrayList<>();

        for (Quest quest : quests.values()) {
            QuestProgress questProgress = progress.get(quest.getId());

            if (questProgress.isActive()) {
                active.add(quest);
            }
        }

        return List.copyOf(active);
    }

    // Returns completed quests
    public List<Quest> getCompletedQuests() {
        List<Quest> completed = new ArrayList<>();

        for (Quest quest : quests.values()) {
            QuestProgress questProgress = progress.get(quest.getId());

            if (questProgress.isCompleted()) {
                completed.add(quest);
            }
        }

        return List.copyOf(completed);
    }

    // Searches for a quest by ID
    public Quest getQuest(String questId) {
        return quests.get(questId);
    }

    // Returns the progress of a specific quest
    public QuestProgress getQuestProgress(String questId) {
        return progress.get(questId);
    }


    // Updates active objectives that match the player's action
    public void addProgress(
            ObjectiveType type,
            String targetId,
            int amount
    ) {
        for (Quest quest : getActiveQuests()) {

            for (QuestObjective objective : quest.getObjectives()) {

                if (objective.getType() == type
                        && objective.getTargetId().equals(targetId)) {

                    objective.addProgress(amount);
                    updateQuestStatus(quest.getId());
                }
            }
        }
    }

    public List<Quest> getAllQuests() {
        return List.copyOf(quests.values());
    }
}
