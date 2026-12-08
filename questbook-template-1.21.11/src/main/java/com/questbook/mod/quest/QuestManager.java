
package com.questbook.mod.quest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class QuestManager {

    private final Map<String, Quest> quests;
    private final Set<String> activeQuests;
    private final Set<String> completedQuests;

    public QuestManager() {
        quests = new HashMap<>();
        activeQuests = new HashSet<>();
        completedQuests = new HashSet<>();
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
    }

    // Activates an available quest
    public boolean activateQuest(String questId) {
        if (!quests.containsKey(questId)) {
            return false;
        }

        if (activeQuests.contains(questId)
                || completedQuests.contains(questId)) {
            return false;
        }

        activeQuests.add(questId);
        return true;
    }

    // Checks whether an active quest has been completed
    public void updateQuestStatus(String questId) {
        Quest quest = quests.get(questId);

        if (quest == null || !activeQuests.contains(questId)) {
            return;
        }

        if (quest.isCompleted()) {
            activeQuests.remove(questId);
            completedQuests.add(questId);
        }
    }

    // Returns available quests
    public List<Quest> getAvailableQuests() {
        List<Quest> available = new ArrayList<>();

        for (Quest quest : quests.values()) {
            String id = quest.getId();

            if (!activeQuests.contains(id)
                    && !completedQuests.contains(id)) {
                available.add(quest);
            }
        }

        return List.copyOf(available);
    }

    // Returns active quests
    public List<Quest> getActiveQuests() {
        List<Quest> active = new ArrayList<>();

        for (String id : activeQuests) {
            active.add(quests.get(id));
        }

        return List.copyOf(active);
    }

    // Returns completed quests
    public List<Quest> getCompletedQuests() {
        List<Quest> completed = new ArrayList<>();

        for (String id : completedQuests) {
            completed.add(quests.get(id));
        }

        return List.copyOf(completed);
    }

    // Searches for a quest by ID
    public Quest getQuest(String questId) {
        return quests.get(questId);
    }
}
