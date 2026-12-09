package com.questbook.studio;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Reads and writes the quest files ({@code reglas/*.properties} plus
 * {@code lista.txt}) used by the mod.
 */
public class QuestStore {

    public static final String[] OBJECTIVE_TYPES = {
            "BREAK_BLOCK",
            "KILL_ENTITY",
            "COLLECT_ITEM",
            "CRAFT_ITEM",
            "EXPLORE_BIOME",
            "JUMP",
            "TRAVEL_DISTANCE",
            "SHOOT_ENTITY"
    };

    public static class Objective {
        public String type = "KILL_ENTITY";
        public String target = "minecraft:zombie";
        public String description = "";
        public int amount = 1;

        public Objective copy() {
            Objective copy = new Objective();
            copy.type = type;
            copy.target = target;
            copy.description = description;
            copy.amount = amount;
            return copy;
        }
    }

    public static class Definition {
        public String fileName = "";
        public String id = "";
        public String title = "";
        public String description = "";

        public List<Objective> objectives = new ArrayList<>();

        public String rewardTitle = "";
        public String rewardGroup = "";
        public double rewardHealth = 0;
        public double rewardDamage = 0;
        public double rewardArrowDamage = 0;
        public double rewardJump = 0;
        public double rewardSpeed = 0;

        @Override
        public String toString() {
            return title == null || title.isBlank() ? "(nueva mision)" : title;
        }

        public Definition copy() {
            Definition copy = new Definition();
            copy.fileName = fileName;
            copy.id = id;
            copy.title = title;
            copy.description = description;
            copy.rewardTitle = rewardTitle;
            copy.rewardGroup = rewardGroup;
            copy.rewardHealth = rewardHealth;
            copy.rewardDamage = rewardDamage;
            copy.rewardArrowDamage = rewardArrowDamage;
            copy.rewardJump = rewardJump;
            copy.rewardSpeed = rewardSpeed;

            for (Objective objective : objectives) {
                copy.objectives.add(objective.copy());
            }

            return copy;
        }

        public String toProperties() {
            StringBuilder builder = new StringBuilder();

            builder.append("id=").append(id).append('\n');
            builder.append("title=").append(title).append('\n');
            builder.append("description=").append(description).append('\n');
            builder.append('\n');

            for (int index = 0; index < objectives.size(); index++) {
                Objective objective = objectives.get(index);
                int number = index + 1;

                builder.append("objective.").append(number).append(".type=")
                        .append(objective.type).append('\n');
                builder.append("objective.").append(number).append(".target=")
                        .append(objective.target).append('\n');
                builder.append("objective.").append(number).append(".description=")
                        .append(objective.description).append('\n');
                builder.append("objective.").append(number).append(".amount=")
                        .append(objective.amount).append('\n');
                builder.append('\n');
            }

            if (!rewardTitle.isBlank()) {
                builder.append("reward.title=").append(rewardTitle).append('\n');
            }
            if (!rewardGroup.isBlank()) {
                builder.append("reward.group=").append(rewardGroup).append('\n');
            }
            if (rewardHealth != 0) {
                builder.append("reward.health=").append(number(rewardHealth)).append('\n');
            }
            if (rewardDamage != 0) {
                builder.append("reward.damage=").append(number(rewardDamage)).append('\n');
            }
            if (rewardArrowDamage != 0) {
                builder.append("reward.arrow_damage=").append(number(rewardArrowDamage)).append('\n');
            }
            if (rewardJump != 0) {
                builder.append("reward.jump=").append(number(rewardJump)).append('\n');
            }
            if (rewardSpeed != 0) {
                builder.append("reward.speed=").append(number(rewardSpeed)).append('\n');
            }

            return builder.toString();
        }

        private static String number(double value) {
            if (value == Math.floor(value)) {
                return String.valueOf((long) value);
            }
            return String.valueOf(value);
        }
    }

    private final Path folder;

    public QuestStore(Path folder) {
        this.folder = folder;
    }

    public Path getFolder() {
        return folder;
    }

    public void ensureFolder(Path defaults) throws IOException {
        Files.createDirectories(folder);

        Path index = folder.resolve("lista.txt");

        boolean hasProperties;

        try (var stream = Files.list(folder)) {
            hasProperties = stream.anyMatch(path ->
                    path.getFileName().toString().endsWith(".properties"));
        }

        if (Files.exists(index) && hasProperties) {
            return;
        }

        if (defaults != null && Files.isDirectory(defaults)) {
            try (var stream = Files.list(defaults)) {
                for (Path source : stream.toList()) {
                    if (Files.isRegularFile(source)) {
                        Path target = folder.resolve(source.getFileName().toString());

                        if (!Files.exists(target)) {
                            Files.copy(source, target,
                                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        }
                    }
                }
            }

            if (!Files.exists(index)) {
                writeIndex();
            }
        } else {
            Files.writeString(index, "", StandardCharsets.UTF_8);
        }
    }

    public List<Definition> loadAll() throws IOException {
        List<Definition> definitions = new ArrayList<>();
        Path index = folder.resolve("lista.txt");

        if (!Files.exists(index)) {
            return definitions;
        }

        for (String rawName : Files.readAllLines(index, StandardCharsets.UTF_8)) {
            String name = rawName.trim();

            if (name.isEmpty() || name.startsWith("#")) {
                continue;
            }

            Path file = folder.resolve(name);

            if (!Files.exists(file)) {
                continue;
            }

            Properties properties = new Properties();

            try (InputStream input = Files.newInputStream(file)) {
                properties.load(new java.io.InputStreamReader(input, StandardCharsets.UTF_8));
            }

            definitions.add(fromProperties(properties, name));
        }

        return definitions;
    }

    private Definition fromProperties(Properties properties, String fileName) {
        Definition definition = new Definition();
        definition.fileName = fileName;
        definition.id = properties.getProperty("id", "");
        definition.title = properties.getProperty("title", "");
        definition.description = properties.getProperty("description", "");

        int index = 1;

        while (properties.getProperty("objective." + index + ".type") != null) {
            Objective objective = new Objective();
            String prefix = "objective." + index + ".";

            objective.type = properties.getProperty(prefix + "type", "KILL_ENTITY");
            objective.target = properties.getProperty(prefix + "target", "");
            objective.description = properties.getProperty(prefix + "description", "");
            objective.amount = parse(properties.getProperty(prefix + "amount"), 1);

            definition.objectives.add(objective);
            index++;
        }

        if (definition.objectives.isEmpty()
                && properties.getProperty("objective.type") != null) {
            Objective objective = new Objective();
            objective.type = properties.getProperty("objective.type", "KILL_ENTITY");
            objective.target = properties.getProperty("objective.target", "");
            objective.description = properties.getProperty("objective.description", "");
            objective.amount = parse(properties.getProperty("objective.amount"), 1);
            definition.objectives.add(objective);
        }

        definition.rewardTitle = properties.getProperty("reward.title", "");
        definition.rewardGroup = properties.getProperty("reward.group", "");
        definition.rewardHealth = parse(properties.getProperty("reward.health"), 0);
        definition.rewardDamage = parse(properties.getProperty("reward.damage"), 0);
        definition.rewardArrowDamage = parse(properties.getProperty("reward.arrow_damage"), 0);
        definition.rewardJump = parse(properties.getProperty("reward.jump"), 0);
        definition.rewardSpeed = parse(properties.getProperty("reward.speed"), 0);

        return definition;
    }

    private int parse(String value, int fallback) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception exception) {
            return fallback;
        }
    }

    private double parse(String value, double fallback) {
        try {
            return Double.parseDouble(value.trim());
        } catch (Exception exception) {
            return fallback;
        }
    }

    public void save(Definition definition) throws IOException {
        Files.createDirectories(folder);

        if (definition.fileName == null || definition.fileName.isBlank()) {
            definition.fileName = sanitize(definition.id) + ".properties";
        }

        try (OutputStream output = Files.newOutputStream(folder.resolve(definition.fileName))) {
            output.write(definition.toProperties().getBytes(StandardCharsets.UTF_8));
        }

        writeIndex();
    }

    public void delete(Definition definition) throws IOException {
        if (definition.fileName != null && !definition.fileName.isBlank()) {
            Files.deleteIfExists(folder.resolve(definition.fileName));
        }

        writeIndex();
    }

    public void writeIndex() throws IOException {
        List<String> names = new ArrayList<>();

        try (var stream = Files.list(folder)) {
            for (Path path : stream.toList()) {
                String name = path.getFileName().toString();

                if (name.endsWith(".properties")) {
                    names.add(name);
                }
            }
        }

        names.sort(String::compareToIgnoreCase);

        Files.writeString(
                folder.resolve("lista.txt"),
                String.join("\n", names) + (names.isEmpty() ? "" : "\n"),
                StandardCharsets.UTF_8
        );
    }

    public static String sanitize(String value) {
        return value.trim().toLowerCase()
                .replaceAll("[^a-z0-9_]", "_");
    }
}
