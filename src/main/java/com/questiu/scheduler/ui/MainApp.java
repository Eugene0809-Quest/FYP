package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.AvailabilityDao;
import com.questiu.scheduler.dao.DashboardDao;
import com.questiu.scheduler.dao.LeaveRequestDao;
import com.questiu.scheduler.dao.EmployeeDao;
import com.questiu.scheduler.dao.PreferenceDao;
import com.questiu.scheduler.dao.PayrollRecordDao;
import com.questiu.scheduler.dao.PublicHolidayDao;
import com.questiu.scheduler.dao.ComplianceDao;
import com.questiu.scheduler.dao.ObjectiveWeightDao;
import com.questiu.scheduler.dao.ScheduleAssignmentDao;
import com.questiu.scheduler.dao.SolverWeightsDao;
import com.questiu.scheduler.dao.ScheduleDao;
import com.questiu.scheduler.dao.RoleDao;
import com.questiu.scheduler.dao.ShiftDao;
import com.questiu.scheduler.model.*;
import com.questiu.scheduler.payroll.PayrollCalculator;
import com.questiu.scheduler.solver.ComplianceChecker;
import com.questiu.scheduler.solver.ManualScheduleValidator;
import com.questiu.scheduler.solver.PreferenceScorer;
import com.questiu.scheduler.solver.SchedulingEngine;
import com.questiu.scheduler.solver.SolverWeights;
import javafx.application.Application;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Multi-tab prototype UI (Section 3.7). "Roster & Payroll" offers item #3
 * (Automatic/Manual toggle), item #4 (a "Week starting" picker feeding
 * public-holiday-aware payroll), and item #5 (EPF/SOCSO/EIS columns and net
 * pay - see PayrollCalculator/StatutoryRates for the formulas). "Employees"
 * is registration + listing. "Public Holidays" (item #4) lets the admin
 * maintain the calendar those payroll calls check against.
 */
public class MainApp extends Application {

    private static final String STYLESHEET = "/css/app.css";
    private static final String MONO_STYLESHEET = "/css/theme-mono.css";
    /** true = grey-and-white theme (loaded after app.css); false = the original blue look. */
    static final boolean USE_MONO_THEME = true;

    private AdminShell shell;

    private void applyStyles(Scene scene) {
        scene.getStylesheets().add(getClass().getResource(STYLESHEET).toExternalForm());
        if (USE_MONO_THEME) {
            scene.getStylesheets().add(getClass().getResource(MONO_STYLESHEET).toExternalForm());
        }
    }

    private static int countPendingLeave() {
        try {
            return new LeaveRequestDao().findAll(true).size();
        } catch (Exception ex) {
            return 0;
        }
    }

    // --- Roster & Payroll tab ---
    private final TableView<PayrollRow> payrollTable = new TableView<>();
    private final Label statusLabel = new Label("Ready. Click 'Generate Roster' to run.");
    private final RadioButton autoRadio = new RadioButton("Auto-generate");
    private final RadioButton manualRadio = new RadioButton("Manual");
    private final CheckBox sixDayBox = new CheckBox("6-day week (full-time)");
    // Rosters are normally planned for the coming week, so the picker starts on next Monday.
    private final DatePicker weekStartPicker = new DatePicker(mondayOf(LocalDate.now()).plusWeeks(1));
    private final BorderPane rosterContent = new BorderPane();
    private final StatusSummaryPane summaryPane = new StatusSummaryPane();
    private boolean weekListenerAdded = false; // buildRosterTab runs on every admin login
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private List<Employee> cachedEmployees;
    private List<Shift> cachedShifts;
    private ManualAssignmentPane manualPane;
    private final Button saveButton = new Button("Save to Database");
    private User currentUser;
    private Company company;

    // Result of the most recent Generate click (either mode), ready to persist on Save
    private List<RosterAssignment> lastAssignments;
    private List<PayrollRecord> lastPayroll;
    private Map<Integer, Shift> lastShiftsById;
    private LocalDate lastWeekStart;
    private String lastScheduleStatus; // 'GENERATED' (Automatic) or 'DRAFT' (Manual)
    private Double lastObjectiveValue; // solver objective in RM-equivalent (Automatic); null for Manual
    private SolverWeights lastWeights; // the objective weights used by the last Automatic run; null for Manual
    private ComplianceChecker.Report lastCompliance; // audit of the last roster; null if it could not be computed
    private double lastSoftPenalty;                    // its preference violation score

    // --- Employees tab ---
    private final TableView<EmployeeRow> employeeTable = new TableView<>();
    private final Label employeeStatusLabel = new Label("");
    private final CheckBox showStatutoryCheck = new CheckBox("Show more columns (ID, username, IC, EPF, SOCSO, EIS, joined, bank)");
    private final List<TableColumn<EmployeeRow, String>> statutoryColumns = new ArrayList<>();
    private Map<Integer, String> roleNamesById = Map.of();

       @Override
    public void start(Stage stage) {
        try {
            company = new com.questiu.scheduler.dao.CompanyDao().find();
        } catch (Exception ex) {
            company = null; // keep the login screen usable if the database is unreachable
        }
        String title = company != null
                ? company.getCompanyName() + " - SmartShift: Shift Scheduling and Payroll"
                : "SmartShift: Shift Scheduling and Payroll";
        String dbName = com.questiu.scheduler.dao.DatabaseConnection.databaseName();
        if (!"smartshift".equals(dbName)) {
            title += "   [TEST DATABASE: " + dbName + "]";   // so a scratch copy is never mistaken for live data
        }
        stage.setTitle(title);
        showLoginScreen(stage);
        stage.show();
    }

    private void showLoginScreen(Stage stage) {
        Scene scene = new Scene(LoginView.build(user -> showMainTabs(stage, user)), 440, 380);
        applyStyles(scene);
        stage.setScene(scene);
    }
        private void showStaffScreen(Stage stage, User staffUser) {
        currentUser = staffUser;
        Scene scene = new Scene(StaffHomeView.build(staffUser, company, () -> showLoginScreen(stage)), 1250, 680);
        applyStyles(scene);
        stage.setScene(scene);
        stage.setMinWidth(800);
        stage.setMinHeight(500);
    }

        private void showMainTabs(Stage stage, User loggedInUser) {
        if (loggedInUser.isStaff()) {
            showStaffScreen(stage, loggedInUser);
            return;
        }
        currentUser = loggedInUser;
        UserRole role = loggedInUser.getRole();
        boolean seesPay = AccessPolicy.seesPay(role);
        boolean managesTime = AccessPolicy.managesTime(role);
        boolean managesRecords = AccessPolicy.managesStaffRecords(role);
        Set<AdminShell.Screen> allowed = AccessPolicy.screens(role);
        forgetLastResult(); // never show the previous user's unsaved result
        String dbName = com.questiu.scheduler.dao.DatabaseConnection.databaseName();
        String testNote = "smartshift".equals(dbName) ? null : "TEST DATABASE: " + dbName;
        String hours = company != null && company.getOpeningTime() != null && company.getClosingTime() != null
                ? "Restaurant hours " + company.getOpeningTime() + "\u2013" + company.getClosingTime()
                : null;

        // Screens that keep their state are built once; the others are rebuilt each time they open.
        Node rosterScreen = allowed.contains(AdminShell.Screen.ROSTER) ? buildRosterTab() : null;
        Node employeesScreen = buildEmployeesTab(stage);
        PublicHolidayPane holidaysScreen = new PublicHolidayPane();
        if (!managesRecords) holidaysScreen.viewOnly(); // only HR changes holidays
        Node weightsScreen = allowed.contains(AdminShell.Screen.WEIGHTS) ? new SolverWeightsPane() : null;

        shell = new AdminShell(company != null ? company.getCompanyName() : "SmartShift", testNote,
                loggedInUser.getFullName(), String.valueOf(loggedInUser.getRole()),
                () -> ChangePasswordDialog.show(stage, loggedInUser),
                () -> showLoginScreen(stage),
                MainApp::countPendingLeave);

        DashboardPane.Actions dashboardActions = new DashboardPane.Actions() {
            @Override public void generate(LocalDate weekStart) {
                weekStartPicker.setValue(weekStart);
                shell.select(AdminShell.Screen.ROSTER);
            }
            @Override public void openLeave() { shell.select(AdminShell.Screen.LEAVE); }
            @Override public void openSavedSchedules() { shell.select(AdminShell.Screen.SAVED); }
        };
        DashboardDao dashboardDao = new DashboardDao();

        shell.addGroup("OVERVIEW");
        shell.addFreshScreen(AdminShell.Screen.DASHBOARD, "Dashboard", () -> {
            DashboardPane pane = new DashboardPane(loggedInUser.getFullName(), hours, dashboardDao::load, dashboardActions);
            pane.limitTo(seesPay, managesTime);
            return pane;
        });
        shell.addGroup(managesTime ? "SCHEDULING" : "PAY AND ROSTERS");
        if (allowed.contains(AdminShell.Screen.ROSTER)) {
            shell.addScreen(AdminShell.Screen.ROSTER, "Roster", rosterScreen);
        }
        if (allowed.contains(AdminShell.Screen.PAYROLL)) {
            shell.addFreshScreen(AdminShell.Screen.PAYROLL, "Payroll", PayrollPane::new);
        }
        shell.addFreshScreen(AdminShell.Screen.SAVED, "Saved Schedules", () -> {
            SavedSchedulesPane pane = new SavedSchedulesPane(loggedInUser);
            if (!managesTime) pane.viewOnly();
            return pane;
        });
        if (allowed.contains(AdminShell.Screen.STAFFING)) {
            shell.addFreshScreen(AdminShell.Screen.STAFFING, "Staffing Needs",
                    () -> StaffingNeedsPane.build(this::forgetGeneratedRoster));
        }
        shell.addScreen(AdminShell.Screen.HOLIDAYS, "Public Holidays", holidaysScreen);
        shell.addGroup("PEOPLE");
        shell.addScreen(AdminShell.Screen.EMPLOYEES, "Employees", employeesScreen);
        if (allowed.contains(AdminShell.Screen.LEAVE)) {
            shell.addFreshScreen(AdminShell.Screen.LEAVE, "Leave Requests", () -> AdminLeavePane.build(loggedInUser));
        }
        shell.addGroup("MESSAGES");
        shell.addFreshScreen(AdminShell.Screen.FEEDBACK, "Feedback",
                () -> new FeedbackPane(loggedInUser, shell::refreshLeaveBadge));
        if (role != UserRole.ADMIN) {
            shell.setFeedbackCounter(() -> new com.questiu.scheduler.dao.FeedbackDao().countOpen(role));
        }
        if (allowed.contains(AdminShell.Screen.WEIGHTS)) {
            shell.addGroup("SYSTEM");
            shell.addScreen(AdminShell.Screen.WEIGHTS, "Solver Weights", weightsScreen);
            shell.addFreshScreen(AdminShell.Screen.ACCOUNTS, "Accounts", AccountsPane::new);
        }

        Scene scene = new Scene(shell, 1250, 720);
        applyStyles(scene);
        stage.setScene(scene);
        stage.setMinWidth(1000);
        stage.setMinHeight(560);
        stage.setWidth(1250);
        shell.select(AdminShell.Screen.DASHBOARD);
        loadEmployeesIntoTable();
    }

    // ---------------- Roster & Payroll tab ----------------

    /**
     * Item #3: an Automatic/Manual radio toggle. Automatic keeps running the
     * existing CP-SAT pipeline unchanged; Manual shows ManualAssignmentPane
     * instead and skips the solver entirely (computeManualPayroll). Both
     * paths end at the same PayrollCalculator call, so a manual roster and a
     * solved roster are always priced identically (Section 3.5 / 2.2.3).
     *
     * Item #4: the "Week starting" DatePicker tells both paths which Monday
     * shift_definition.day_of_week should be measured from, so shifts can be
     * checked against the public_holiday calendar for 2x holiday pay.
     */
    private BorderPane buildRosterTab() {
        ToggleGroup modeGroup = new ToggleGroup();
        autoRadio.setToggleGroup(modeGroup);
        manualRadio.setToggleGroup(modeGroup);
        autoRadio.setSelected(true);
        autoRadio.setTooltip(new Tooltip("The CP-SAT solver builds the whole roster for you."));
        manualRadio.setTooltip(new Tooltip("You choose who works each shift; the rules are checked afterwards."));
        modeGroup.selectedToggleProperty().addListener((obs, oldT, newT) -> {
            if (manualRadio.isSelected()) {
                // Re-query on every switch to Manual, not just once when this tab first
                // opened - otherwise a new employee registered (or an availability edit
                // made) elsewhere in the app wouldn't show up here without restarting.
                loadShiftDataForRoster();
            } else {
                refreshRosterModeView();
            }
        });

        weekStartPicker.setPrefWidth(155);
        weekStartPicker.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        weekStartPicker.setConverter(DateFormats.dayMonthYear());
        weekStartPicker.setTooltip(new Tooltip(
                "The Monday of the week you're generating a roster for - matched against the Public Holidays calendar."));
        // Manual mode: when the week changes, hide people on approved leave for the new week
        // (the screen is not rebuilt, so the other picks are kept).
        if (!weekListenerAdded) {
            weekListenerAdded = true;
            weekStartPicker.valueProperty().addListener((obs, oldV, newV) -> {
                if (manualRadio.isSelected() && manualPane != null) {
                    refreshManualLeave();
                }
            });
        }

        Button generateButton = new Button("Generate Roster");
        generateButton.getStyleClass().add("primary-button");
        generateButton.setOnAction(e -> {
            if (manualRadio.isSelected()) {
                computeManualPayroll();
            } else {
                runAutoPipeline();
            }
        });

        saveButton.getStyleClass().add("success-button");
        saveButton.setDisable(true);
        saveButton.setTooltip(new Tooltip(
                "Persists the roster shown above into the schedule / schedule_assignment / payroll_record tables."));
        saveButton.setOnAction(e -> saveToDatabase());

        sixDayBox.setTooltip(new Tooltip("Full-time staff work 6 days and rest 1. Part-time staff work "
                + "at least 3 days. Staff needed per shift becomes a minimum."));
        sixDayBox.disableProperty().bind(manualRadio.selectedProperty());
        sixDayBox.setSelected(true); // ticked every time the screen is built (each login)
        
        // A FlowPane wraps onto a second line when the window is narrow, instead of cutting the labels off.
        javafx.scene.layout.FlowPane controlsRow = new javafx.scene.layout.FlowPane(15, 8, autoRadio, manualRadio,
                new Label("Week starting:"), weekStartPicker, sixDayBox, generateButton, saveButton);
        controlsRow.setAlignment(Pos.CENTER_LEFT);

        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("status-label");
        HBox statusRow = new HBox(statusLabel);
        statusRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        statusLabel.setMaxWidth(Double.MAX_VALUE);

        // The plain message line takes no space when it is empty (the summary block below shows results).
        statusRow.visibleProperty().bind(statusLabel.textProperty().isNotEmpty());
        statusRow.managedProperty().bind(statusLabel.textProperty().isNotEmpty());

        VBox topBar = new VBox(6, controlsRow, statusRow, summaryPane);
        topBar.setPadding(new Insets(10));

        setupPayrollTableColumns();
        rosterContent.setCenter(payrollTable);

        BorderPane root = new BorderPane();
        root.setTop(topBar);
        root.setCenter(rosterContent);

        loadShiftDataForRoster();
        return root;
    }

    private void setupPayrollTableColumns() {
        TableColumn<PayrollRow, String> nameCol = new TableColumn<>("Employee");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));

        TableColumn<PayrollRow, String> daysCol = new TableColumn<>("Days");
        daysCol.setCellValueFactory(new PropertyValueFactory<>("days"));
        daysCol.setPrefWidth(60);
        daysCol.setMinWidth(50);

        TableColumn<PayrollRow, String> hoursCol = new TableColumn<>("Hours");
        hoursCol.setCellValueFactory(new PropertyValueFactory<>("hours"));

        TableColumn<PayrollRow, String> otCol = new TableColumn<>("Overtime\n(h)");
        otCol.setCellValueFactory(new PropertyValueFactory<>("overtime"));

        TableColumn<PayrollRow, String> holidayCol = new TableColumn<>("Holiday\n(RM)");
        holidayCol.setCellValueFactory(new PropertyValueFactory<>("holidayPay"));

        TableColumn<PayrollRow, String> payCol = new TableColumn<>("Gross\n(RM)");
        payCol.setCellValueFactory(new PropertyValueFactory<>("pay"));

        TableColumn<PayrollRow, String> epfCol = new TableColumn<>("EPF\n(RM)");
        epfCol.setCellValueFactory(new PropertyValueFactory<>("epf"));

        TableColumn<PayrollRow, String> socsoCol = new TableColumn<>("SOCSO\n(RM)");
        socsoCol.setCellValueFactory(new PropertyValueFactory<>("socso"));

        TableColumn<PayrollRow, String> eisCol = new TableColumn<>("EIS\n(RM)");
        eisCol.setCellValueFactory(new PropertyValueFactory<>("eis"));

        TableColumn<PayrollRow, String> netPayCol = new TableColumn<>("Net\n(RM)");
        netPayCol.setCellValueFactory(new PropertyValueFactory<>("netPay"));

        // setAll, not addAll: the table is created once but this runs on every admin login
        payrollTable.getColumns().setAll(nameCol, daysCol, hoursCol, otCol, holidayCol, payCol, epfCol, socsoCol, eisCol, netPayCol);
        // Fit the columns inside the window (no sideways scrolling, no cut-off headers).
        payrollTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        nameCol.setPrefWidth(190);
        nameCol.setMinWidth(120);
        boolean seesPay = AccessPolicy.seesPay(currentUser.getRole());
        for (TableColumn<PayrollRow, String> c : List.of(holidayCol, payCol, epfCol, socsoCol, eisCol, netPayCol)) {
            c.setVisible(seesPay);
        }
        for (TableColumn<PayrollRow, String> c : List.of(hoursCol, otCol, holidayCol, payCol, epfCol, socsoCol, eisCol, netPayCol)) {
            c.setPrefWidth(105);
            c.setMinWidth(66);
        }
    }

    /** Loads employees/shifts/availability/holidays fresh from MySQL - called once when this
     *  tab first opens, and again every time the admin switches to Manual mode (see the mode
     *  toggle listener above), so Manual mode never shows stale employee/availability data. */
    private void loadShiftDataForRoster() {
        Thread worker = new Thread(() -> {
            try {
                List<Employee> employees = new EmployeeDao().findAllActive();
                List<Shift> shifts = new ShiftDao().findAll();
                List<Availability> availability = new AvailabilityDao().findAll();
                Map<Integer, String> roleNames = new RoleDao().findAll().stream()
                        .collect(Collectors.toMap(Role::getRoleId, Role::getRoleName));
                javafx.application.Platform.runLater(() -> {
                    cachedEmployees = employees;
                    cachedShifts = shifts;
                    manualPane = new ManualAssignmentPane(employees, shifts, availability, roleNames);
                    refreshRosterModeView();
                    refreshManualLeave();
                });
            } catch (Exception ex) {
                javafx.application.Platform.runLater(() ->
                        statusLabel.setText("Error loading shift data: " + ex.getMessage()));
            }
        });
        worker.setDaemon(true);
        worker.start();
    }

    /** Drops any unsaved result. */
    private void forgetLastResult() {
        lastAssignments = null;
        lastPayroll = null;
        lastShiftsById = null;
        lastWeekStart = null;
        manualPane = null;
        saveButton.setDisable(true);
        payrollTable.getItems().clear();
        summaryPane.clear();
        autoRadio.setSelected(true);
        statusLabel.setText("Ready. Click 'Generate Roster' to run the CP-SAT solver.");
    }

    /** After the staffing numbers change: an unsaved roster was made with the old ones, so drop it. */
    private void forgetGeneratedRoster() {
        lastAssignments = null;
        lastPayroll = null;
        lastShiftsById = null;
        lastWeekStart = null;
        saveButton.setDisable(true);
        payrollTable.getItems().clear();
        summaryPane.clear();
        manualPane = null;
        refreshRosterModeView();
        loadShiftDataForRoster();
    }

    /** employeeId -> days of the roster week (1-7) on approved leave; same source the automatic mode uses. */
    private Map<Integer, Set<Integer>> loadLeaveDays(LocalDate weekStart) throws Exception {
        List<LeaveRequest> approvedLeave = new com.questiu.scheduler.dao.LeaveRequestDao()
                .findApprovedOverlapping(weekStart, weekStart.plusDays(6));
        return com.questiu.scheduler.solver.LeaveAvailabilityFilter.leaveDaysByEmployee(approvedLeave, weekStart);
    }

    /**
     * Manual mode: hides people on approved leave from the slot dropdowns for the
     * week in the picker. Keeps every pick that is still valid; a pick that is now on
     * leave is cleared and listed in the warning text under the table.
     */
    private void refreshManualLeave() {
        ManualAssignmentPane pane = manualPane;
        if (pane == null) return;
        LocalDate weekStart = mondayOf(weekStartPicker.getValue() != null ? weekStartPicker.getValue() : LocalDate.now());
        Thread worker = new Thread(() -> {
            try {
                Map<Integer, Set<Integer>> leaveDays = loadLeaveDays(weekStart);
                int leaveDayCount = com.questiu.scheduler.solver.LeaveAvailabilityFilter.countEmployeeDays(leaveDays);
                Set<LocalDate> holidays = new PublicHolidayDao().findAllDates();
                javafx.application.Platform.runLater(() -> {
                    pane.setWeek(weekStart, holidays);
                    summaryPane.clear(); // a result shown for another week would be misleading
                    List<String> cleared = pane.applyLeave(leaveDays, weekStart);
                    pane.setWarningText(cleared.isEmpty() ? ""
                            : "Picks cleared because of approved leave:\n" + String.join("\n", cleared));
                    if (manualRadio.isSelected()) {
                        statusLabel.setText("Pick who works each shift, then click 'Generate Roster'. "
                                + "Week " + weekStart + ": approved leave hides " + leaveDayCount + " employee-day(s) from the lists.");
                    }
                });
            } catch (Exception ex) {
                javafx.application.Platform.runLater(() ->
                        statusLabel.setText("Error loading approved leave: " + ex.getMessage()));
            }
        });
        worker.setDaemon(true);
        worker.start();
    }

    private static String money(double amount) {
        return String.format("RM%,.2f", amount);
    }

    /** Result block for Automatic mode: one labelled row each for solver, week, preferences and payroll. */
    private void showAutoSummary(String solverStatus, long solveMillis, int unfilled,
                                 PreferenceScorer.Result prefScore, LocalDate weekStart,
                                 long holidaysThisWeek, int leaveDayCount,
                                 double totalNet, double totalEmployerCost,
                                 ComplianceChecker.Report compliance) {
        Map<String, List<StatusSummaryPane.Item>> rows = new LinkedHashMap<>();
        rows.put("Solver", List.of(
                solverStatus.equals("OPTIMAL")
                        ? StatusSummaryPane.good("Status", solverStatus)
                        : StatusSummaryPane.warn("Status", solverStatus),
                StatusSummaryPane.item("Solve time", String.format("%,d ms", solveMillis)),
                StatusSummaryPane.warnIf(unfilled > 0, "Unfilled slots", String.valueOf(unfilled))));
        rows.put("Compliance", complianceItems(compliance));
        rows.put("Week", List.of(
                StatusSummaryPane.item("Week starting", weekStart.format(DMY)),
                StatusSummaryPane.item("Holidays this week", String.valueOf(holidaysThisWeek)),
                StatusSummaryPane.item("Leave days respected", String.valueOf(leaveDayCount))));
        rows.put("Preferences", preferenceItems(prefScore));
        if (AccessPolicy.seesPay(currentUser.getRole())) rows.put("Payroll", List.of(
                StatusSummaryPane.item("Net payroll", money(totalNet)),
                StatusSummaryPane.item("Employer cost", money(totalEmployerCost))));
        summaryPane.showRows(rows);
    }

    /** Result block for Manual mode: coverage and warnings first, then the same week/preferences/payroll rows. */
    private void showManualSummary(ManualScheduleValidator.ValidationResult validation,
                                   PreferenceScorer.Result prefScore, LocalDate weekStart,
                                   long holidaysThisWeek, double totalNet, double totalEmployerCost,
                                   ComplianceChecker.Report compliance) {
        Map<String, List<StatusSummaryPane.Item>> rows = new LinkedHashMap<>();
        rows.put("Roster", List.of(
                StatusSummaryPane.item("Mode", "Manual"),
                StatusSummaryPane.warnIf(validation.unfilledSlots > 0, "Coverage",
                        String.format("%.0f%% (%d of %d slots filled)", validation.coveragePercent(),
                                validation.totalSlots - validation.unfilledSlots, validation.totalSlots)),
                StatusSummaryPane.warnIf(!validation.violations.isEmpty(), "Warnings",
                        String.valueOf(validation.violations.size()))));
        if (compliance != null) rows.put("Compliance", complianceItems(compliance));
        rows.put("Week", List.of(
                StatusSummaryPane.item("Week starting", weekStart.format(DMY)),
                StatusSummaryPane.item("Holidays this week", String.valueOf(holidaysThisWeek))));
        rows.put("Preferences", preferenceItems(prefScore));
        if (AccessPolicy.seesPay(currentUser.getRole())) rows.put("Payroll", List.of(
                StatusSummaryPane.item("Net payroll", money(totalNet)),
                StatusSummaryPane.item("Employer cost", money(totalEmployerCost))));
        summaryPane.showRows(rows);
    }

    /** Hard-rule violations (should be 0) and coverage from the independent roster audit. */
    private static List<StatusSummaryPane.Item> complianceItems(ComplianceChecker.Report compliance) {
        return List.of(
                StatusSummaryPane.warnIf(compliance.hardViolations > 0, "Hard-rule violations",
                        String.valueOf(compliance.hardViolations)),
                StatusSummaryPane.warnIf(compliance.unfilledPositions > 0, "Coverage",
                        String.format("%.0f%% (%d of %d positions filled)", compliance.coveragePercent(),
                                compliance.totalPositions - compliance.unfilledPositions,
                                compliance.totalPositions)));
    }

    private static List<StatusSummaryPane.Item> preferenceItems(PreferenceScorer.Result prefScore) {
        return List.of(
                StatusSummaryPane.item("Granted", String.valueOf(prefScore.preferredGranted)),
                StatusSummaryPane.warnIf(prefScore.avoidedImposed > 0, "Avoided but assigned",
                        String.valueOf(prefScore.avoidedImposed)),
                StatusSummaryPane.warnIf(prefScore.violationScore > 0, "Violation score",
                        String.valueOf(prefScore.violationScore)));
    }

    private void refreshRosterModeView() {
        summaryPane.clear();
        if (manualRadio.isSelected()) {
            if (manualPane == null) {
                rosterContent.setCenter(new Label("Loading employees, shifts and availability..."));
            } else {
                SplitPane split = new SplitPane();
                split.setOrientation(Orientation.VERTICAL);
                split.getItems().setAll(manualPane, payrollTable);
                split.setDividerPositions(0.65);
                rosterContent.setCenter(split);
            }
            statusLabel.setText("Pick who works each shift, then click 'Generate Roster'.");
        } else {
            rosterContent.setCenter(payrollTable);
            statusLabel.setText("Ready. Click 'Generate Roster' to run the CP-SAT solver.");
        }
    }

    /** Snaps any picked date to the Monday of its week, so day_of_week=1 always lines up with weekStart itself. */
    private static LocalDate mondayOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private void runAutoPipeline() {
        LocalDate weekStart = mondayOf(weekStartPicker.getValue() != null ? weekStartPicker.getValue() : LocalDate.now());
        final boolean sixDays = sixDayBox.isSelected(); // read on the UI thread, before solving

        Thread worker = new Thread(() -> {
            try {
                System.out.println("[UI] Starting pipeline...");
                javafx.application.Platform.runLater(() -> {
                    summaryPane.clear();
                    statusLabel.setText("Loading data...");
                });

                List<Employee> employees = new EmployeeDao().findAllActive();
                System.out.println("[UI] Loaded " + employees.size() + " employees");
                List<Shift> shifts = new ShiftDao().findAll();
                System.out.println("[UI] Loaded " + shifts.size() + " shifts");
                List<Availability> availability = new AvailabilityDao().findAll();
                System.out.println("[UI] Loaded " + availability.size() + " availability rows");
                List<LeaveRequest> approvedLeave = new com.questiu.scheduler.dao.LeaveRequestDao()
                        .findApprovedOverlapping(weekStart, weekStart.plusDays(6));
                Map<Integer, Set<Integer>> leaveDays = com.questiu.scheduler.solver.LeaveAvailabilityFilter
                        .leaveDaysByEmployee(approvedLeave, weekStart);
                final int leaveDayCount = com.questiu.scheduler.solver.LeaveAvailabilityFilter
                        .countEmployeeDays(leaveDays);
                List<Availability> usableAvailability = com.questiu.scheduler.solver.LeaveAvailabilityFilter
                        .apply(availability, leaveDays);
                System.out.println("[UI] Approved leave removes " + leaveDayCount + " employee-day(s) this week");
                Set<LocalDate> publicHolidays = new PublicHolidayDao().findAllDates();
                System.out.println("[UI] Loaded " + publicHolidays.size() + " public holidays on file");

                javafx.application.Platform.runLater(() -> statusLabel.setText("Solving with CP-SAT..."));
                System.out.println("[UI] Calling SchedulingEngine.solve()...");
                List<Preference> preferences = new PreferenceDao().findAll();
                System.out.println("[UI] Loaded " + preferences.size() + " shift preferences");
                SolverWeightsDao.Loaded loadedWeights = new SolverWeightsDao().load();
                System.out.println("[UI] Solver weights: " + loadedWeights.weights
                        + (loadedWeights.note == null ? "" : " - " + loadedWeights.note));
                SchedulingEngine.SolveResult result = new SchedulingEngine()
                        .setEveryoneWorksSixDays(sixDays)
                        .solve(employees, shifts, usableAvailability, preferences, weekStart, publicHolidays,
                                loadedWeights.weights, 10.0);
                System.out.println("[UI] Solve returned. Status: " + result.status);

                if (!result.isFeasible()) {
                    javafx.application.Platform.runLater(() ->
                            statusLabel.setText("No feasible schedule found (status: " + result.status + ")"));
                    return;
                }

                Map<Integer, Shift> shiftsById = shifts.stream()
                        .collect(Collectors.toMap(Shift::getShiftId, s -> s));
                List<PayrollRecord> payroll = new PayrollCalculator()
                        .calculate(employees, shiftsById, result.assignments, weekStart, publicHolidays);
                System.out.println("[UI] Payroll calculated for " + payroll.size() + " employees");

                long holidaysThisWeek = publicHolidays.stream()
                        .filter(d -> !d.isBefore(weekStart) && d.isBefore(weekStart.plusDays(7)))
                        .count();

                ObservableList<PayrollRow> rows = FXCollections.observableArrayList();
                for (PayrollRecord p : payroll) {
                    rows.add(new PayrollRow(
                            p.getEmployeeName(),
                            String.format("%.1f", p.getTotalHours()),
                            String.format("%.1f", p.getOvertimeHours()),
                            String.format("%.2f", p.getHolidayPay()),
                            String.format("%.2f", p.getTotalPay()),
                            String.format("%.2f", p.getStatutory().getEmployeeEpf()),
                            String.format("%.2f", p.getStatutory().getEmployeeSocso()),
                            String.format("%.2f", p.getStatutory().getEmployeeEis()),
                            String.format("%.2f", p.getStatutory().getNetPay())
                    ));
                }

                Map<Integer, Integer> daysById = daysWorked(result.assignments, shiftsById);
                for (int i = 0; i < payroll.size(); i++) {
                    rows.get(i).setDays(daysById.getOrDefault(payroll.get(i).getEmployeeId(), 0));
                }
                List<Employee> fullTime = employees.stream()
                        .filter(e -> e.getEmploymentType() == EmploymentType.FULL_TIME).collect(Collectors.toList());
                long onSixDays = fullTime.stream()
                        .filter(e -> daysById.getOrDefault(e.getEmployeeId(), 0) >= SchedulingEngine.SIX_DAY_WEEK)
                        .count();
                final String sixDayNote = sixDays
                        ? " Full-time on 6 days: " + onSixDays + " of " + fullTime.size() + ". "
                                + result.assignments.size() + " shifts assigned."
                        : "";

                double totalNet = payroll.stream().mapToDouble(p -> p.getStatutory().getNetPay().doubleValue()).sum();
                double totalEmployerCost = payroll.stream().mapToDouble(p -> p.getStatutory().getEmployerTotalCost().doubleValue()).sum();
                PreferenceScorer.Result prefScore = PreferenceScorer.score(result.assignments, preferences);
                // Independent audit of the solver's roster against the hard rules (must find none).
                ComplianceChecker.Report compliance = ComplianceChecker.check(
                        employees, shifts, availability, result.assignments, leaveDays, weekStart, sixDays);
                System.out.println("[UI] Compliance audit: " + compliance.hardViolations + " hard violation(s), "
                        + compliance.unfilledPositions + " unfilled position(s)");

                javafx.application.Platform.runLater(() -> {
                    payrollTable.setItems(rows);
                    statusLabel.setText("Roster generated for the week starting " + weekStart.format(DMY)
                            + ". Check it below, then click Save to Database." + sixDayNote
                            + (loadedWeights.note == null ? "" : " Note: " + loadedWeights.note));
                    showAutoSummary(result.status.toString(), result.solveTimeMillis, result.totalUnfilled,
                            prefScore, weekStart, holidaysThisWeek, leaveDayCount, totalNet, totalEmployerCost, compliance);
                    lastAssignments = result.assignments;
                    lastPayroll = payroll;
                    lastShiftsById = shiftsById;
                    lastWeekStart = weekStart;
                    lastScheduleStatus = "GENERATED";
                    lastObjectiveValue = result.objectiveValueRm();
                    lastWeights = loadedWeights.weights;
                    lastCompliance = compliance;
                    lastSoftPenalty = prefScore.violationScore;
                    saveButton.setDisable(false);
                });
                System.out.println("[UI] Done.");

            } catch (Throwable ex) {
                System.out.println("[UI] ERROR: " + ex);
                ex.printStackTrace();
                javafx.application.Platform.runLater(() -> statusLabel.setText("Error: " + ex.getMessage()));
            }
        });
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Manual-mode path for the Generate button: skips SchedulingEngine
     * entirely and builds the roster straight from whatever the admin
     * picked in ManualAssignmentPane, validates it against the two hard
     * constraints that can't be filtered per-slot, then reuses the exact
     * same PayrollCalculator (including the item #4 holiday premium) as the
     * automatic path.
     */
    private void computeManualPayroll() {
        if (manualPane == null || cachedEmployees == null || cachedShifts == null) {
            statusLabel.setText("Shift data is still loading - please wait a moment and try again.");
            return;
        }

        LocalDate weekStart = mondayOf(weekStartPicker.getValue() != null ? weekStartPicker.getValue() : LocalDate.now());
        Set<LocalDate> publicHolidays;
        try {
            publicHolidays = new PublicHolidayDao().findAllDates();
        } catch (Exception ex) {
            statusLabel.setText("Error loading public holidays: " + ex.getMessage());
            publicHolidays = Set.of();
        }

        List<RosterAssignment> assignments = manualPane.buildAssignments();
        Map<Integer, Set<Integer>> leaveDays;
        try {
            leaveDays = loadLeaveDays(weekStart);
        } catch (Exception ex) {
            statusLabel.setText("Error loading approved leave: " + ex.getMessage());
            leaveDays = Map.of();
        }
        ManualScheduleValidator.ValidationResult validation =
                new ManualScheduleValidator().validate(cachedEmployees, cachedShifts, assignments, leaveDays, weekStart);

        ComplianceChecker.Report compliance;
        try {
            compliance = ComplianceChecker.check(cachedEmployees, cachedShifts, new AvailabilityDao().findAll(),
                    assignments, leaveDays, weekStart);
        } catch (Exception ex) {
            compliance = null; // without the availability data the audit would report false problems
        }

        manualPane.setWarningText(validation.isClean()
                ? ""
                : "Compliance warnings (NO_OVERLAP / MAX_HOURS / LEAVE):\n" + String.join("\n", validation.violations));

        Map<Integer, Shift> shiftsById = cachedShifts.stream()
                .collect(Collectors.toMap(Shift::getShiftId, s -> s));
        List<PayrollRecord> payroll = new PayrollCalculator()
                .calculate(cachedEmployees, shiftsById, assignments, weekStart, publicHolidays);

        ObservableList<PayrollRow> rows = FXCollections.observableArrayList();
        for (PayrollRecord p : payroll) {
            rows.add(new PayrollRow(
                    p.getEmployeeName(),
                    String.format("%.1f", p.getTotalHours()),
                    String.format("%.1f", p.getOvertimeHours()),
                    String.format("%.2f", p.getHolidayPay()),
                    String.format("%.2f", p.getTotalPay()),
                    String.format("%.2f", p.getStatutory().getEmployeeEpf()),
                    String.format("%.2f", p.getStatutory().getEmployeeSocso()),
                    String.format("%.2f", p.getStatutory().getEmployeeEis()),
                    String.format("%.2f", p.getStatutory().getNetPay())
            ));
        }
        Map<Integer, Integer> daysById = daysWorked(assignments, shiftsById);
        for (int k = 0; k < payroll.size(); k++) {
            rows.get(k).setDays(daysById.getOrDefault(payroll.get(k).getEmployeeId(), 0));
        }
        payrollTable.setItems(rows);

        double totalNet = payroll.stream().mapToDouble(p -> p.getStatutory().getNetPay().doubleValue()).sum();
        double totalEmployerCost = payroll.stream().mapToDouble(p -> p.getStatutory().getEmployerTotalCost().doubleValue()).sum();
        long holidaysThisWeek = publicHolidays.stream()
                .filter(d -> !d.isBefore(weekStart) && d.isBefore(weekStart.plusDays(7)))
                .count();
        PreferenceScorer.Result prefScore;
        try {
            prefScore = PreferenceScorer.score(assignments, new PreferenceDao().findAll());
        } catch (Exception ex) {
            prefScore = PreferenceScorer.score(assignments, List.of());
        }
        statusLabel.setText("Manual roster calculated for the week starting " + weekStart.format(DMY)
                + ". Check it below, then click Save to Database.");
        showManualSummary(validation, prefScore, weekStart, holidaysThisWeek, totalNet, totalEmployerCost, compliance);

        lastAssignments = assignments;
        lastPayroll = payroll;
        lastShiftsById = shiftsById;
        lastWeekStart = weekStart;
        lastScheduleStatus = "DRAFT";
        lastObjectiveValue = null; // a hand-built roster has no solver objective
        lastWeights = null;        // ... and no objective weights
        lastCompliance = compliance;
        lastSoftPenalty = prefScore.violationScore;
        saveButton.setDisable(false);
    }

    /**
     * Item 4 (step 4 of the FYP1 plan): persists the most recently generated
     * roster + payroll into schedule / schedule_assignment / payroll_record.
     * Deliberately a separate button rather than auto-saving on every
     * Generate click, so re-running the solver or trying different manual
     * picks during testing doesn't clutter the schedule table with rows
     * that were never meant to be kept.
     */
    private void saveToDatabase() {
        if (lastAssignments == null || lastPayroll == null || lastShiftsById == null || lastWeekStart == null) {
            statusLabel.setText("Nothing to save yet - click 'Generate Roster' first.");
            return;
        }
        final List<RosterAssignment> assignmentsToSave = lastAssignments;
        final List<PayrollRecord> payrollToSave = lastPayroll;
        final Map<Integer, Shift> shiftsByIdToSave = lastShiftsById;
        final LocalDate weekStartToSave = lastWeekStart;
        final String statusToSave = lastScheduleStatus;
        final Double objectiveToSave = lastObjectiveValue;
        final SolverWeights weightsToSave = lastWeights;
        final ComplianceChecker.Report complianceToSave = lastCompliance;
        final double softPenaltyToSave = lastSoftPenalty;
        final Integer userId = currentUser != null ? currentUser.getUserId() : null;

        saveButton.setDisable(true);
        statusLabel.setText("Saving to database...");

        Thread worker = new Thread(() -> {
            try {
                int scheduleId = new ScheduleDao().create(weekStartToSave, statusToSave, objectiveToSave, userId);
                new ScheduleAssignmentDao().saveAll(scheduleId, assignmentsToSave, shiftsByIdToSave);
                new PayrollRecordDao().saveAll(scheduleId, payrollToSave);
                // Which weights produced this roster. Not essential, so a failure here must not hide
                // that the roster itself was saved.
                String weightsNote = "";
                if (weightsToSave != null) {
                    try {
                        new ObjectiveWeightDao().save(scheduleId, weightsToSave);
                    } catch (Exception wex) {
                        weightsNote = " (The solver weights used could not be recorded: " + wex.getMessage() + ")";
                    }
                }
                final String weightsNoteFinal = weightsNote;
                // The compliance audit of this roster. Also not essential: a failure must not hide the save.
                String complianceNote = "";
                if (complianceToSave != null) {
                    try {
                        int detailRows = new ComplianceDao().save(scheduleId, complianceToSave, softPenaltyToSave);
                        complianceNote = String.format(" Compliance report saved (%d hard-rule violation(s), %d detail row(s)).",
                                complianceToSave.hardViolations, detailRows);
                    } catch (Exception cex) {
                        complianceNote = " (The compliance report could not be recorded: " + cex.getMessage() + ")";
                    }
                }
                final String complianceNoteFinal = complianceNote;
                javafx.application.Platform.runLater(() -> {
                    statusLabel.setText(String.format(
                            "Saved as schedule #%d (%s, week starting %s): %d assignment(s), %d payroll record(s).",
                            scheduleId, statusToSave, weekStartToSave, assignmentsToSave.size(), payrollToSave.size())
                            + weightsNoteFinal + complianceNoteFinal);
                    saveButton.setDisable(false);
                });
            } catch (Exception ex) {
                javafx.application.Platform.runLater(() -> {
                    statusLabel.setText("Error saving to database: " + ex.getMessage());
                    saveButton.setDisable(false);
                });
            }
        });
        worker.setDaemon(true);
        worker.start();
    }

    // ---------------- Employees tab ----------------

    private BorderPane buildEmployeesTab(Stage stage) {
        Button registerButton = new Button("Register New Employee");
        registerButton.getStyleClass().add("primary-button");
        Button refreshButton = new Button("Refresh");
        registerButton.setOnAction(e -> openRegistrationDialog(stage));
        refreshButton.setOnAction(e -> loadEmployeesIntoTable());

        Button editButton = new Button("Edit Selected");
        Button activeButton = new Button();
        editButton.disableProperty().bind(employeeTable.getSelectionModel().selectedItemProperty().isNull());
        activeButton.disableProperty().bind(employeeTable.getSelectionModel().selectedItemProperty().isNull());
        activeButton.textProperty().bind(Bindings.createStringBinding(() -> {
            EmployeeRow selected = employeeTable.getSelectionModel().getSelectedItem();
            return selected != null && "Inactive".equals(selected.getStatus())
                    ? "Reactivate Selected" : "Deactivate Selected";
        }, employeeTable.getSelectionModel().selectedItemProperty()));
        editButton.setOnAction(e -> {
            EmployeeRow selected = employeeTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                EditEmployeeDialog.show(stage, Integer.parseInt(selected.getId()), this::loadEmployeesIntoTable);
            }
        });
        activeButton.setOnAction(e -> toggleSelectedEmployeeActive(stage));

        showStatutoryCheck.setSelected(false);
        showStatutoryCheck.setOnAction(e ->
                statutoryColumns.forEach(c -> c.setVisible(showStatutoryCheck.isSelected())));
        javafx.scene.layout.FlowPane topBar = new javafx.scene.layout.FlowPane(10, 8, registerButton, editButton,
                activeButton, refreshButton, showStatutoryCheck, employeeStatusLabel);
        if (!AccessPolicy.managesStaffRecords(currentUser.getRole())) {
            // Only HR changes staff records.
            topBar.getChildren().removeAll(registerButton, editButton, activeButton);
        }
        if (!AccessPolicy.seesPay(currentUser.getRole())) {
            topBar.getChildren().remove(showStatutoryCheck);
        }
        topBar.setPadding(new Insets(10));
        topBar.setAlignment(Pos.CENTER_LEFT);

        setupEmployeeTableColumns(stage);

        BorderPane root = new BorderPane();
        root.setTop(topBar);
        root.setCenter(employeeTable);
        return root;
    }

    /** Deactivates the selected employee (or reactivates an inactive one) after a confirmation. Nothing is deleted. */
    private void toggleSelectedEmployeeActive(Stage stage) {
        EmployeeRow selected = employeeTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        boolean makeActive = "Inactive".equals(selected.getStatus());

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(stage);
        confirm.setTitle(makeActive ? "Reactivate employee" : "Deactivate employee");
        confirm.setHeaderText((makeActive ? "Reactivate " : "Deactivate ") + selected.getName() + "?");
        confirm.setContentText(makeActive
                ? "They will be included in new rosters again and can log in again."
                : "They will be left out of new rosters and can no longer log in. "
                        + "Their saved rosters and payroll are kept. You can reactivate them later.");
        Optional<ButtonType> choice = confirm.showAndWait();
        if (choice.isPresent() && choice.get() == ButtonType.OK) {
            try {
                new EmployeeDao().setActive(Integer.parseInt(selected.getId()), makeActive);
                loadEmployeesIntoTable();
            } catch (Exception ex) {
                employeeStatusLabel.setText("Error: " + ex.getMessage());
            }
        }
    }

       private static TableColumn<EmployeeRow, String> textColumn(String title, String property, double width) {
        TableColumn<EmployeeRow, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        col.setPrefWidth(width);
        return col;
    }

    private void setupEmployeeTableColumns(Stage stage) {
        TableColumn<EmployeeRow, String> idCol = textColumn("ID", "id", 45);
        TableColumn<EmployeeRow, String> nameCol = textColumn("Name", "name", 140);
        TableColumn<EmployeeRow, String> statusCol = textColumn("Status", "status", 62);
        TableColumn<EmployeeRow, String> departmentCol = textColumn("Department", "department", 104);
        TableColumn<EmployeeRow, String> jobPositionCol = textColumn("Job Position", "jobPosition", 108);
        TableColumn<EmployeeRow, String> typeCol = textColumn("Type", "type", 78);
        TableColumn<EmployeeRow, String> rateCol = textColumn("Rate/hr", "rate", 66);
        TableColumn<EmployeeRow, String> maxHoursCol = textColumn("Max h/wk", "maxHours", 80);
        TableColumn<EmployeeRow, String> icCol = textColumn("IC No.", "icNumber", 110);
        TableColumn<EmployeeRow, String> epfCol = textColumn("EPF No.", "epfNumber", 115);
        TableColumn<EmployeeRow, String> socsoCol = textColumn("SOCSO No.", "socsoNumber", 125);
        TableColumn<EmployeeRow, String> eisCol = textColumn("EIS No.", "eisNumber", 115);
        TableColumn<EmployeeRow, String> joinedCol = textColumn("Joined", "dateJoined", 90);
        TableColumn<EmployeeRow, String> bankCol = textColumn("Bank Account", "bankAccount", 110);
        TableColumn<EmployeeRow, String> usernameCol = textColumn("Username", "loginName", 105);

        // One "Manage" menu replaces three separate button columns, so the row actions always fit
        // and are never pushed off the right edge of a narrow window.
        TableColumn<EmployeeRow, Void> actionsCol = new TableColumn<>("Actions");
        actionsCol.setPrefWidth(112);
        actionsCol.setMinWidth(110);
        actionsCol.setCellFactory(col -> new TableCell<>() {
            private final MenuButton menu = new MenuButton("Manage");
            {
                menu.setStyle("-fx-padding: 4 6 4 8;");
                menu.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
                MenuItem availability = new MenuItem("Availability\u2026");
                availability.setOnAction(e -> {
                    EmployeeRow row = getTableView().getItems().get(getIndex());
                    AvailabilityEditDialog.show(stage, Integer.parseInt(row.getId()), row.getName(),
                            MainApp.this::loadEmployeesIntoTable);
                });
                MenuItem preferences = new MenuItem("Shift preferences\u2026");
                preferences.setOnAction(e -> {
                    EmployeeRow row = getTableView().getItems().get(getIndex());
                    PreferenceEditDialog.show(stage, Integer.parseInt(row.getId()), row.getName(), null);
                });
                MenuItem login = new MenuItem("Staff login\u2026");
                login.setOnAction(e -> {
                    EmployeeRow row = getTableView().getItems().get(getIndex());
                    ManageLoginDialog.show(stage, Integer.parseInt(row.getId()), row.getName(),
                            MainApp.this::loadEmployeesIntoTable);
                });
                menu.getItems().addAll(availability, preferences, login);
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : menu);
            }
        });

        // Inactive employees are shown greyed out
        employeeTable.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(EmployeeRow item, boolean empty) {
                super.updateItem(item, empty);
                setStyle(!empty && item != null && "Inactive".equals(item.getStatus()) ? "-fx-opacity: 0.5;" : "");
            }
        });

        employeeTable.getColumns().setAll(
                idCol, nameCol, statusCol, departmentCol, jobPositionCol, typeCol, rateCol, maxHoursCol,
                icCol, epfCol, socsoCol, eisCol, joinedCol, bankCol, usernameCol, actionsCol);

        // The statutory numbers and bank account are hidden until the box above the table is ticked,
        // so the everyday columns and the Edit/Manage buttons fit without sideways scrolling.
        statutoryColumns.clear();
        statutoryColumns.addAll(List.of(idCol, usernameCol, icCol, epfCol, socsoCol, eisCol, joinedCol, bankCol));
        statutoryColumns.forEach(c -> c.setVisible(showStatutoryCheck.isSelected()));
        if (!AccessPolicy.seesPay(currentUser.getRole())) {
            for (TableColumn<EmployeeRow, String> c : List.of(rateCol, icCol, epfCol, socsoCol, eisCol, bankCol)) {
                c.setVisible(false);
            }
        }
        actionsCol.setVisible(AccessPolicy.managesTime(currentUser.getRole()));
    }

    private void openRegistrationDialog(Stage owner) {
        try {
            List<Role> roles = new RoleDao().findAll();
            if (roles.isEmpty()) {
                employeeStatusLabel.setText("No roles found in the 'role' table - add one first.");
                return;
            }
            EmployeeRegistrationDialog.show(owner, roles, this::loadEmployeesIntoTable);
        } catch (Exception ex) {
            employeeStatusLabel.setText("Error loading roles: " + ex.getMessage());
        }
    }

        private static String orBlank(String value) {
        return value == null ? "" : value;
    }

    private void loadEmployeesIntoTable() {
        Thread worker = new Thread(() -> {
            try {
                List<Role> roles = new RoleDao().findAll();
                roleNamesById = roles.stream()
                        .collect(Collectors.toMap(Role::getRoleId, Role::getRoleName));
                Map<Integer, String> positionNamesById = new com.questiu.scheduler.dao.JobPositionDao().findNamesById();
                Map<Integer, String> usernames = new com.questiu.scheduler.dao.UserDao().findUsernamesByEmployeeId();
                List<Employee> employees = new EmployeeDao().findAll();

                ObservableList<EmployeeRow> rows = FXCollections.observableArrayList();
                boolean seesPay = AccessPolicy.seesPay(currentUser.getRole());
                for (Employee e : employees) {
                    String jobPosition = e.getJobPositionId() == null
                            ? "(not set)"
                            : positionNamesById.getOrDefault(e.getJobPositionId(), "Position #" + e.getJobPositionId());
                    rows.add(new EmployeeRow(
                            String.valueOf(e.getEmployeeId()),
                            e.getFullName(),
                            roleNamesById.getOrDefault(e.getRoleId(), "Role #" + e.getRoleId()),
                            jobPosition,
                            e.getEmploymentType() == EmploymentType.PART_TIME ? "Part-time" : "Full-time",
                            seesPay ? e.getHourlyRate().toPlainString() : "",
                            e.getMaxWeeklyHours().toPlainString(),
                            seesPay ? orBlank(e.getBankAccountNumber()) : "",
                            seesPay ? orBlank(e.getIcNumber()) : "",
                            seesPay ? orBlank(e.getEpfNumber()) : "",
                            seesPay ? orBlank(e.getSocsoNumber()) : "",
                            seesPay ? orBlank(e.getEisNumber()) : "",
                            e.getDateJoined() == null ? "" : e.getDateJoined().toString(),
                            e.isActive() ? "Active" : "Inactive",
                            usernames.getOrDefault(e.getEmployeeId(), "(none)")
                    ));
                }
                javafx.application.Platform.runLater(() -> {
                    employeeTable.setItems(rows);
                    long inactiveCount = employees.stream().filter(e -> !e.isActive()).count();
                    employeeStatusLabel.setText(
                            EmployeeCountText.describe(employees.size() - inactiveCount, inactiveCount));
                });
            } catch (Exception ex) {
                javafx.application.Platform.runLater(() ->
                        employeeStatusLabel.setText("Error loading employees: " + ex.getMessage()));
            }
        });
        worker.setDaemon(true);
        worker.start();
    }

    public static void main(String[] args) {
        launch(args);
    }

    /** Number of different days each employee is rostered on. */
    private static Map<Integer, Integer> daysWorked(List<RosterAssignment> assignments, Map<Integer, Shift> shiftsById) {
        return assignments.stream().collect(Collectors.groupingBy(RosterAssignment::getEmployeeId,
                Collectors.collectingAndThen(
                        Collectors.mapping(a -> shiftsById.get(a.getShiftId()).getDayOfWeek(), Collectors.toSet()),
                        Set::size)));
    }

    public static class PayrollRow {
        private int days;
        private final String name, hours, overtime, holidayPay, pay, epf, socso, eis, netPay;

        public PayrollRow(String name, String hours, String overtime, String holidayPay, String pay,
                           String epf, String socso, String eis, String netPay) {
            this.name = name;
            this.hours = hours;
            this.overtime = overtime;
            this.holidayPay = holidayPay;
            this.pay = pay;
            this.epf = epf;
            this.socso = socso;
            this.eis = eis;
            this.netPay = netPay;
        }

        public String getName() { return name; }
        public String getDays() { return String.valueOf(days); }
        void setDays(int days) { this.days = days; }
        public String getHours() { return hours; }
        public String getOvertime() { return overtime; }
        public String getHolidayPay() { return holidayPay; }
        public String getPay() { return pay; }
        public String getEpf() { return epf; }
        public String getSocso() { return socso; }
        public String getEis() { return eis; }
        public String getNetPay() { return netPay; }
    }

        public static class EmployeeRow {
        private final String id, name, department, jobPosition, type, rate, maxHours, bankAccount,
                icNumber, epfNumber, socsoNumber, eisNumber, dateJoined, status, loginName;

        public EmployeeRow(String id, String name, String department, String jobPosition, String type,
                            String rate, String maxHours, String bankAccount,
                            String icNumber, String epfNumber, String socsoNumber,
                            String eisNumber, String dateJoined, String status, String loginName) {
            this.id = id;
            this.name = name;
            this.department = department;
            this.jobPosition = jobPosition;
            this.type = type;
            this.rate = rate;
            this.maxHours = maxHours;
            this.bankAccount = bankAccount;
            this.icNumber = icNumber;
            this.epfNumber = epfNumber;
            this.socsoNumber = socsoNumber;
            this.eisNumber = eisNumber;
            this.dateJoined = dateJoined;
            this.status = status;
            this.loginName = loginName;
        }

        public String getId() { return id; }
        public String getName() { return name; }
        public String getDepartment() { return department; }
        public String getJobPosition() { return jobPosition; }
        public String getType() { return type; }
        public String getRate() { return rate; }
        public String getMaxHours() { return maxHours; }
        public String getBankAccount() { return bankAccount; }
        public String getIcNumber() { return icNumber; }
        public String getEpfNumber() { return epfNumber; }
        public String getSocsoNumber() { return socsoNumber; }
        public String getEisNumber() { return eisNumber; }
        public String getDateJoined() { return dateJoined; }
        public String getStatus() { return status; }
        public String getLoginName() { return loginName; }
    }
}