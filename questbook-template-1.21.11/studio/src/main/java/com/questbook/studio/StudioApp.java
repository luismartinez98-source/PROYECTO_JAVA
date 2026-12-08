package com.questbook.studio;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultCellEditor;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableColumn;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Adventurer's Book Studio: a small Swing editor for the quest files that also
 * connects to the running game over a socket to show live progress.
 *
 * <p>Run it with {@code ./gradlew studio} while Minecraft is open.</p>
 */
public class StudioApp extends JFrame {

    private static final Path PROJECT = Paths.get("").toAbsolutePath();

    private final QuestStore store = new QuestStore(
            PROJECT.resolve("run/config/reglas")
    );

    private final DefaultListModel<QuestStore.Definition> listModel = new DefaultListModel<>();
    private final JList<QuestStore.Definition> questList = new JList<>(listModel);

    private final JTextField idField = new JTextField();
    private final JTextField titleField = new JTextField();
    private final JTextArea descriptionField = new JTextArea(3, 20);

    private final ObjectiveTableModel objectiveModel = new ObjectiveTableModel();
    private final JTable objectiveTable = new JTable(objectiveModel);

    private final JTextField rewardTitleField = new JTextField();
    private final JTextField rewardGroupField = new JTextField();
    private final JTextField rewardHealthField = new JTextField("0");
    private final JTextField rewardDamageField = new JTextField("0");
    private final JTextField rewardArrowField = new JTextField("0");
    private final JTextField rewardJumpField = new JTextField("0");
    private final JTextField rewardSpeedField = new JTextField("0");

    private final JTextField hostField = new JTextField("127.0.0.1", 10);
    private final JTextField portField = new JTextField("25566", 5);
    private final JTextArea logArea = new JTextArea(8, 30);

    private final JLabel statusLabel = new JLabel(" ");

    private QuestStore.Definition current;
    private PrintWriter socketWriter;
    private boolean awaitingReload;
    private javax.swing.Timer reloadTimer;

    public StudioApp() {
        super("Adventurer's Book Studio");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1440, 820);
        setLocationRelativeTo(null);

        try {
            store.ensureFolder(PROJECT.resolve("src/main/resources/reglas"));
        } catch (IOException exception) {
            showError(exception);
        }

        buildUi();
        reloadQuests();
        statusLabel.setText("Carpeta: " + store.getFolder());
    }

    // ------------------------------------------------------------------
    // UI
    // ------------------------------------------------------------------

    private void buildUi() {
        questList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        questList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                QuestStore.Definition selected = questList.getSelectedValue();

                if (selected != null) {
                    loadIntoForm(selected);
                }
            }
        });

        JPanel left = new JPanel(new BorderLayout(4, 4));
        left.setBorder(BorderFactory.createTitledBorder("Misiones"));
        left.add(new JScrollPane(questList), BorderLayout.CENTER);

        JPanel listButtons = new JPanel(new GridLayout(1, 2, 4, 4));
        JButton newButton = new JButton("Nueva");
        JButton deleteButton = new JButton("Eliminar");

        newButton.addActionListener(event -> newQuest());
        deleteButton.addActionListener(event -> deleteQuest());

        listButtons.add(newButton);
        listButtons.add(deleteButton);
        left.add(listButtons, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, buildEditor());
        split.setDividerLocation(250);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, split, buildSocketPanel());
        mainSplit.setDividerLocation(910);

        add(mainSplit, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }

    private JPanel buildEditor() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        panel.add(row("Id", idField));
        panel.add(row("Título", titleField));

        JPanel descriptionPanel = new JPanel(new BorderLayout(4, 4));
        descriptionPanel.add(new JLabel("Descripción"), BorderLayout.NORTH);
        descriptionField.setLineWrap(true);
        descriptionField.setWrapStyleWord(true);
        descriptionPanel.add(new JScrollPane(descriptionField), BorderLayout.CENTER);
        panel.add(descriptionPanel);

        panel.add(section("Objetivos"));

        JComboBox<String> typeEditor = new JComboBox<>(QuestStore.OBJECTIVE_TYPES);
        TableColumn typeColumn = objectiveTable.getColumnModel().getColumn(0);
        typeColumn.setCellEditor(new DefaultCellEditor(typeEditor));

        objectiveTable.setRowHeight(22);
        panel.add(new JScrollPane(objectiveTable));

        JPanel objectiveButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addObjective = new JButton("+ objetivo");
        JButton removeObjective = new JButton("- objetivo");

        addObjective.addActionListener(event -> objectiveModel.add());
        removeObjective.addActionListener(event -> objectiveModel.remove(objectiveTable.getSelectedRow()));

        objectiveButtons.add(addObjective);
        objectiveButtons.add(removeObjective);
        panel.add(objectiveButtons);

        panel.add(section("Recompensa / mejora"));

        JPanel rewardGrid = new JPanel(new GridLayout(3, 4, 6, 4));
        rewardGrid.add(new JLabel("Título"));
        rewardGrid.add(rewardTitleField);
        rewardGrid.add(new JLabel("Grupo"));
        rewardGrid.add(rewardGroupField);

        rewardGrid.add(new JLabel("Salud (corazones)"));
        rewardGrid.add(rewardHealthField);
        rewardGrid.add(new JLabel("Daño"));
        rewardGrid.add(rewardDamageField);

        rewardGrid.add(new JLabel("Daño flecha"));
        rewardGrid.add(rewardArrowField);
        rewardGrid.add(new JLabel("Salto (x)"));
        rewardGrid.add(rewardJumpField);

        panel.add(rewardGrid);

        JPanel speedPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        speedPanel.add(new JLabel("Velocidad (0.2 = +20%):"));
        rewardSpeedField.setPreferredSize(new Dimension(80, 24));
        speedPanel.add(rewardSpeedField);
        panel.add(speedPanel);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveButton = new JButton("Guardar");
        JButton reloadButton = new JButton("Recargar");

        saveButton.addActionListener(event -> saveQuest());
        reloadButton.addActionListener(event -> reloadQuests());

        buttons.add(reloadButton);
        buttons.add(saveButton);
        panel.add(Box.createVerticalGlue());
        panel.add(buttons);

        return panel;
    }

    private JPanel buildSocketPanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Juego en vivo (LAN)"));

        JPanel controls = new JPanel(new BorderLayout(0, 6));
        controls.setBorder(BorderFactory.createEmptyBorder(2, 2, 4, 2));

        JPanel serverRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        serverRow.add(new JLabel("Host"));
        hostField.setPreferredSize(new Dimension(110, 26));
        serverRow.add(hostField);
        serverRow.add(new JLabel("Puerto"));
        portField.setPreferredSize(new Dimension(70, 26));
        serverRow.add(portField);

        // GridLayout keeps the three buttons side by side even when the panel is
        // narrow, so they never wrap and get clipped.
        JPanel buttonsRow = new JPanel(new GridLayout(1, 3, 8, 0));

        JButton connect = new JButton("Conectar");
        JButton refresh = new JButton("Actualizar");
        JButton apply = new JButton("Recargar en el juego");

        for (JButton button : new JButton[]{connect, refresh, apply}) {
            button.setMargin(new java.awt.Insets(6, 8, 6, 8));
        }

        connect.addActionListener(event -> connectSocket());
        refresh.addActionListener(event -> requestList());
        apply.addActionListener(event -> reloadInGame());

        buttonsRow.add(connect);
        buttonsRow.add(refresh);
        buttonsRow.add(apply);

        controls.add(serverRow, BorderLayout.NORTH);
        controls.add(buttonsRow, BorderLayout.CENTER);
        controls.setPreferredSize(new Dimension(0, 92));
        controls.setMinimumSize(new Dimension(0, 92));

        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        panel.add(controls, BorderLayout.NORTH);
        panel.add(new JScrollPane(logArea), BorderLayout.CENTER);

        return panel;
    }

    private JPanel row(String label, JTextField field) {
        JPanel panel = new JPanel(new BorderLayout(6, 2));
        panel.add(new JLabel(label), BorderLayout.WEST);
        panel.add(field, BorderLayout.CENTER);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        return panel;
    }

    private JLabel section(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 14f));
        label.setBorder(BorderFactory.createEmptyBorder(10, 0, 4, 0));
        return label;
    }

    // ------------------------------------------------------------------
    // Actions
    // ------------------------------------------------------------------

    private void reloadQuests() {
        try {
            listModel.clear();

            for (QuestStore.Definition definition : store.loadAll()) {
                listModel.addElement(definition);
            }

            if (!listModel.isEmpty()) {
                questList.setSelectedIndex(0);
            }

            statusLabel.setText("Carpeta: " + store.getFolder()
                    + "   (" + listModel.size() + " misiones)");
        } catch (IOException exception) {
            showError(exception);
        }
    }

    private void loadIntoForm(QuestStore.Definition definition) {
        current = definition;
        idField.setText(definition.id);
        titleField.setText(definition.title);
        descriptionField.setText(definition.description);

        objectiveModel.setObjectives(definition.objectives);

        rewardTitleField.setText(definition.rewardTitle);
        rewardGroupField.setText(definition.rewardGroup);
        rewardHealthField.setText(String.valueOf(definition.rewardHealth));
        rewardDamageField.setText(String.valueOf(definition.rewardDamage));
        rewardArrowField.setText(String.valueOf(definition.rewardArrowDamage));
        rewardJumpField.setText(String.valueOf(definition.rewardJump));
        rewardSpeedField.setText(String.valueOf(definition.rewardSpeed));
    }

    private void newQuest() {
        current = new QuestStore.Definition();
        current.id = "nueva_mision";
        current.title = "Nueva misión";
        current.description = "Descripción de la misión.";
        current.objectives.add(new QuestStore.Objective());

        listModel.addElement(current);
        questList.setSelectedValue(current, true);
        loadIntoForm(current);
        idField.requestFocus();
    }

    private void saveQuest() {
        if (current == null) {
            JOptionPane.showMessageDialog(this, "Selecciona o crea una misión primero.");
            return;
        }

        try {
            current.id = QuestStore.sanitize(idField.getText());
            current.title = titleField.getText().trim();
            current.description = descriptionField.getText().trim();
            current.objectives = objectiveModel.getObjectives();

            current.rewardTitle = rewardTitleField.getText().trim();
            current.rewardGroup = rewardGroupField.getText().trim();
            current.rewardHealth = number(rewardHealthField);
            current.rewardDamage = number(rewardDamageField);
            current.rewardArrowDamage = number(rewardArrowField);
            current.rewardJump = number(rewardJumpField);
            current.rewardSpeed = number(rewardSpeedField);

            if (current.id.isEmpty() || current.title.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Id y título son obligatorios.");
                return;
            }

            store.save(current);
            reloadQuests();
            questList.setSelectedValue(current, true);
            statusLabel.setText("Guardado: " + store.getFolder().resolve(current.fileName));

            if (socketWriter != null) {
                reloadInGame();
            }
        } catch (IOException exception) {
            showError(exception);
        }
    }

    private void deleteQuest() {
        if (current == null) {
            return;
        }

        int option = JOptionPane.showConfirmDialog(
                this,
                "¿Eliminar la misión " + current.title + "?",
                "Eliminar",
                JOptionPane.YES_NO_OPTION
        );

        if (option != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            store.delete(current);
            current = null;
            reloadQuests();
        } catch (IOException exception) {
            showError(exception);
        }
    }

    private double number(JTextField field) {
        try {
            return Double.parseDouble(field.getText().trim());
        } catch (Exception exception) {
            return 0;
        }
    }

    // ------------------------------------------------------------------
    // Socket client
    // ------------------------------------------------------------------

    private void connectSocket() {
        try {
            String host = hostField.getText().trim();
            int port = Integer.parseInt(portField.getText().trim());

            Socket socket = new Socket(host, port);
            socketWriter = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            socketWriter.println("SUBSCRIBE");

            log("Conectado a " + host + ":" + port);

            Thread reader = new Thread(() -> {
                try (BufferedReader input = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

                    String line;

                    while ((line = input.readLine()) != null) {
                        String text = line;

                        SwingUtilities.invokeLater(() -> handleSocketLine(text));
                    }
                } catch (IOException exception) {
                    log("Desconectado: " + exception.getMessage());
                }
            }, "Studio-Socket");

            reader.setDaemon(true);
            reader.start();

            requestList();
        } catch (Exception exception) {
            log("No se pudo conectar: " + exception.getMessage());
        }
    }

    private void requestList() {
        if (socketWriter == null) {
            log("Conéctate primero al juego (Conectar).");
            return;
        }

        socketWriter.println("LIST");
    }

    /**
     * Tells the game to re-read the quest files so the book (K) shows them.
     */
    private void reloadInGame() {
        if (socketWriter == null) {
            log("Conéctate primero al juego (Conectar).");
            return;
        }

        socketWriter.println("RELOAD");
        socketWriter.println("LIST");
        log("Pidiendo al juego que recargue las misiones...");

        awaitingReload = true;

        if (reloadTimer != null) {
            reloadTimer.stop();
        }

        reloadTimer = new javax.swing.Timer(4000, event -> {
            if (awaitingReload) {
                awaitingReload = false;
                log("Sin respuesta del juego. Revisa que estes DENTRO de un mundo.");
            }
        });
        reloadTimer.setRepeats(false);
        reloadTimer.start();
    }

    private void handleSocketLine(String line) {
        if (line.startsWith("QUEST|")) {
            String[] parts = line.split("\\|", -1);
            logRaw(String.format("%-22s %-32s %s", parts[1], parts[2], parts[5]));
        } else if (line.equals("END")) {
            logRaw("-------------------");
        } else if (line.startsWith("ACHIEVEMENT|")) {
            String[] parts = line.split("\\|", -1);
            log("*** LOGRO: " + parts[1] + (parts.length > 2 && !parts[2].isBlank()
                    ? "  ->  " + parts[2] : ""));
        } else if (line.startsWith("UPGRADE|")) {
            String[] parts = line.split("\\|", -1);
            log("Mejora: " + parts[2] + " (" + parts[3] + ")");
        } else if (line.startsWith("OK|reloaded")) {
            String[] parts = line.split("\\|", -1);
            awaitingReload = false;
            log("Juego recargado: " + (parts.length > 2 ? parts[2] : "?") + " misiones");
        } else if (!line.isBlank()) {
            log(line);
        }
    }

    /**
     * Prints a message followed by a separator line.
     */
    private void log(String message) {
        logRaw(message);
        logRaw("-------------------");
    }

    private void logRaw(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    private void showError(Exception exception) {
        JOptionPane.showMessageDialog(this, exception.toString(), "Error", JOptionPane.ERROR_MESSAGE);
    }

    // ------------------------------------------------------------------
    // Objective table
    // ------------------------------------------------------------------

    private static class ObjectiveTableModel extends AbstractTableModel {

        private final String[] columns = {"Tipo", "Target", "Descripción", "Cantidad"};
        private List<QuestStore.Objective> objectives = new ArrayList<>();

        public void setObjectives(List<QuestStore.Objective> source) {
            objectives = new ArrayList<>();

            for (QuestStore.Objective objective : source) {
                objectives.add(objective.copy());
            }

            fireTableDataChanged();
        }

        public List<QuestStore.Objective> getObjectives() {
            return objectives;
        }

        public void add() {
            objectives.add(new QuestStore.Objective());
            fireTableRowsInserted(objectives.size() - 1, objectives.size() - 1);
        }

        public void remove(int row) {
            if (row >= 0 && row < objectives.size()) {
                objectives.remove(row);
                fireTableRowsDeleted(row, row);
            }
        }

        @Override
        public int getRowCount() {
            return objectives.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return true;
        }

        @Override
        public Object getValueAt(int row, int column) {
            QuestStore.Objective objective = objectives.get(row);

            return switch (column) {
                case 0 -> objective.type;
                case 1 -> objective.target;
                case 2 -> objective.description;
                default -> objective.amount;
            };
        }

        @Override
        public void setValueAt(Object value, int row, int column) {
            QuestStore.Objective objective = objectives.get(row);

            switch (column) {
                case 0 -> objective.type = String.valueOf(value);
                case 1 -> objective.target = String.valueOf(value);
                case 2 -> objective.description = String.valueOf(value);
                case 3 -> {
                    try {
                        objective.amount = Integer.parseInt(String.valueOf(value).trim());
                    } catch (NumberFormatException ignored) {
                        objective.amount = 1;
                    }
                }
                default -> {
                }
            }

            fireTableCellUpdated(row, column);
        }
    }

    // ------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StudioApp().setVisible(true));
    }
}
