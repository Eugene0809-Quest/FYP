package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.EmployeeDao;
import com.questiu.scheduler.dao.JobPositionDao;
import com.questiu.scheduler.dao.RoleDao;
import com.questiu.scheduler.model.Company;
import com.questiu.scheduler.model.Employee;
import com.questiu.scheduler.model.Role;
import com.questiu.scheduler.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The screen a STAFF login lands on (FYP2, lecturer feedback: "login then
 * lead to staff or admin"). A staff member sees only their own record - none
 * of the admin tabs (roster generation, all employees, public holidays).
 *
 * Tabs: "My Profile", "My Schedule" (own shifts from published rosters) and
 * "My Leave" (request leave, see its status).
 */
public class StaffHomeView {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static BorderPane build(User user, Company company, Runnable onLogout) {
        Label companyLabel = new Label(company != null ? company.getCompanyName() : "SmartShift");
        companyLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label sessionLabel = new Label("Logged in as: " + user.getFullName() + " (" + user.getRole() + ")");
        Button logoutButton = new Button("Log Out");
        logoutButton.setOnAction(e -> onLogout.run());
        Button changePasswordButton = new Button("Change Password");
        changePasswordButton.setOnAction(e ->
                ChangePasswordDialog.show(changePasswordButton.getScene().getWindow(), user));

        HBox topBar = new HBox(15, companyLabel, spacer, sessionLabel, changePasswordButton, logoutButton);
        topBar.setPadding(new Insets(10, 20, 10, 20));
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("topbar");

        TabPane tabs = new TabPane();
        Tab profileTab = new Tab("My Profile", buildProfile(user));
        profileTab.setClosable(false);
        tabs.getTabs().add(profileTab);
        Tab scheduleTab = new Tab("My Schedule", MyScheduleView.build(user));
        scheduleTab.setClosable(false);
        tabs.getTabs().add(scheduleTab);
        // Reload on opening, so new rosters and leave requests show without logging in again.
        scheduleTab.setOnSelectionChanged(e -> {
            if (scheduleTab.isSelected()) scheduleTab.setContent(MyScheduleView.build(user));
        });
        Tab leaveTab = new Tab("My Leave", StaffLeavePane.build(user));
        leaveTab.setClosable(false);
        tabs.getTabs().add(leaveTab);

        BorderPane root = new BorderPane();
        root.setTop(topBar);
        root.setCenter(tabs);
        return root;
    }

    private static Node buildProfile(User user) {
        if (user.getEmployeeId() == null) {
            return message("This login is not linked to an employee record. Please ask an administrator.");
        }
        try {
            Employee e = new EmployeeDao().findById(user.getEmployeeId());
            if (e == null) {
                return message("Your employee record could not be found. Please ask an administrator.");
            }
            Map<Integer, String> roleNames = new RoleDao().findAll().stream()
                    .collect(Collectors.toMap(Role::getRoleId, Role::getRoleName));
            String position = e.getJobPositionId() == null ? null
                    : new JobPositionDao().findNamesById().get(e.getJobPositionId());
            return profile(e, roleNames.get(e.getRoleId()), position);
        } catch (Exception ex) {
            return message("Could not load your profile: " + ex.getMessage());
        }
    }

    private static Node message(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        VBox box = new VBox(label);
        box.setPadding(new Insets(20));
        return box;
    }

    private static Node profile(Employee e, String department, String position) {
        Label name = new Label(e.getFullName());
        name.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        VBox header = new VBox(3, name, new Label(shown(position) + "  -  " + shown(department)));
        header.setPadding(new Insets(14));
        header.setStyle("-fx-background-color: #e4e4e7;");

        GridPane personal = fields("Full name", e.getFullName(), "Department", department,
                "Job position", position,
                "Date joined", e.getDateJoined() == null ? null : DMY.format(e.getDateJoined()));
        GridPane work = fields(
                "Employment type", e.getEmploymentType().name().equals("FULL_TIME") ? "Full-time" : "Part-time",
                "Hourly rate", "RM " + e.getHourlyRate().toPlainString(),
                "Maximum hours", e.getMaxWeeklyHours().stripTrailingZeros().toPlainString() + " per week");
        VBox left = card("PERSONAL", personal);
        VBox right = card("EMPLOYMENT", work);
        left.setPrefWidth(400);
        right.setPrefWidth(400);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);

        String[] labels = {"IC number", "EPF number", "SOCSO number", "EIS number", "Bank account"};
        String[] values = {e.getIcNumber(), e.getEpfNumber(), e.getSocsoNumber(), e.getEisNumber(),
                e.getBankAccountNumber()};
        GridPane numbers = new GridPane();
        numbers.setHgap(16);
        numbers.setVgap(8);
        Label[] shownValues = new Label[labels.length];
        for (int i = 0; i < labels.length; i++) {
            shownValues[i] = bold(MaskedText.mask(values[i]));
            numbers.addRow(i, caption(labels[i]), shownValues[i]);
        }
        Button toggle = new Button("Show numbers");
        boolean[] visible = {false};
        toggle.setOnAction(event -> {
            visible[0] = !visible[0];
            for (int i = 0; i < values.length; i++) {
                shownValues[i].setText(visible[0] ? shown(values[i]) : MaskedText.mask(values[i]));
            }
            toggle.setText(visible[0] ? "Hide numbers" : "Show numbers");
        });
        VBox identity = card("IDENTITY AND BANK", numbers);
        identity.getChildren().add(toggle);

        VBox box = new VBox(12, header, new HBox(12, left, right), identity);
        box.setPadding(new Insets(16));
        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private static GridPane fields(String... pairs) {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(8);
        for (int i = 0; i < pairs.length; i += 2) {
            grid.addRow(i / 2, caption(pairs[i]), bold(shown(pairs[i + 1])));
        }
        return grid;
    }

    private static VBox card(String title, Node content) {
        Label heading = new Label(title);
        heading.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #52525b;");
        VBox card = new VBox(9, heading, content);
        card.setPadding(new Insets(14));
        card.setStyle("-fx-background-color: white; -fx-border-color: #e4e4e7;");
        return card;
    }

    private static Label caption(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-text-fill: #71717a;");
        label.setMinWidth(115);
        return label;
    }

    private static Label bold(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold;");
        return label;
    }

    private static String shown(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
