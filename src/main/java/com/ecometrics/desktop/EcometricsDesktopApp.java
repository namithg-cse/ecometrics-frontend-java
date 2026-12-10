package com.ecometrics.desktop;

import com.fasterxml.jackson.databind.JsonNode;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Desktop application for the Ecometrics AAT, implemented with Java Swing. */
public final class EcometricsDesktopApp extends JFrame {
    private static final Color GREEN = new Color(18, 125, 83);
    private final ApiClient api = new ApiClient(
            System.getenv().getOrDefault("ECOMETRICS_API_URL", "http://localhost:4000"),
            System.getenv().getOrDefault("ECOMETRICS_AUTH_URL", "http://localhost:3000/api/auth"));

    private final JSpinner electricity = numberInput(100000);
    private final JSpinner car = numberInput(100000);
    private final JSpinner bike = numberInput(100000);
    private final JSpinner bus = numberInput(100000);
    private final JSpinner rail = numberInput(100000);
    private final JSpinner flight = numberInput(50000);
    private final JSpinner lpg = numberInput(1000);
    private final JSpinner waste = numberInput(5000);
    private final JComboBox<String> diet = new JComboBox<>(new String[]{
            "mixed", "vegan", "vegetarian", "pescatarian", "meat_heavy"});
    private final JTextField month = new JTextField(YearMonth.now().toString(), 10);
    private final JTextArea result = outputArea();
    private final JTextArea benchmarkOutput = outputArea();
    private final DefaultTableModel historyModel = new DefaultTableModel(
            new Object[]{"Month", "Total (kg CO₂e)", "Record ID"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable historyTable = new JTable(historyModel);
    private final JLabel accountLabel = new JLabel("Not signed in");
    private final JLabel statusLabel = new JLabel("Ready");
    private Map<String, Object> lastInputs;
    private boolean signedIn;

    private EcometricsDesktopApp() {
        super("Ecometrics — Carbon Footprint Calculator");
        historyTable.removeColumn(historyTable.getColumnModel().getColumn(2));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(880, 650));
        setSize(1000, 760);
        setLocationRelativeTo(null);

        JPanel header = new JPanel(new BorderLayout(12, 8));
        header.setBorder(BorderFactory.createEmptyBorder(18, 22, 16, 22));
        JLabel title = new JLabel("🌱  Ecometrics");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        JLabel subtitle = new JLabel("Understand your monthly carbon footprint");
        subtitle.setForeground(new Color(90, 105, 96));
        JPanel heading = new JPanel(new GridLayout(2, 1, 0, 4));
        heading.add(title);
        heading.add(subtitle);
        JPanel account = new JPanel();
        JButton signIn = new JButton("Sign in / Create account");
        JButton signOut = new JButton("Sign out");
        signIn.addActionListener(event -> showAuthenticationDialog());
        signOut.addActionListener(event -> {
            api.signOut();
            signedIn = false;
            accountLabel.setText("Not signed in");
            historyModel.setRowCount(0);
        });
        account.add(accountLabel);
        account.add(signIn);
        account.add(signOut);
        header.add(heading, BorderLayout.WEST);
        header.add(account, BorderLayout.EAST);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Calculator", calculatorPanel());
        tabs.addTab("Benchmarks", benchmarkPanel());
        tabs.addTab("Saved history", historyPanel());
        tabs.addChangeListener(event -> {
            if (tabs.getSelectedIndex() == 1) loadBenchmarks();
            if (tabs.getSelectedIndex() == 2) loadHistory();
        });

        add(header, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        footer.add(new JLabel("Estimates are for awareness, not formal carbon accounting.", SwingConstants.LEFT), BorderLayout.WEST);
        footer.add(statusLabel, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
        getContentPane().setBackground(Color.WHITE);
    }

    private JPanel calculatorPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Monthly activities"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        addInput(form, c, 0, 0, "Electricity (kWh/month)", electricity);
        addInput(form, c, 1, 0, "Diet pattern", diet);
        addInput(form, c, 0, 1, "Car travel (km/month)", car);
        addInput(form, c, 1, 1, "Motorbike (km/month)", bike);
        addInput(form, c, 0, 2, "Bus travel (km/month)", bus);
        addInput(form, c, 1, 2, "Train travel (km/month)", rail);
        addInput(form, c, 0, 3, "Flights (km/month)", flight);
        addInput(form, c, 1, 3, "LPG (kg/month)", lpg);
        addInput(form, c, 0, 4, "Household waste (kg/month)", waste);
        addInput(form, c, 1, 4, "Assessment month (YYYY-MM)", month);

        JPanel actions = new JPanel();
        JButton calculateButton = new JButton("Calculate footprint");
        JButton saveButton = new JButton("Save this month");
        calculateButton.setBackground(GREEN);
        calculateButton.setForeground(Color.WHITE);
        calculateButton.addActionListener(event -> calculate());
        saveButton.addActionListener(event -> saveAssessment());
        actions.add(calculateButton);
        actions.add(saveButton);

        panel.add(form, BorderLayout.NORTH);
        panel.add(actions, BorderLayout.CENTER);
        panel.add(new JScrollPane(result), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel benchmarkPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        JButton refresh = new JButton("Load benchmarks");
        refresh.addActionListener(event -> loadBenchmarks());
        panel.add(new JLabel("These fossil CO₂ benchmarks are indicative context, not directly equivalent to a lifestyle CO₂e estimate."), BorderLayout.NORTH);
        panel.add(new JScrollPane(benchmarkOutput), BorderLayout.CENTER);
        panel.add(refresh, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel historyPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        JPanel actions = new JPanel();
        JButton refresh = new JButton("Refresh history");
        JButton delete = new JButton("Delete selected");
        JButton export = new JButton("Export CSV");
        refresh.addActionListener(event -> loadHistory());
        delete.addActionListener(event -> deleteSelected());
        export.addActionListener(event -> exportHistory());
        actions.add(refresh);
        actions.add(delete);
        actions.add(export);
        panel.add(new JLabel("Sign in to view and manage your saved monthly assessments."), BorderLayout.NORTH);
        panel.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private void calculate() {
        try {
            lastInputs = buildInputs();
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }
        runRequest("Calculating…", () -> api.calculate(lastInputs), data -> {
            StringBuilder text = new StringBuilder();
            text.append(String.format("Estimated monthly footprint: %.1f kg CO₂e%n%n",
                    data.path("totalKgCO2e").asDouble()));
            text.append("Category breakdown\n");
            data.path("breakdown").fields().forEachRemaining(entry ->
                    text.append("• ").append(title(entry.getKey())).append(": ")
                            .append(entry.getValue().asDouble()).append(" kg CO₂e\n"));
            text.append("\nSuggested reduction actions\n");
            data.path("recommendations").forEach(rec -> text.append("• ")
                    .append(rec.path("action").asText()).append(" — up to ")
                    .append(rec.path("savingKgPerMonth").asDouble()).append(" kg CO₂e/month\n"));
            result.setText(text.toString());
        });
    }

    private void saveAssessment() {
        if (lastInputs == null) {
            showError("Calculate your footprint before saving it.");
            return;
        }
        if (!isSignedIn()) {
            showError("Sign in first using the button at the top of the app.");
            return;
        }
        String selectedMonth = month.getText().trim();
        if (!selectedMonth.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            showError("Enter the month as YYYY-MM, for example 2026-12.");
            return;
        }
        Map<String, Object> body = new LinkedHashMap<>(lastInputs);
        body.put("month", selectedMonth);
        runRequest("Saving assessment…", () -> api.saveFootprint(body),
                ignored -> { showMessage("Assessment saved."); loadHistory(); });
    }

    private void loadBenchmarks() {
        runRequest("Loading benchmarks…", api::benchmarks, data -> {
            StringBuilder text = new StringBuilder("Per-capita benchmark estimates\n\n");
            data.path("perCapita").forEach(item -> text.append(item.path("region").asText())
                    .append(": ").append(item.path("monthlyKgCO2").asText())
                    .append(" kg CO₂/month · ").append(item.path("year").asText())
                    .append(" · ").append(item.path("source").asText()).append('\n'));
            text.append("\n").append(data.path("note").asText());
            benchmarkOutput.setText(text.toString());
        });
    }

    private void loadHistory() {
        if (!isSignedIn()) {
            historyModel.setRowCount(0);
            return;
        }
        runRequest("Loading saved assessments…", api::footprints, rows -> {
            historyModel.setRowCount(0);
            rows.forEach(row -> historyModel.addRow(new Object[]{
                    row.path("month").asText(),
                    row.path("result").path("totalKgCO2e").asDouble(),
                    row.path("_id").asText()}));
        });
    }

    private void deleteSelected() {
        int selected = historyTable.getSelectedRow();
        if (selected < 0) {
            showError("Select a saved month first.");
            return;
        }
        String id = String.valueOf(historyModel.getValueAt(selected, 2));
        runRequest("Deleting assessment…", () -> { api.deleteFootprint(id); return null; },
                ignored -> loadHistory());
    }

    private void exportHistory() {
        if (historyModel.getRowCount() == 0) {
            showError("There are no loaded history records to export.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(Path.of("ecometrics-history.csv").toFile());
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (BufferedWriter writer = Files.newBufferedWriter(chooser.getSelectedFile().toPath(), StandardCharsets.UTF_8)) {
            writer.write("month,totalKgCO2e\n");
            for (int i = 0; i < historyModel.getRowCount(); i++) {
                writer.write(historyModel.getValueAt(i, 0) + "," + historyModel.getValueAt(i, 1) + "\n");
            }
            showMessage("CSV exported.");
        } catch (IOException ex) {
            showError("Could not write the CSV: " + ex.getMessage());
        }
    }

    private void showAuthenticationDialog() {
        JComboBox<String> mode = new JComboBox<>(new String[]{"Sign in", "Create account"});
        JTextField name = new JTextField(20);
        JTextField email = new JTextField(20);
        JPasswordField password = new JPasswordField(20);
        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.add(new JLabel("Choose an action")); form.add(mode);
        form.add(new JLabel("Name (for new accounts)")); form.add(name);
        form.add(new JLabel("Email")); form.add(email);
        form.add(new JLabel("Password")); form.add(password);
        int choice = JOptionPane.showConfirmDialog(this, form, "Ecometrics account",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) return;
        String emailValue = email.getText().trim();
        String passwordValue = new String(password.getPassword());
        boolean create = mode.getSelectedIndex() == 1;
        if (emailValue.isBlank() || passwordValue.isBlank() || (create && name.getText().isBlank())) {
            showError("Fill in the required account fields.");
            return;
        }
        new SwingWorker<JsonNode, Void>() {
            @Override protected JsonNode doInBackground() throws Exception {
                if (create) return api.signUp(name.getText().trim(), emailValue, passwordValue);
                return api.signIn(emailValue, passwordValue);
            }
            @Override protected void done() {
                try {
                    get();
                    JsonNode current = api.session();
                    signedIn = current.path("user").isObject();
                    accountLabel.setText("Signed in as " + current.path("user").path("name").asText(emailValue));
                    statusLabel.setText("Ready");
                    loadHistory();
                    showMessage(create ? "Account created and signed in." : "Signed in.");
                } catch (Exception ex) {
                    showError("Sign-in failed: " + rootMessage(ex));
                }
            }
        }.execute();
    }

    private boolean isSignedIn() {
        return signedIn;
    }

    private Map<String, Object> buildInputs() {
        Map<String, Object> distances = new LinkedHashMap<>();
        distances.put("car", numberValue(car));
        distances.put("bike", numberValue(bike));
        distances.put("bus", numberValue(bus));
        distances.put("rail", numberValue(rail));
        distances.put("flight", numberValue(flight));
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("kwh", numberValue(electricity));
        input.put("diet", diet.getSelectedItem());
        input.put("km", distances);
        input.put("lpgKg", numberValue(lpg));
        input.put("wasteKg", numberValue(waste));
        return input;
    }

    private void runRequest(String busy, ApiCall call, Consumer<JsonNode> onSuccess) {
        statusLabel.setText(busy);
        new SwingWorker<JsonNode, Void>() {
            @Override protected JsonNode doInBackground() throws Exception {
                return call.invoke();
            }
            @Override protected void done() {
                try { onSuccess.accept(get()); statusLabel.setText("Ready"); }
                catch (Exception ex) { statusLabel.setText("Request failed"); showError(rootMessage(ex)); }
            }
        }.execute();
    }

    private static void addInput(JPanel panel, GridBagConstraints c, int column, int row, String label, java.awt.Component input) {
        c.gridx = column * 2; c.gridy = row; c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = column * 2 + 1; c.weightx = 1;
        panel.add(input, c);
    }

    private static JSpinner numberInput(double maximum) {
        return new JSpinner(new SpinnerNumberModel(0.0, 0.0, maximum, 1.0));
    }

    private static double numberValue(JSpinner spinner) {
        return ((Number) spinner.getValue()).doubleValue();
    }

    private static JTextArea outputArea() {
        JTextArea area = new JTextArea(12, 60);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        return area;
    }

    private static String title(String value) {
        return value.substring(0, 1).toUpperCase() + value.substring(1);
    }

    private static String rootMessage(Exception ex) {
        Throwable cause = ex;
        while (cause.getCause() != null) cause = cause.getCause();
        String message = cause.getMessage();
        return message == null ? cause.getClass().getSimpleName() : message;
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Ecometrics", JOptionPane.ERROR_MESSAGE);
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Ecometrics", JOptionPane.INFORMATION_MESSAGE);
    }

    @FunctionalInterface
    private interface ApiCall { JsonNode invoke() throws Exception; }

    public static void main(String[] args) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            try { javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) { }
            new EcometricsDesktopApp().setVisible(true);
        });
    }
}
