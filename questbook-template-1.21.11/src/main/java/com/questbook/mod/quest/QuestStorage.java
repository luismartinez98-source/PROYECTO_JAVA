
package com.questbook.mod.quest;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

public class QuestStorage {

    private static final Path SAVE_FILE =
            FabricLoader.getInstance()
                    .getConfigDir()
                    .resolve("questbook-progress.properties");

    // Save all quest progress
    public static void save(QuestManager manager) {

        Properties properties = new Properties();

        for (Quest quest : manager.getAllQuests()) {

            String questId = quest.getId();

            QuestProgress progress =
                    manager.getQuestProgress(questId);

            properties.setProperty(
                    "quest." + questId + ".active",
                    String.valueOf(progress.isActive())
            );

            properties.setProperty(
                    "quest." + questId + ".completed",
                    String.valueOf(progress.isCompleted())
            );

            List<QuestObjective> objectives =
                    quest.getObjectives();

            for (int i = 0; i < objectives.size(); i++) {

                QuestObjective objective = objectives.get(i);

                properties.setProperty(
                        "objective." + questId + "." + i + ".progress",
                        String.valueOf(objective.getCurrentAmount())
                );
            }
        }

        try {
            Files.createDirectories(SAVE_FILE.getParent());

            try (OutputStream output =
                         Files.newOutputStream(SAVE_FILE)) {

                properties.store(output, "QuestBook Progress");
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Load saved quest progress
    public static void load(QuestManager manager) {

        if (!Files.exists(SAVE_FILE)) {
            return;
        }

        Properties properties = new Properties();

        try (InputStream input =
                     Files.newInputStream(SAVE_FILE)) {

            properties.load(input);

            for (Quest quest : manager.getAllQuests()) {

                String questId = quest.getId();

                boolean active = Boolean.parseBoolean(
                        properties.getProperty(
                                "quest." + questId + ".active",
                                "false"
                        )
                );

                boolean completed = Boolean.parseBoolean(
                        properties.getProperty(
                                "quest." + questId + ".completed",
                                "false"
                        )
                );

                List<QuestObjective> objectives =
                        quest.getObjectives();

                for (int i = 0; i < objectives.size(); i++) {

                    String key =
                            "objective." + questId + "." + i + ".progress";

                    String savedAmount =
                            properties.getProperty(key, "0");

                    try {
                        int amount = Integer.parseInt(savedAmount);
                        objectives.get(i).setCurrentAmount(amount);

                    } catch (NumberFormatException e) {
                        objectives.get(i).setCurrentAmount(0);
                    }
                }

                QuestProgress progress =
                        manager.getQuestProgress(questId);

                if (progress != null) {
                    progress.restoreState(active, completed);
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
