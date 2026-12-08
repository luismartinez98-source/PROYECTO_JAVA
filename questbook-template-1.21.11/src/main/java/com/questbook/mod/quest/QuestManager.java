package com.questbook.mod.quest;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Central registry of quests, their progress and the unlocked upgrades.
 *
 * <p>This object lives on the logical server but is also read by the client
 * screens. In a single player world both sides share the JVM, which is why the
 * client can display the state directly. For real multiplayer support this
 * state would have to be synchronised through custom payloads.</p>
 */
public class QuestManager {

    private final Map<String, Quest> quests;
    private final Map<String, QuestProgress> progress;
    private final Map<String, Upgrade> upgrades;
    private final Map<String, String> activeByGroup;

    private final java.util.concurrent.ConcurrentLinkedQueue<QuestNotification> pendingNotifications;

    private long lastSaved = 0L;
    private volatile boolean storageReady = false;

    public QuestManager() {
        this.quests = new LinkedHashMap<>();
        this.progress = new HashMap<>();
        this.upgrades = new LinkedHashMap<>();
        this.activeByGroup = new HashMap<>();
        this.pendingNotifications = new java.util.concurrent.ConcurrentLinkedQueue<>();
    }

    // ------------------------------------------------------------------
    // Registration
    // ------------------------------------------------------------------

    public void registerQuest(Quest quest) {
        if (quest == null) {
            throw new IllegalArgumentException("Quest cannot be null.");
        }

        if (quests.containsKey(quest.getId())) {
            throw new IllegalArgumentException("Quest already registered.");
        }

        quests.put(quest.getId(), quest);
        progress.put(quest.getId(), new QuestProgress(quest.getId()));

        Upgrade upgrade = quest.getUpgrade();
        if (upgrade != null && upgrade.hasEffects()) {
            upgrades.put(upgrade.getId(), upgrade);
        }
    }

    // ------------------------------------------------------------------
    // Quest state
    // ------------------------------------------------------------------

    public boolean activateQuest(String questId) {
        QuestProgress questProgress = progress.get(questId);

        if (questProgress == null) {
            return false;
        }

        if (questProgress.isActive() || questProgress.isCompleted()) {
            return false;
        }

        questProgress.activate();
        touch();
        return true;
    }

    public void updateQuestStatus(String questId) {
        Quest quest = quests.get(questId);
        QuestProgress questProgress = progress.get(questId);

        if (quest == null || questProgress == null) {
            return;
        }

        if (questProgress.isActive() && quest.isCompleted()) {
            questProgress.complete();

            Upgrade upgrade = quest.getUpgrade();
            if (upgrade != null && upgrade.hasEffects()) {
                setUpgradeActive(upgrade.getId(), true);
                pendingNotifications.add(
                        new QuestNotification(quest.getTitle(), upgrade.getTitle())
                );

                com.questbook.mod.socket.QuestSocketServer.broadcast(
                        "ACHIEVEMENT|" + quest.getTitle() + "|" + upgrade.getTitle()
                );
            } else {
                pendingNotifications.add(
                        new QuestNotification(quest.getTitle(), null)
                );

                com.questbook.mod.socket.QuestSocketServer.broadcast(
                        "ACHIEVEMENT|" + quest.getTitle() + "|"
                );
            }

            touch();
        }
    }

    public List<Quest> getAvailableQuests() {
        List<Quest> available = new ArrayList<>();

        for (Quest quest : quests.values()) {
            QuestProgress questProgress = progress.get(quest.getId());

            if (!questProgress.isActive() && !questProgress.isCompleted()) {
                available.add(quest);
            }
        }

        return List.copyOf(available);
    }

    public List<Quest> getActiveQuests() {
        List<Quest> active = new ArrayList<>();

        for (Quest quest : quests.values()) {
            if (progress.get(quest.getId()).isActive()) {
                active.add(quest);
            }
        }

        return List.copyOf(active);
    }

    public List<Quest> getCompletedQuests() {
        List<Quest> completed = new ArrayList<>();

        for (Quest quest : quests.values()) {
            if (progress.get(quest.getId()).isCompleted()) {
                completed.add(quest);
            }
        }

        return List.copyOf(completed);
    }

    public Quest getQuest(String questId) {
        return quests.get(questId);
    }

    public QuestProgress getQuestProgress(String questId) {
        return progress.get(questId);
    }

    public List<Quest> getAllQuests() {
        return List.copyOf(quests.values());
    }

    // ------------------------------------------------------------------
    // Objective progress
    // ------------------------------------------------------------------

    /**
     * Adds progress to every active objective matching this action.
     */
    public void addProgress(ObjectiveType type, String targetId, int amount) {
        boolean changed = false;

        for (Quest quest : getActiveQuests()) {
            for (QuestObjective objective : quest.getObjectives()) {
                if (objective.getType() == type
                        && objective.getTargetId().equals(targetId)
                        && !objective.isCompleted()) {

                    objective.addProgress(amount);
                    updateQuestStatus(quest.getId());
                    changed = true;
                }
            }
        }

        if (changed) {
            touch();
        }
    }

    /**
     * Sets an absolute progress value, used by objectives that are measured
     * instead of counted (inventory contents, distance walked, ...).
     */
    public void setProgress(ObjectiveType type, String targetId, int amount) {
        boolean changed = false;

        for (Quest quest : getActiveQuests()) {
            for (QuestObjective objective : quest.getObjectives()) {
                if (objective.getType() == type
                        && objective.getTargetId().equals(targetId)
                        && objective.getCurrentAmount() != amount) {

                    objective.setCurrentAmount(amount);
                    updateQuestStatus(quest.getId());
                    changed = true;
                }
            }
        }

        if (changed) {
            touch();
        }
    }

    // ------------------------------------------------------------------
    // Upgrades
    // ------------------------------------------------------------------

    public List<Upgrade> getUpgrades() {
        List<Upgrade> list = new ArrayList<>(upgrades.values());
        list.sort(Comparator.comparing(Upgrade::getTitle));
        return list;
    }

    public Upgrade getUpgrade(String upgradeId) {
        return upgrades.get(upgradeId);
    }

    /**
     * Upgrades the player has actually unlocked: the ones whose quest is
     * completed, plus the ones that are currently active.
     */
    public List<Upgrade> getUnlockedUpgrades() {
        List<Upgrade> list = new ArrayList<>();

        for (Quest quest : quests.values()) {
            Upgrade upgrade = quest.getUpgrade();

            if (upgrade == null || !upgrade.hasEffects()) {
                continue;
            }

            QuestProgress questProgress = progress.get(quest.getId());

            boolean completed = questProgress != null && questProgress.isCompleted();

            if (completed || isUpgradeActive(upgrade.getId())) {
                list.add(upgrade);
            }
        }

        list.sort(Comparator.comparing(Upgrade::getTitle));
        return list;
    }

    public boolean isUpgradeActive(String upgradeId) {
        Upgrade upgrade = upgrades.get(upgradeId);

        if (upgrade == null) {
            return false;
        }

        return upgrade.getId().equals(activeByGroup.get(upgrade.getGroup()));
    }

    public String getActiveUpgradeId(String group) {
        return activeByGroup.get(group);
    }

    /**
     * Activates or deactivates an upgrade. Upgrades from the same group behave
     * like radio buttons: activating one automatically disables the others.
     *
     * @return true when the state changed
     */
    public boolean setUpgradeActive(String upgradeId, boolean active) {
        Upgrade upgrade = upgrades.get(upgradeId);

        if (upgrade == null) {
            return false;
        }

        String selected = activeByGroup.get(upgrade.getGroup());

        if (active) {
            if (upgradeId.equals(selected)) {
                return false;
            }

            activeByGroup.put(upgrade.getGroup(), upgradeId);
            touch();
            return true;
        }

        if (upgradeId.equals(selected)) {
            activeByGroup.remove(upgrade.getGroup());
            touch();
            return true;
        }

        return false;
    }

    /**
     * Toggles an upgrade, respecting the radio button rule of its group.
     */
    public boolean toggleUpgrade(String upgradeId) {
        return setUpgradeActive(upgradeId, !isUpgradeActive(upgradeId));
    }

    // ------------------------------------------------------------------
    // Notifications
    // ------------------------------------------------------------------

    public List<QuestNotification> drainNotifications() {
        if (pendingNotifications.isEmpty()) {
            return List.of();
        }

        List<QuestNotification> list = new ArrayList<>();

        QuestNotification notification;

        while ((notification = pendingNotifications.poll()) != null) {
            list.add(notification);
        }

        return list;
    }

    // ------------------------------------------------------------------
    // Persistence hooks
    // ------------------------------------------------------------------

    /**
     * Enables persistence. It stays disabled while the rules are being loaded so
     * a half-built quest list is never written over a valid save file.
     */
    public void setStorageReady(boolean ready) {
        this.storageReady = ready;
    }

    private void touch() {
        if (!storageReady) {
            return;
        }

        lastSaved = System.currentTimeMillis();
        QuestStorage.requestSave(this);
    }

    public long getLastSaved() {
        return lastSaved;
    }

    /**
     * Removes every quest from memory. Used before reloading the rule files.
     */
    public void clearAll() {
        quests.clear();
        progress.clear();
        upgrades.clear();
        activeByGroup.clear();
        pendingNotifications.clear();
    }

    /**
     * Resets every quest to its initial state: no progress, no completed quests
     * and no active upgrades. All quests are activated again, like a fresh
     * world.
     */
    public void resetAllProgress() {        for (Quest quest : quests.values()) {
            for (QuestObjective objective : quest.getObjectives()) {
                objective.setCurrentAmount(0);
            }

            progress.put(quest.getId(), new QuestProgress(quest.getId()));
        }

        activeByGroup.clear();
        pendingNotifications.clear();

        for (Quest quest : quests.values()) {
            activateQuest(quest.getId());
        }
    }

    /**
     * Restores a saved state. Used by {@link QuestStorage} on load.
     */
    public void restoreState(
            String questId,
            boolean active,
            boolean completed,
            List<Integer> objectiveProgress,
            String upgradeId,
            boolean upgradeActive
    ) {
        Quest quest = quests.get(questId);
        QuestProgress questProgress = progress.get(questId);

        if (quest == null || questProgress == null) {
            return;
        }

        List<QuestObjective> objectives = quest.getObjectives();

        for (int i = 0; i < objectives.size() && i < objectiveProgress.size(); i++) {
            objectives.get(i).setCurrentAmount(objectiveProgress.get(i));
        }

        questProgress.restoreState(active, completed);

        if (upgradeId != null && upgradeActive) {
            activeByGroup.put(
                    upgrades.get(upgradeId) != null
                            ? upgrades.get(upgradeId).getGroup()
                            : upgradeId,
                    upgradeId
            );
        }
    }
}
