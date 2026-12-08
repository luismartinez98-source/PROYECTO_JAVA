package com.questbook.mod.quest;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Persists the quest state in a plain text file inside the game config folder.
 *
 * <p>Writing happens on a dedicated background thread so the game thread never
 * blocks on disk input/output while the player is progressing. The game thread
 * only builds a small immutable snapshot (a String) and hands it over.</p>
 */
public final class QuestStorage {

    private static final Path SAVE_FILE = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("questbook-progress.txt");

    private static final Path REPORT_FILE = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("questbook-report.txt");

    private static final ExecutorService IO_EXECUTOR =
            Executors.newSingleThreadExecutor(task -> {
                Thread thread = new Thread(task, "QuestBook-IO");
                thread.setDaemon(true);
                return thread;
            });

    private static final ScheduledExecutorService REPORT_EXECUTOR =
            Executors.newSingleThreadScheduledExecutor(task -> {
                Thread thread = new Thread(task, "QuestBook-Report");
                thread.setDaemon(true);
                return thread;
            });

    private static volatile boolean reportStarted = false;

    private QuestStorage() {
    }

    // ------------------------------------------------------------------
    // Saving
    // ------------------------------------------------------------------

    /**
     * Asks the background thread to write the current state.
     */
    public static void requestSave(QuestManager manager) {
        final String snapshot = serialize(manager);

        IO_EXECUTOR.execute(() -> writeSnapshot(snapshot));
    }

    public static void saveNow(QuestManager manager) {
        writeSnapshot(serialize(manager));
    }

    private static void writeSnapshot(String snapshot) {
        try {
            Files.createDirectories(SAVE_FILE.getParent());

            Path temporary = SAVE_FILE.resolveSibling(SAVE_FILE.getFileName() + ".tmp");
            Files.writeString(temporary, snapshot, StandardCharsets.UTF_8);
            Files.move(
                    temporary,
                    SAVE_FILE,
                    StandardCopyOption.REPLACE_EXISTING
            );
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private static String serialize(QuestManager manager) {
        StringBuilder builder = new StringBuilder();

        builder.append("# The adventurer's book - progress file\n");
        builder.append("# quest|<id>|<active>|<completed>\n");
        builder.append("# objective|<quest id>|<index>|<amount>\n");
        builder.append("# upgrade|<group>|<upgrade id>\n");

        for (Quest quest : manager.getAllQuests()) {
            QuestProgress progress = manager.getQuestProgress(quest.getId());

            if (progress == null) {
                continue;
            }

            builder.append("quest|")
                    .append(quest.getId()).append('|')
                    .append(progress.isActive()).append('|')
                    .append(progress.isCompleted()).append('\n');

            List<QuestObjective> objectives = quest.getObjectives();

            for (int index = 0; index < objectives.size(); index++) {
                builder.append("objective|")
                        .append(quest.getId()).append('|')
                        .append(index).append('|')
                        .append(objectives.get(index).getCurrentAmount()).append('\n');
            }

            Upgrade upgrade = quest.getUpgrade();

            if (upgrade != null && manager.isUpgradeActive(upgrade.getId())) {
                builder.append("upgrade|")
                        .append(upgrade.getGroup()).append('|')
                        .append(upgrade.getId()).append('\n');
            }
        }

        return builder.toString();
    }

    // ------------------------------------------------------------------
    // Loading
    // ------------------------------------------------------------------

    public static void load(QuestManager manager) {
        if (!Files.exists(SAVE_FILE)) {
            return;
        }

        try {
            List<String> lines = Files.readAllLines(SAVE_FILE, StandardCharsets.UTF_8);

            for (String line : lines) {
                String trimmed = line.trim();

                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }

                String[] parts = trimmed.split("\\|");

                if (parts.length < 3) {
                    continue;
                }

                switch (parts[0]) {
                    case "quest" -> loadQuest(manager, parts);
                    case "objective" -> loadObjective(manager, parts);
                    case "upgrade" -> loadUpgrade(manager, parts);
                    default -> {
                    }
                }
            }
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private static void loadQuest(QuestManager manager, String[] parts) {
        if (parts.length < 4) {
            return;
        }

        String questId = parts[1];
        boolean active = Boolean.parseBoolean(parts[2]);
        boolean completed = Boolean.parseBoolean(parts[3]);

        QuestProgress progress = manager.getQuestProgress(questId);

        if (progress != null) {
            progress.restoreState(active, completed);
        }
    }

    private static void loadObjective(QuestManager manager, String[] parts) {
        if (parts.length < 4) {
            return;
        }

        Quest quest = manager.getQuest(parts[1]);

        if (quest == null) {
            return;
        }

        try {
            int index = Integer.parseInt(parts[2]);
            int amount = Integer.parseInt(parts[3]);
            List<QuestObjective> objectives = quest.getObjectives();

            if (index >= 0 && index < objectives.size()) {
                objectives.get(index).setCurrentAmount(amount);
            }
        } catch (NumberFormatException ignored) {
            // Malformed line, keep the default value.
        }
    }

    private static void loadUpgrade(QuestManager manager, String[] parts) {
        if (parts.length < 3) {
            return;
        }

        manager.setUpgradeActive(parts[2], true);
    }

    // ------------------------------------------------------------------
    // Background report (threads demonstration)
    // ------------------------------------------------------------------

    /**
     * Starts a background thread that writes a readable mission report every
     * minute, without touching the game thread.
     */
    public static void startReportThread(QuestManager manager) {
        if (reportStarted) {
            return;
        }

        reportStarted = true;

        REPORT_EXECUTOR.scheduleAtFixedRate(
                () -> writeReport(manager),
                60L,
                60L,
                TimeUnit.SECONDS
        );
    }

    private static void writeReport(QuestManager manager) {
        StringBuilder builder = new StringBuilder();

        builder.append("The adventurer's book - mission report\n");
        builder.append("generated by thread: ")
                .append(Thread.currentThread().getName())
                .append("\n\n");

        builder.append("Completed quests:\n");

        List<String> completed = new ArrayList<>();

        for (Quest quest : manager.getCompletedQuests()) {
            completed.add("  - " + quest.getTitle());
        }

        if (completed.isEmpty()) {
            builder.append("  (none yet)\n");
        } else {
            completed.forEach(line -> builder.append(line).append('\n'));
        }

        builder.append("\nActive quests:\n");

        for (Quest quest : manager.getActiveQuests()) {
            builder.append("  - ")
                    .append(quest.getTitle())
                    .append(" (")
                    .append(quest.getProgressText())
                    .append(")\n");
        }

        builder.append("\nActive upgrades:\n");

        for (Upgrade upgrade : manager.getUpgrades()) {
            if (manager.isUpgradeActive(upgrade.getId())) {
                builder.append("  - ").append(upgrade.getTitle()).append('\n');
            }
        }

        try {
            Files.createDirectories(REPORT_FILE.getParent());
            Files.writeString(REPORT_FILE, builder.toString(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    public static Path getSaveFile() {
        return SAVE_FILE;
    }
}
