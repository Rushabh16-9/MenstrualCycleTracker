package cycletracker;

import cycletracker.CycleCalculator.HealthAssessment;
import java.awt.*;
import java.io.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class CycleTrackerApp extends JFrame {

    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private static final String[] REGULAR_SYMPTOMS = {
        "None / Normal",
        "Mild Cramps",
        "Fatigue / Low Energy",
        "Mood Swings / Bloating",
        "Severe Cramps / Pain",
        "Heavy Bleeding"
    };

    private static final String[] PREGNANCY_SYMPTOMS = {
        "None / Feeling Well",
        "Morning Sickness / Nausea",
        "Fatigue / Low Energy",
        "Backache / Mild Discomfort",
        "Severe Cramps / Pain",
        "Heavy Bleeding"
    };

    private final User currentUser;

    // Tab 1: Cycle & Pregnancy Tracker
    private JCheckBox chkPregnancyMode;
    private JLabel lblStartDatePrompt;
    private JTextField txtStartDate;
    private JTextField txtCycleLength;
    private JTextField txtPeriodDuration;
    private JPanel symptomsPanel;
    private final List<JCheckBox> symptomBoxes = new ArrayList<>();

    private JLabel lblCurrentStatus;
    private JLabel lblNextPeriod;
    private JLabel lblOvulation;
    private JLabel lblFertileWindow;

    private JLabel lblHealthTitle;
    private JTextArea txtHealthDetails;

    private DefaultTableModel tableModel;
    private final List<CycleRecord> records = new ArrayList<>();

    // Tab 2: Pregnancy Care & Checkups
    private JProgressBar pregnancyProgressBar;
    private JLabel lblPregnancySummary;
    private JTextArea txtWeeklyTip;
    private JTextField txtCheckupDate;
    private JTextField txtCheckupWeight;
    private JTextField txtCheckupNotes;
    private DefaultTableModel checkupTableModel;

    // Tab 3 & 4: Diet Guide & Essentials Shop
    private JTabbedPane tabbedPane;
    private JLabel lblDietHeading;
    private JTextArea txtDietDetails;
    private JLabel lblCartSummary;
    private final List<String> cartItems = new ArrayList<>();
    private int cartTotal = 0;

    public CycleTrackerApp(User currentUser) {
        this.currentUser = currentUser;
        setTitle("Menstrual Cycle & Pregnancy Tracker - " + currentUser.getFullName());
        setSize(880, 740);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        BackgroundPanel mainPanel = new BackgroundPanel("/cycletracker/bg.jpg");
        mainPanel.setLayout(new BorderLayout(8, 8));
        mainPanel.setBorder(new EmptyBorder(10, 14, 12, 14));
        setContentPane(mainPanel);

        initComponents();
        loadUserDataFromDatabase();
    }

    private void initComponents() {
        // Top Header Bar with User Info + Logout
        JPanel headerBar = new JPanel(new BorderLayout(10, 0));
        headerBar.setOpaque(false);
        headerBar.setBorder(new EmptyBorder(0, 2, 4, 2));

        JLabel lblWelcome = new JLabel("User: " + currentUser.getFullName() + " (@" + currentUser.getUsername() + ")");
        lblWelcome.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblWelcome.setForeground(new Color(65, 40, 50));

        JLabel titleLabel = new JLabel("Menstrual Cycle & Pregnancy Tracker", SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        titleLabel.setForeground(new Color(75, 40, 55));

        JButton btnLogout = new JButton("Logout");
        btnLogout.addActionListener(e -> logout());

        headerBar.add(lblWelcome, BorderLayout.WEST);
        headerBar.add(titleLabel, BorderLayout.CENTER);
        headerBar.add(btnLogout, BorderLayout.EAST);
        add(headerBar, BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        tabbedPane.setOpaque(false);
        tabbedPane.addTab("Cycle & Pregnancy Tracker", buildTrackerTab());
        tabbedPane.addTab("Pregnancy Care & Checkups", buildPregnancyCareTab());
        tabbedPane.addTab("Diet & Food Guide", buildDietGuideTab());
        tabbedPane.addTab("Essentials Shop", buildShopTab());

        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel buildTrackerTab() {
        JPanel tabPanel = new JPanel(new BorderLayout(10, 10));
        tabPanel.setOpaque(false);
        tabPanel.setBorder(new EmptyBorder(6, 2, 2, 2));

        JPanel centerWrapper = new JPanel(new BorderLayout(10, 10));
        centerWrapper.setOpaque(false);

        JPanel topPanel = new JPanel(new GridLayout(1, 2, 12, 0));
        topPanel.setOpaque(false);

        // 1. Input Panel
        JPanel inputPanel = createSectionPanel("Enter Cycle Details");
        inputPanel.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        chkPregnancyMode = new JCheckBox("Pregnancy Mode (Pause Cycle Predictions)");
        chkPregnancyMode.setOpaque(false);
        chkPregnancyMode.addActionListener(e -> togglePregnancyMode());
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        inputPanel.add(chkPregnancyMode, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1;
        lblStartDatePrompt = new JLabel("Last Period Start (YYYY-MM-DD):");
        inputPanel.add(lblStartDatePrompt, gbc);
        txtStartDate = new JTextField(LocalDate.now().toString());
        gbc.gridx = 1;
        inputPanel.add(txtStartDate, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        inputPanel.add(new JLabel("Cycle Length (days):"), gbc);
        txtCycleLength = new JTextField("28");
        gbc.gridx = 1;
        inputPanel.add(txtCycleLength, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        inputPanel.add(new JLabel("Period Duration (days):"), gbc);
        txtPeriodDuration = new JTextField("5");
        gbc.gridx = 1;
        inputPanel.add(txtPeriodDuration, gbc);

        gbc.gridx = 0; gbc.gridy = 4;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        inputPanel.add(new JLabel("Symptoms / Flow:"), gbc);
        symptomsPanel = new JPanel(new GridLayout(3, 2, 4, 2));
        symptomsPanel.setOpaque(false);
        rebuildSymptomCheckboxes(REGULAR_SYMPTOMS);
        gbc.gridx = 1;
        inputPanel.add(symptomsPanel, gbc);
        gbc.anchor = GridBagConstraints.CENTER;

        JButton btnCalculate = new JButton("Calculate & Save");
        btnCalculate.addActionListener(e -> processAndSaveEntry());
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2;
        gbc.insets = new Insets(8, 6, 4, 6);
        inputPanel.add(btnCalculate, gbc);

        // 2. Prediction Panel
        JPanel resultPanel = createSectionPanel("Cycle & Pregnancy Predictions");
        resultPanel.setLayout(new GridLayout(4, 1, 6, 8));

        lblCurrentStatus = new JLabel("Current Status: --");
        lblNextPeriod = new JLabel("Next Expected Period: --");
        lblOvulation = new JLabel("Estimated Ovulation: --");
        lblFertileWindow = new JLabel("Fertile Window: --");

        Font infoFont = new Font("SansSerif", Font.PLAIN, 13);
        lblCurrentStatus.setFont(infoFont);
        lblNextPeriod.setFont(infoFont);
        lblOvulation.setFont(infoFont);
        lblFertileWindow.setFont(infoFont);

        resultPanel.add(lblCurrentStatus);
        resultPanel.add(lblNextPeriod);
        resultPanel.add(lblOvulation);
        resultPanel.add(lblFertileWindow);

        topPanel.add(inputPanel);
        topPanel.add(resultPanel);
        centerWrapper.add(topPanel, BorderLayout.NORTH);

        // 3. Health Check Panel
        JPanel healthPanel = createSectionPanel("Cycle Health & Care Check");
        healthPanel.setLayout(new BorderLayout(6, 6));

        lblHealthTitle = new JLabel("Status: Enter cycle details above and click Calculate & Save.");
        lblHealthTitle.setFont(new Font("SansSerif", Font.BOLD, 13));

        txtHealthDetails = new JTextArea(3, 50);
        txtHealthDetails.setText("Your cycle regularity or pregnancy summary will appear here.");
        txtHealthDetails.setFont(new Font("SansSerif", Font.PLAIN, 12));
        txtHealthDetails.setEditable(false);
        txtHealthDetails.setLineWrap(true);
        txtHealthDetails.setWrapStyleWord(true);
        txtHealthDetails.setOpaque(false);
        txtHealthDetails.setBorder(new EmptyBorder(4, 2, 2, 2));

        JPanel healthActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        healthActions.setOpaque(false);
        JButton btnViewDiet = new JButton("View Diet Plan");
        btnViewDiet.addActionListener(e -> tabbedPane.setSelectedIndex(2));
        JButton btnBuyEssentials = new JButton("Buy Essentials");
        btnBuyEssentials.addActionListener(e -> tabbedPane.setSelectedIndex(3));
        healthActions.add(btnViewDiet);
        healthActions.add(btnBuyEssentials);

        JScrollPane healthScroll = new JScrollPane(txtHealthDetails);
        healthScroll.setBorder(null);
        healthScroll.setOpaque(false);
        healthScroll.getViewport().setOpaque(false);
        healthScroll.setPreferredSize(new Dimension(760, 58));

        healthPanel.add(lblHealthTitle, BorderLayout.NORTH);
        healthPanel.add(healthScroll, BorderLayout.CENTER);
        healthPanel.add(healthActions, BorderLayout.SOUTH);
        centerWrapper.add(healthPanel, BorderLayout.CENTER);

        tabPanel.add(centerWrapper, BorderLayout.CENTER);

        // 4. History Table Panel
        JPanel historyPanel = createSectionPanel("Saved History (" + currentUser.getUsername() + ")");
        historyPanel.setLayout(new BorderLayout(6, 6));

        String[] columns = {"Start / LMP", "Cycle Length", "Period Days", "Next Period / Due", "Status", "Symptoms"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable historyTable = new JTable(tableModel);
        historyTable.setRowHeight(22);
        JScrollPane tableScroll = new JScrollPane(historyTable);
        tableScroll.setPreferredSize(new Dimension(780, 130));

        JButton btnClear = new JButton("Clear History");
        btnClear.addActionListener(e -> clearHistory());

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 2));
        btnPanel.setOpaque(false);
        btnPanel.add(btnClear);

        historyPanel.add(tableScroll, BorderLayout.CENTER);
        historyPanel.add(btnPanel, BorderLayout.SOUTH);
        tabPanel.add(historyPanel, BorderLayout.SOUTH);

        return tabPanel;
    }

    private JPanel buildPregnancyCareTab() {
        JPanel tabPanel = new JPanel(new BorderLayout(10, 10));
        tabPanel.setOpaque(false);
        tabPanel.setBorder(new EmptyBorder(6, 2, 2, 2));

        // Top: Pregnancy Progress & Weekly Tip
        JPanel progressPanel = createSectionPanel("Pregnancy Progress & Weekly Guide");
        progressPanel.setLayout(new BorderLayout(8, 8));

        lblPregnancySummary = new JLabel("No active pregnancy entry. Enable Pregnancy Mode on the first tab to track progress.");
        lblPregnancySummary.setFont(new Font("SansSerif", Font.BOLD, 13));

        pregnancyProgressBar = new JProgressBar(0, 40);
        pregnancyProgressBar.setValue(0);
        pregnancyProgressBar.setStringPainted(true);
        pregnancyProgressBar.setString("0 / 40 weeks");
        pregnancyProgressBar.setPreferredSize(new Dimension(700, 24));

        txtWeeklyTip = new JTextArea(3, 50);
        txtWeeklyTip.setText("Weekly pregnancy guidance will appear here once Pregnancy Mode is active.");
        txtWeeklyTip.setFont(new Font("SansSerif", Font.PLAIN, 12));
        txtWeeklyTip.setEditable(false);
        txtWeeklyTip.setLineWrap(true);
        txtWeeklyTip.setWrapStyleWord(true);
        txtWeeklyTip.setOpaque(false);

        progressPanel.add(lblPregnancySummary, BorderLayout.NORTH);
        progressPanel.add(pregnancyProgressBar, BorderLayout.CENTER);
        progressPanel.add(txtWeeklyTip, BorderLayout.SOUTH);
        tabPanel.add(progressPanel, BorderLayout.NORTH);

        // Center: Prenatal Checkup Form + Table
        JPanel checkupPanel = createSectionPanel("Prenatal Checkup & Weight Log");
        checkupPanel.setLayout(new BorderLayout(8, 8));

        JPanel formRow = new JPanel(new GridBagLayout());
        formRow.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 5, 4, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        formRow.add(new JLabel("Checkup Date (YYYY-MM-DD):"), gbc);
        txtCheckupDate = new JTextField(LocalDate.now().toString(), 10);
        gbc.gridx = 1;
        formRow.add(txtCheckupDate, gbc);

        gbc.gridx = 2;
        formRow.add(new JLabel("Weight (kg):"), gbc);
        txtCheckupWeight = new JTextField(6);
        gbc.gridx = 3;
        formRow.add(txtCheckupWeight, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        formRow.add(new JLabel("Doctor / Checkup Notes:"), gbc);
        txtCheckupNotes = new JTextField(24);
        gbc.gridx = 1; gbc.gridwidth = 2;
        formRow.add(txtCheckupNotes, gbc);

        JButton btnAddCheckup = new JButton("Add Checkup");
        btnAddCheckup.addActionListener(e -> addPrenatalCheckup());
        gbc.gridx = 3; gbc.gridwidth = 1;
        formRow.add(btnAddCheckup, gbc);

        String[] checkupCols = {"Date", "Pregnancy Week", "Weight (kg)", "Notes"};
        checkupTableModel = new DefaultTableModel(checkupCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable checkupTable = new JTable(checkupTableModel);
        checkupTable.setRowHeight(22);
        JScrollPane checkupScroll = new JScrollPane(checkupTable);

        JButton btnClearCheckups = new JButton("Clear Checkups");
        btnClearCheckups.addActionListener(e -> clearPrenatalCheckups());
        JPanel bottomBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 2));
        bottomBtns.setOpaque(false);
        bottomBtns.add(btnClearCheckups);

        checkupPanel.add(formRow, BorderLayout.NORTH);
        checkupPanel.add(checkupScroll, BorderLayout.CENTER);
        checkupPanel.add(bottomBtns, BorderLayout.SOUTH);
        tabPanel.add(checkupPanel, BorderLayout.CENTER);

        return tabPanel;
    }

    private JPanel createSectionPanel(String title) {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(255, 255, 255, 210));
                g.fillRect(0, 0, getWidth(), getHeight());
                super.paintComponent(g);
            }
        };
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(title),
                new EmptyBorder(6, 10, 8, 10)
        ));
        return panel;
    }

    private void togglePregnancyMode() {
        boolean pregnant = chkPregnancyMode.isSelected();
        txtCycleLength.setEnabled(!pregnant);
        txtPeriodDuration.setEnabled(!pregnant);
        lblStartDatePrompt.setText(pregnant ? "Last Menstrual Period (LMP):" : "Last Period Start (YYYY-MM-DD):");
        rebuildSymptomCheckboxes(pregnant ? PREGNANCY_SYMPTOMS : REGULAR_SYMPTOMS);
    }

    private void rebuildSymptomCheckboxes(String[] options) {
        symptomsPanel.removeAll();
        symptomBoxes.clear();
        for (int i = 0; i < options.length; i++) {
            JCheckBox cb = new JCheckBox(options[i]);
            cb.setOpaque(false);
            cb.setFont(new Font("SansSerif", Font.PLAIN, 11));
            final int index = i;
            cb.addActionListener(e -> {
                if (index == 0 && cb.isSelected()) {
                    for (int j = 1; j < symptomBoxes.size(); j++) {
                        symptomBoxes.get(j).setSelected(false);
                    }
                } else if (index > 0 && cb.isSelected() && !symptomBoxes.isEmpty()) {
                    symptomBoxes.get(0).setSelected(false);
                }
            });
            if (i == 0) {
                cb.setSelected(true);
            }
            symptomBoxes.add(cb);
            symptomsPanel.add(cb);
        }
        symptomsPanel.revalidate();
        symptomsPanel.repaint();
    }

    private String getSelectedSymptoms() {
        List<String> selected = new ArrayList<>();
        for (JCheckBox cb : symptomBoxes) {
            if (cb.isSelected()) {
                selected.add(cb.getText());
            }
        }
        if (selected.isEmpty()) {
            return symptomBoxes.isEmpty() ? "None" : symptomBoxes.get(0).getText();
        }
        return String.join("; ", selected);
    }

    private void setSelectedSymptoms(String symptomsText) {
        if (symptomsText == null || symptomsText.trim().isEmpty()) {
            return;
        }
        String lower = symptomsText.toLowerCase();
        boolean matchedAny = false;
        for (JCheckBox cb : symptomBoxes) {
            boolean match = lower.contains(cb.getText().toLowerCase());
            cb.setSelected(match);
            if (match) {
                matchedAny = true;
            }
        }
        if (!matchedAny && !symptomBoxes.isEmpty()) {
            symptomBoxes.get(0).setSelected(true);
        }
    }

    private void processAndSaveEntry() {
        try {
            LocalDate startDate = LocalDate.parse(txtStartDate.getText().trim());
            boolean pregnant = chkPregnancyMode.isSelected();
            String symptoms = getSelectedSymptoms();

            int cycleLength = 0;
            int periodDuration = 0;

            if (!pregnant) {
                cycleLength = Integer.parseInt(txtCycleLength.getText().trim());
                periodDuration = Integer.parseInt(txtPeriodDuration.getText().trim());

                if (cycleLength < 10 || cycleLength > 90) {
                    JOptionPane.showMessageDialog(this, "Please enter a cycle length between 10 and 90 days.", "Input Error", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                if (periodDuration < 1 || periodDuration > 20) {
                    JOptionPane.showMessageDialog(this, "Please enter a period duration between 1 and 20 days.", "Input Error", JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }

            CycleRecord record = new CycleRecord(startDate, cycleLength, periodDuration, symptoms, pregnant);
            records.add(record);
            DatabaseManager.addCycleForUser(currentUser.getId(), record);
            updateDashboard(record);
            appendRecordToTable(record);

        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Invalid date format. Please use YYYY-MM-DD (e.g. 2026-12-03).", "Date Error", JOptionPane.ERROR_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Cycle length and period duration must be valid numbers.", "Number Error", JOptionPane.ERROR_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "MySQL save error: " + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateDashboard(CycleRecord record) {
        if (record.isPregnant()) {
            LocalDate dueDate = CycleCalculator.predictDueDate(record.getStartDate());
            long daysLeft = CycleCalculator.getDaysRemainingToDueDate(record.getStartDate());
            String dueText = daysLeft >= 0 ? " (" + daysLeft + " days left)" : " (" + Math.abs(daysLeft) + " days past due)";

            lblCurrentStatus.setText("Gestational Age: " + CycleCalculator.getGestationalAgeText(record.getStartDate()));
            lblNextPeriod.setText("Trimester: " + CycleCalculator.getTrimester(record.getStartDate()));
            lblOvulation.setText("Estimated Due Date: " + dueDate.format(DISPLAY_FMT) + dueText);
            lblFertileWindow.setText("Cycle Predictions: Paused (Pregnancy Mode)");
        } else {
            LocalDate nextPeriod = CycleCalculator.predictNextPeriod(record.getStartDate(), record.getCycleLength());
            LocalDate ovulation = CycleCalculator.predictOvulation(nextPeriod);
            LocalDate fertileStart = CycleCalculator.getFertileWindowStart(ovulation);
            LocalDate fertileEnd = CycleCalculator.getFertileWindowEnd(ovulation);

            long currentDay = CycleCalculator.getCurrentCycleDay(record.getStartDate());
            String phase = CycleCalculator.getCurrentPhase(record.getStartDate(), record.getCycleLength(), record.getPeriodDuration());
            long daysUntilNext = ChronoUnit.DAYS.between(LocalDate.now(), nextPeriod);

            String daysText = daysUntilNext >= 0 ? " (in " + daysUntilNext + " days)" : " (" + Math.abs(daysUntilNext) + " days overdue)";

            lblCurrentStatus.setText("Current Status: Day " + currentDay + " - " + phase);
            lblNextPeriod.setText("Next Expected Period: " + nextPeriod.format(DISPLAY_FMT) + daysText);
            lblOvulation.setText("Estimated Ovulation: " + ovulation.format(DISPLAY_FMT));
            lblFertileWindow.setText("Fertile Window: " + fertileStart.format(DISPLAY_FMT) + " to " + fertileEnd.format(DISPLAY_FMT));
        }

        HealthAssessment health = CycleCalculator.evaluateCycleHealth(record, records);
        lblHealthTitle.setText(health.summaryTitle);
        lblHealthTitle.setForeground(health.isNormal ? new Color(30, 110, 50) : new Color(170, 60, 20));
        txtHealthDetails.setText(health.details);

        updatePregnancyCareTab();
        updateDietTab();
    }

    private void updatePregnancyCareTab() {
        CycleRecord latestPregnancy = null;
        for (int i = records.size() - 1; i >= 0; i--) {
            if (records.get(i).isPregnant()) {
                latestPregnancy = records.get(i);
                break;
            }
        }

        if (latestPregnancy == null) {
            lblPregnancySummary.setText("No active pregnancy entry. Enable Pregnancy Mode on the first tab to track progress.");
            pregnancyProgressBar.setValue(0);
            pregnancyProgressBar.setString("0 / 40 weeks");
            txtWeeklyTip.setText("Weekly pregnancy guidance will appear here once Pregnancy Mode is active.");
            return;
        }

        LocalDate lmp = latestPregnancy.getStartDate();
        long weeks = CycleCalculator.getGestationalDays(lmp) / 7;
        int cappedWeeks = (int) Math.min(40, Math.max(0, weeks));
        LocalDate dueDate = CycleCalculator.predictDueDate(lmp);

        lblPregnancySummary.setText(CycleCalculator.getGestationalAgeText(lmp)
                + "  |  " + CycleCalculator.getTrimester(lmp)
                + "  |  Due: " + dueDate.format(DISPLAY_FMT));
        pregnancyProgressBar.setValue(cappedWeeks);
        pregnancyProgressBar.setString(weeks + " / 40 weeks (" + (cappedWeeks * 100 / 40) + "%)");
        txtWeeklyTip.setText(CycleCalculator.getWeeklyPregnancyTip(weeks));
    }

    private void addPrenatalCheckup() {
        try {
            LocalDate date = LocalDate.parse(txtCheckupDate.getText().trim());
            String weight = txtCheckupWeight.getText().trim();
            String notes = txtCheckupNotes.getText().trim();

            if (weight.isEmpty() || notes.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter both weight and checkup notes.", "Input Required", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int week = 0;
            for (int i = records.size() - 1; i >= 0; i--) {
                if (records.get(i).isPregnant()) {
                    long days = Math.max(0, ChronoUnit.DAYS.between(records.get(i).getStartDate(), date));
                    week = (int) (days / 7);
                    break;
                }
            }

            PregnancyCheckup saved = DatabaseManager.addCheckupForUser(currentUser.getId(), date, week, weight, notes);
            appendCheckupToTable(saved);
            txtCheckupNotes.setText("");
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Use YYYY-MM-DD format for checkup date.", "Date Error", JOptionPane.ERROR_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "MySQL error: " + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearPrenatalCheckups() {
        int confirm = JOptionPane.showConfirmDialog(this, "Delete all your prenatal checkup logs?", "Confirm Clear", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                DatabaseManager.clearCheckupsForUser(currentUser.getId());
                checkupTableModel.setRowCount(0);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "MySQL error: " + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void appendCheckupToTable(PregnancyCheckup checkup) {
        checkupTableModel.addRow(new Object[]{
            checkup.getDate().format(DISPLAY_FMT),
            "Week " + checkup.getWeek(),
            checkup.getWeightKg() + " kg",
            checkup.getNotes()
        });
    }

    private void appendRecordToTable(CycleRecord record) {
        HealthAssessment health = CycleCalculator.evaluateCycleHealth(record, records);
        if (record.isPregnant()) {
            LocalDate dueDate = CycleCalculator.predictDueDate(record.getStartDate());
            String statusBadge = health.isNormal ? "Pregnant" : "Check Doctor";
            tableModel.addRow(new Object[]{
                record.getStartDate().format(DISPLAY_FMT),
                "Paused",
                "N/A",
                "Due " + dueDate.format(DISPLAY_FMT),
                statusBadge,
                record.getSymptoms()
            });
        } else {
            LocalDate nextPeriod = CycleCalculator.predictNextPeriod(record.getStartDate(), record.getCycleLength());
            String statusBadge = health.isNormal ? "Normal" : "Irregular";
            tableModel.addRow(new Object[]{
                record.getStartDate().format(DISPLAY_FMT),
                record.getCycleLength() + " days",
                record.getPeriodDuration() + " days",
                nextPeriod.format(DISPLAY_FMT),
                statusBadge,
                record.getSymptoms()
            });
        }
    }

    private void loadUserDataFromDatabase() {
        try {
            List<CycleRecord> userCycles = DatabaseManager.getCyclesForUser(currentUser.getId());
            for (CycleRecord r : userCycles) {
                records.add(r);
                appendRecordToTable(r);
            }
            if (!records.isEmpty()) {
                CycleRecord latest = records.get(records.size() - 1);
                chkPregnancyMode.setSelected(latest.isPregnant());
                togglePregnancyMode();
                txtStartDate.setText(latest.getStartDate().toString());
                if (!latest.isPregnant()) {
                    txtCycleLength.setText(String.valueOf(latest.getCycleLength()));
                    txtPeriodDuration.setText(String.valueOf(latest.getPeriodDuration()));
                }
                setSelectedSymptoms(latest.getSymptoms());
                updateDashboard(latest);
            } else {
                updatePregnancyCareTab();
                updateDietTab();
            }

            List<PregnancyCheckup> checkups = DatabaseManager.getCheckupsForUser(currentUser.getId());
            for (PregnancyCheckup c : checkups) {
                appendCheckupToTable(c);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading user records from MySQL: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearHistory() {
        int confirm = JOptionPane.showConfirmDialog(this, "Delete all saved cycle logs for " + currentUser.getUsername() + "?",
                "Confirm Clear", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            records.clear();
            tableModel.setRowCount(0);
            try {
                DatabaseManager.clearCyclesForUser(currentUser.getId());
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "MySQL error: " + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
            }
            chkPregnancyMode.setSelected(false);
            togglePregnancyMode();
            lblCurrentStatus.setText("Current Status: --");
            lblNextPeriod.setText("Next Expected Period: --");
            lblOvulation.setText("Estimated Ovulation: --");
            lblFertileWindow.setText("Fertile Window: --");
            lblHealthTitle.setText("Status: Enter cycle details above and click Calculate & Save.");
            lblHealthTitle.setForeground(Color.BLACK);
            txtHealthDetails.setText("History cleared.");
            updatePregnancyCareTab();
            updateDietTab();
        }
    }

    private JPanel buildDietGuideTab() {
        JPanel tabPanel = new JPanel(new BorderLayout(10, 10));
        tabPanel.setOpaque(false);
        tabPanel.setBorder(new EmptyBorder(6, 2, 2, 2));

        JPanel dietPanel = createSectionPanel("Recommended Foods & Nutrition");
        dietPanel.setLayout(new BorderLayout(8, 8));

        lblDietHeading = new JLabel("Diet Plan: General Balanced Nutrition");
        lblDietHeading.setFont(new Font("SansSerif", Font.BOLD, 14));

        txtDietDetails = new JTextArea(10, 50);
        txtDietDetails.setText(CycleCalculator.getDietSuggestion(null));
        txtDietDetails.setFont(new Font("SansSerif", Font.PLAIN, 13));
        txtDietDetails.setEditable(false);
        txtDietDetails.setLineWrap(true);
        txtDietDetails.setWrapStyleWord(true);
        txtDietDetails.setOpaque(false);

        dietPanel.add(lblDietHeading, BorderLayout.NORTH);
        dietPanel.add(txtDietDetails, BorderLayout.CENTER);

        JPanel shopPromptPanel = createSectionPanel("Care Essentials");
        shopPromptPanel.setLayout(new BorderLayout(8, 8));
        JLabel lblShopNote = new JLabel("Need pads, a heating bag, menstrual cup, or iron/prenatal vitamins? Open the shop below.");
        JButton btnGoToShop = new JButton("Go to Essentials Shop");
        btnGoToShop.addActionListener(e -> tabbedPane.setSelectedIndex(3));

        JPanel btnWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        btnWrap.setOpaque(false);
        btnWrap.add(btnGoToShop);

        shopPromptPanel.add(lblShopNote, BorderLayout.NORTH);
        shopPromptPanel.add(btnWrap, BorderLayout.CENTER);

        tabPanel.add(dietPanel, BorderLayout.CENTER);
        tabPanel.add(shopPromptPanel, BorderLayout.SOUTH);
        return tabPanel;
    }

    private JPanel buildShopTab() {
        JPanel tabPanel = new JPanel(new BorderLayout(10, 10));
        tabPanel.setOpaque(false);
        tabPanel.setBorder(new EmptyBorder(6, 2, 2, 2));

        JPanel grid = new JPanel(new GridLayout(2, 2, 10, 10));
        grid.setOpaque(false);

        grid.add(createProductPanel("Organic Cotton Pads", 180,
                "Soft, rash-free sanitary pads (Pack of 12).", "/cycletracker/products/pads.jpg"));
        grid.add(createProductPanel("Hot Water Heating Bag", 350,
                "Warmth relief for period cramps and backache.", "/cycletracker/products/heating_pad.jpg"));
        grid.add(createProductPanel("Silicone Menstrual Cup", 450,
                "Reusable eco-friendly cup with cotton pouch.", "/cycletracker/products/cup.jpg"));
        grid.add(createProductPanel("Iron & Folate Vitamins", 299,
                "Daily iron, folic acid, and prenatal support.", "/cycletracker/products/vitamins.jpg"));

        JPanel cartPanel = createSectionPanel("Shopping Cart");
        cartPanel.setLayout(new BorderLayout(8, 0));

        lblCartSummary = new JLabel("Cart: 0 item(s)  |  Total: Rs. 0");
        lblCartSummary.setFont(new Font("SansSerif", Font.BOLD, 13));

        JPanel cartBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        cartBtns.setOpaque(false);
        JButton btnClearCart = new JButton("Clear Cart");
        btnClearCart.addActionListener(e -> clearCart());
        JButton btnPlaceOrder = new JButton("Place Order");
        btnPlaceOrder.addActionListener(e -> placeOrder());
        cartBtns.add(btnClearCart);
        cartBtns.add(btnPlaceOrder);

        cartPanel.add(lblCartSummary, BorderLayout.WEST);
        cartPanel.add(cartBtns, BorderLayout.EAST);

        tabPanel.add(grid, BorderLayout.CENTER);
        tabPanel.add(cartPanel, BorderLayout.SOUTH);
        return tabPanel;
    }

    private JPanel createProductPanel(String name, int price, String description, String imagePath) {
        JPanel card = createSectionPanel(name + " - Rs. " + price);
        card.setLayout(new BorderLayout(10, 6));

        JLabel imgLabel = new JLabel();
        imgLabel.setPreferredSize(new Dimension(96, 96));
        imgLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imgLabel.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
        ImageIcon icon = loadScaledProductIcon(imagePath, 92, 92);
        if (icon != null) {
            imgLabel.setIcon(icon);
        } else {
            imgLabel.setText("No Image");
        }

        JTextArea descArea = new JTextArea(description);
        descArea.setFont(new Font("SansSerif", Font.PLAIN, 12));
        descArea.setEditable(false);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setOpaque(false);

        JButton btnBuy = new JButton("Buy / Add to Cart");
        btnBuy.addActionListener(e -> addToCart(name, price));

        JPanel rightCol = new JPanel(new BorderLayout(4, 6));
        rightCol.setOpaque(false);
        rightCol.add(descArea, BorderLayout.CENTER);
        rightCol.add(btnBuy, BorderLayout.SOUTH);

        card.add(imgLabel, BorderLayout.WEST);
        card.add(rightCol, BorderLayout.CENTER);
        return card;
    }

    private ImageIcon loadScaledProductIcon(String resourcePath, int width, int height) {
        try {
            Image img = null;
            InputStream stream = CycleTrackerApp.class.getResourceAsStream(resourcePath);
            if (stream != null) {
                img = ImageIO.read(stream);
            } else {
                File fallback = new File("src" + resourcePath);
                if (fallback.exists()) {
                    img = ImageIO.read(fallback);
                }
            }
            if (img != null) {
                Image scaled = img.getScaledInstance(width, height, Image.SCALE_SMOOTH);
                return new ImageIcon(scaled);
            }
        } catch (IOException ignored) {
        }
        return null;
    }

    private void addToCart(String productName, int price) {
        cartItems.add(productName + " (Rs. " + price + ")");
        cartTotal += price;
        lblCartSummary.setText("Cart: " + cartItems.size() + " item(s)  |  Total: Rs. " + cartTotal);
    }

    private void clearCart() {
        cartItems.clear();
        cartTotal = 0;
        lblCartSummary.setText("Cart: 0 item(s)  |  Total: Rs. 0");
    }

    private void placeOrder() {
        if (cartItems.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Your cart is empty. Please add an item first.",
                    "Empty Cart", JOptionPane.WARNING_MESSAGE);
            return;
        }
        StringBuilder summary = new StringBuilder();
        summary.append("Order placed for ").append(currentUser.getFullName()).append(":\n\n");
        for (String item : cartItems) {
            summary.append("- ").append(item).append("\n");
        }
        summary.append("\nTotal Amount: Rs. ").append(cartTotal);
        JOptionPane.showMessageDialog(this, summary.toString(), "Order Confirmed", JOptionPane.INFORMATION_MESSAGE);
        clearCart();
    }

    private void updateDietTab() {
        CycleRecord latest = records.isEmpty() ? null : records.get(records.size() - 1);
        if (latest == null) {
            lblDietHeading.setText("Diet Plan: General Balanced Nutrition");
        } else if (latest.isPregnant()) {
            lblDietHeading.setText("Diet Plan: Pregnancy Care (" + CycleCalculator.getTrimester(latest.getStartDate()) + ")");
        } else {
            String phase = CycleCalculator.getCurrentPhase(latest.getStartDate(), latest.getCycleLength(), latest.getPeriodDuration());
            lblDietHeading.setText("Diet Plan: " + phase);
        }
        txtDietDetails.setText(CycleCalculator.getDietSuggestion(latest));
    }

    private void logout() {
        dispose();
        new LoginFrame().setVisible(true);
    }

    private static class BackgroundPanel extends JPanel {
        private Image bgImage;

        public BackgroundPanel(String resourcePath) {
            try {
                InputStream stream = CycleTrackerApp.class.getResourceAsStream(resourcePath);
                if (stream != null) {
                    bgImage = ImageIO.read(stream);
                } else {
                    File fallback = new File("src" + resourcePath);
                    if (fallback.exists()) {
                        bgImage = ImageIO.read(fallback);
                    }
                }
            } catch (IOException ignored) {
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (bgImage != null) {
                g.drawImage(bgImage, 0, 0, getWidth(), getHeight(), this);
            } else {
                g.setColor(new Color(248, 244, 246));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        }
    }

    public static void main(String[] args) {
        LoginFrame.main(args);
    }
}
