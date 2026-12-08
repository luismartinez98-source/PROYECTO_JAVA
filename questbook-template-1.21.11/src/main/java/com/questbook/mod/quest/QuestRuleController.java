package com.questbook.mod.quest;

import com.questbook.mod.QuestBook;

import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

/**
 * Reads the quest definitions.
 *
 * <p>If the game config folder contains a {@code reglas/lista.txt} file the
 * quests are read from there (so the Swing Studio can edit them without
 * rebuilding the mod). Otherwise the definitions bundled in the jar are used.</p>
 */
public class QuestRuleController {

    private static final String RULES_PATH = "reglas/";

    public static Path externalFolder() {
        return FabricLoader.getInstance()
                .getConfigDir()
                .resolve("reglas");
    }

    public static boolean usingExternalFolder() {
        return Files.exists(externalFolder().resolve("lista.txt"));
    }

    public static void loadRules(QuestManager manager) {
        int loaded = usingExternalFolder()
                ? loadFromFolder(manager, externalFolder())
                : loadFromClasspath(manager);

        QuestBook.LOGGER.info(
                "QuestBook loaded {} quest rules ({}).",
                loaded,
                usingExternalFolder() ? "config/reglas" : "classpath"
        );
    }

    // ------------------------------------------------------------------
    // Sources
    // ------------------------------------------------------------------

    private static int loadFromFolder(QuestManager manager, Path folder) {
        int loaded = 0;

        try {
            List<String> names = Files.readAllLines(
                    folder.resolve("lista.txt"),
                    StandardCharsets.UTF_8
            );

            for (String rawName : names) {
                String fileName = rawName.trim();

                if (fileName.isEmpty() || fileName.startsWith("#")) {
                    continue;
                }

                try (InputStream input = Files.newInputStream(folder.resolve(fileName))) {
                    Properties properties = new Properties();
                    properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));

                    loaded += register(manager, parse(properties), fileName);
                } catch (Exception exception) {
                    QuestBook.LOGGER.error("Could not load quest file: " + fileName, exception);
                }
            }
        } catch (IOException exception) {
            QuestBook.LOGGER.error("Could not read config/reglas/lista.txt", exception);
        }

        return loaded;
    }

    private static int loadFromClasspath(QuestManager manager) {
        int loaded = 0;

        try (InputStream index = QuestRuleController.class
                .getClassLoader()
                .getResourceAsStream(RULES_PATH + "lista.txt")) {

            if (index == null) {
                QuestBook.LOGGER.error("Could not find reglas/lista.txt");
                return 0;
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(index, StandardCharsets.UTF_8))) {

                String fileName;

                while ((fileName = reader.readLine()) != null) {
                    String trimmed = fileName.trim();

                    if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                        continue;
                    }

                    try (InputStream input = QuestRuleController.class
                            .getClassLoader()
                            .getResourceAsStream(RULES_PATH + trimmed)) {

                        if (input == null) {
                            throw new IOException("File not found: " + trimmed);
                        }

                        Properties properties = new Properties();
                        properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));

                        loaded += register(manager, parse(properties), trimmed);
                    } catch (Exception exception) {
                        QuestBook.LOGGER.error("Could not load quest file: " + trimmed, exception);
                    }
                }
            }
        } catch (IOException exception) {
            QuestBook.LOGGER.error("Could not read quest rules index.", exception);
        }

        return loaded;
    }

    private static int register(QuestManager manager, Quest quest, String fileName) {
        if (quest == null) {
            return 0;
        }

        manager.registerQuest(quest);
        manager.activateQuest(quest.getId());

        QuestBook.LOGGER.info("Loaded and activated quest: {}", quest.getTitle());
        return 1;
    }

    // ------------------------------------------------------------------
    // Parsing
    // ------------------------------------------------------------------

    private static Quest parse(Properties properties) {
        String id = required(properties, "id");
        String title = required(properties, "title");
        String description = required(properties, "description");

        Quest quest = new Quest(id, title, description);

        loadObjectives(properties, quest);
        loadUpgrade(properties, quest);

        return quest;
    }

    private static void loadObjectives(Properties properties, Quest quest) {
        int index = 1;
        int added = 0;

        while (true) {
            String type = properties.getProperty("objective." + index + ".type");

            if (type == null) {
                break;
            }

            String prefix = "objective." + index + ".";

            quest.addObjective(
                    new QuestObjective(
                            ObjectiveType.valueOf(type.trim().toUpperCase()),
                            required(properties, prefix + "target"),
                            required(properties, prefix + "description"),
                            Integer.parseInt(required(properties, prefix + "amount"))
                    )
            );

            added++;
            index++;
        }

        if (added > 0) {
            return;
        }

        // Legacy single objective format.
        String legacyType = properties.getProperty("objective.type");

        if (legacyType != null) {
            quest.addObjective(
                    new QuestObjective(
                            ObjectiveType.valueOf(legacyType.trim().toUpperCase()),
                            required(properties, "objective.target"),
                            required(properties, "objective.description"),
                            Integer.parseInt(required(properties, "objective.amount"))
                    )
            );
        }
    }

    private static void loadUpgrade(Properties properties, Quest quest) {
        String health = properties.getProperty("reward.health");
        String damage = properties.getProperty("reward.damage");
        String arrowDamage = properties.getProperty("reward.arrow_damage");
        String jump = properties.getProperty("reward.jump");
        String speed = properties.getProperty("reward.speed");

        if (health == null && damage == null && arrowDamage == null
                && jump == null && speed == null) {
            return;
        }

        double healthValue = parse(health);
        double damageValue = parse(damage);
        double arrowValue = parse(arrowDamage);
        double jumpValue = parse(jump);
        double speedValue = parse(speed);

        if (healthValue == 0 && damageValue == 0 && arrowValue == 0
                && jumpValue == 0 && speedValue == 0) {
            return;
        }

        String upgradeTitle = properties.getProperty("reward.title", quest.getTitle());
        String group = properties.getProperty("reward.group", quest.getId());

        quest.setUpgrade(
                new Upgrade(
                        quest.getId(),
                        upgradeTitle,
                        group,
                        healthValue,
                        damageValue,
                        arrowValue,
                        jumpValue,
                        speedValue
                )
        );
    }

    private static double parse(String value) {
        if (value == null || value.isBlank()) {
            return 0.0D;
        }

        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException exception) {
            return 0.0D;
        }
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing required property: " + key);
        }

        return value.trim();
    }
}
