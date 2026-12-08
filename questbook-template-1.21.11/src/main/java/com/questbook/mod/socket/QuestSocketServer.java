package com.questbook.mod.socket;

import com.questbook.mod.QuestBook;
import com.questbook.mod.quest.Quest;
import com.questbook.mod.quest.QuestProgress;
import com.questbook.mod.quest.QuestStorage;
import com.questbook.mod.quest.Upgrade;

import net.minecraft.server.MinecraftServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Tiny text protocol server used by the Adventurer's Book Studio.
 *
 * <p>It listens on all interfaces (so other computers on the LAN can connect)
 * and answers one line per command:</p>
 *
 * <pre>
 * LIST        -> QUEST|id|title|active|completed|progress ... END
 * UPGRADES    -> UPGRADE|id|title|active ... END
 * RESET       -> OK|reset
 * SUBSCRIBE   -> OK|subscribed, then ACHIEVEMENT|quest|upgrade events
 * </pre>
 */
public final class QuestSocketServer {

    public static final int PORT = 25566;

    private static final List<PrintWriter> SUBSCRIBERS = new CopyOnWriteArrayList<>();

    private static volatile ServerSocket serverSocket;
    private static volatile MinecraftServer server;

    private QuestSocketServer() {
    }

    public static void start(MinecraftServer minecraftServer) {
        if (serverSocket != null) {
            server = minecraftServer;
            return;
        }

        server = minecraftServer;

        Thread thread = new Thread(QuestSocketServer::acceptLoop, "QuestBook-Socket");
        thread.setDaemon(true);
        thread.start();
    }

    public static void stop() {
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
            // Nothing else to do.
        }

        serverSocket = null;
        SUBSCRIBERS.clear();
    }

    public static boolean isRunning() {
        return serverSocket != null;
    }

    /**
     * Sends a line to every Studio instance that subscribed.
     */
    public static void broadcast(String line) {
        for (PrintWriter writer : SUBSCRIBERS) {
            try {
                writer.println(line);
                writer.flush();
            } catch (Exception exception) {
                SUBSCRIBERS.remove(writer);
            }
        }
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    private static void acceptLoop() {
        try (ServerSocket socket = new ServerSocket()) {
            socket.setReuseAddress(true);
            socket.bind(new InetSocketAddress("0.0.0.0", PORT));
            serverSocket = socket;

            QuestBook.LOGGER.info("Adventurer's Book socket listening on port {}", PORT);

            while (!socket.isClosed()) {
                Socket client = socket.accept();

                Thread handler = new Thread(
                        () -> handle(client),
                        "QuestBook-Socket-Client"
                );
                handler.setDaemon(true);
                handler.start();
            }
        } catch (IOException exception) {
            QuestBook.LOGGER.warn("Socket server stopped: {}", exception.getMessage());
        } finally {
            serverSocket = null;
        }
    }

    private static void handle(Socket client) {
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8),
                     true)) {

            String line;

            // One connection can send several commands (LIST, RELOAD, ...).
            while ((line = in.readLine()) != null) {
                switch (line.trim().toUpperCase(Locale.ROOT)) {
                    case "LIST" -> {
                        sendQuests(out);
                        out.println("END");
                    }
                    case "UPGRADES" -> {
                        sendUpgrades(out);
                        out.println("END");
                    }
                    case "RESET" -> {
                        resetProgress();
                        out.println("OK|reset");
                    }
                    case "RELOAD" -> {
                        reloadQuests();
                        out.println("OK|reloaded|" + QuestBook.QUEST_MANAGER.getAllQuests().size());
                    }
                    case "SUBSCRIBE" -> {
                        if (!SUBSCRIBERS.contains(out)) {
                            SUBSCRIBERS.add(out);
                        }

                        out.println("OK|subscribed");
                    }
                    case "" -> {
                        // Ignore empty lines.
                    }
                    default -> out.println("ERROR|unknown command");
                }
            }
        } catch (IOException ignored) {
            // Client disconnected.
        } finally {
            SUBSCRIBERS.removeIf(writer -> writer.checkError());
        }
    }

    private static void sendQuests(PrintWriter out) {
        for (Quest quest : QuestBook.QUEST_MANAGER.getAllQuests()) {
            QuestProgress progress = QuestBook.QUEST_MANAGER.getQuestProgress(quest.getId());

            out.println("QUEST|"
                    + quest.getId() + "|"
                    + quest.getTitle() + "|"
                    + (progress != null && progress.isActive()) + "|"
                    + (progress != null && progress.isCompleted()) + "|"
                    + quest.getProgressText());
        }
    }

    private static void sendUpgrades(PrintWriter out) {
        for (Upgrade upgrade : QuestBook.QUEST_MANAGER.getUpgrades()) {
            out.println("UPGRADE|"
                    + upgrade.getId() + "|"
                    + upgrade.getTitle() + "|"
                    + QuestBook.QUEST_MANAGER.isUpgradeActive(upgrade.getId()));
        }
    }

    private static void resetProgress() {
        MinecraftServer current = server;

        if (current == null) {
            QuestBook.QUEST_MANAGER.resetAllProgress();
            return;
        }

        current.execute(() -> {
            QuestBook.QUEST_MANAGER.resetAllProgress();
            QuestStorage.saveNow(QuestBook.QUEST_MANAGER);
        });
    }

    /**
     * Re-reads the quest files (config/reglas or the jar) and applies them to the
     * running world, so the book (K) shows the changes immediately.
     */
    private static int reloadQuests() {
        MinecraftServer current = server;

        Runnable task = () -> {
            QuestBook.QUEST_MANAGER.clearAll();
            com.questbook.mod.quest.QuestRuleController.loadRules(QuestBook.QUEST_MANAGER);
            QuestStorage.saveNow(QuestBook.QUEST_MANAGER);

            if (current != null) {
                for (var player : current.getPlayerList().getPlayers()) {
                    com.questbook.mod.event.UpgradeApplier.forget(player);
                    com.questbook.mod.event.UpgradeApplier.applyAll(
                            player,
                            QuestBook.QUEST_MANAGER
                    );
                }
            }
        };

        if (current == null) {
            task.run();
        } else {
            current.execute(task);
        }

        return QuestBook.QUEST_MANAGER.getAllQuests().size();
    }
}
