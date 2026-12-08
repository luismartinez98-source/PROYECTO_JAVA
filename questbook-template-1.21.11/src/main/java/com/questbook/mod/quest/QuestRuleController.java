
package com.questbook.mod.quest;

import com.questbook.mod.QuestBook;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public class QuestRuleController {

    private static final String RULES_PATH = "reglas/";

    public static void loadRules(QuestManager manager) {

        int loaded = 0;

        try (InputStream indexStream =
                     QuestRuleController.class.getClassLoader()
                             .getResourceAsStream(RULES_PATH + "lista.txt")) {

            if (indexStream == null) {
                QuestBook.LOGGER.error("Could not find reglas/lista.txt");
                return;
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(indexStream, StandardCharsets.UTF_8))) {

                String fileName;

                while ((fileName = reader.readLine()) != null) {

                    fileName = fileName.trim();

                    if (fileName.isEmpty() || fileName.startsWith("#")) {
                        continue;
                    }

                    try {
                        Quest quest = loadQuest(fileName);

                        if (quest != null) {
                            manager.registerQuest(quest);
                            manager.activateQuest(quest.getId());

                            loaded++;

                            QuestBook.LOGGER.info(
                                    "Loaded and activated quest: {}", quest.getTitle()
                            );
                        }

                    } catch (Exception e) {
                        QuestBook.LOGGER.error(
                                "Could not load quest file: " + fileName, e
                        );
                    }
                }
            }

        } catch (IOException e) {
            QuestBook.LOGGER.error("Could not read quest rules index.", e);
        }

        QuestBook.LOGGER.info("QuestBook loaded {} quest rules.", loaded);
    }

    private static Quest loadQuest(String fileName) throws IOException {

        String resourcePath = RULES_PATH + fileName;

        Properties properties = new Properties();

        try (InputStream input =
                     QuestRuleController.class.getClassLoader()
                             .getResourceAsStream(resourcePath)) {

            if (input == null) {
                throw new IOException("File not found: " + resourcePath);
            }

            properties.load(
                    new InputStreamReader(input, StandardCharsets.UTF_8)
            );
        }

        String id = required(properties, "id");
        String title = required(properties, "title");
        String description = required(properties, "description");

        ObjectiveType type = ObjectiveType.valueOf(
                required(properties, "objective.type").toUpperCase()
        );

        String target = required(properties, "objective.target");
        String objectiveDescription =
                required(properties, "objective.description");

        int amount = Integer.parseInt(
                required(properties, "objective.amount")
        );

        Quest quest = new Quest(id, title, description);

        quest.addObjective(
                new QuestObjective(
                        type,
                        target,
                        objectiveDescription,
                        amount
                )
        );

        return quest;
    }

    private static String required(
            Properties properties,
            String key
    ) {
        String value = properties.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing required property: " + key
            );
        }

        return value.trim();
    }
}
