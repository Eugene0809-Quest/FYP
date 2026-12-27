package com.questiu.scheduler.ui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The administrator window: a grouped sidebar on the left and the selected
 * screen on the right. Replaces the old row of tabs. The screens themselves
 * are unchanged; this class only decides which one is showing.
 *
 * Two kinds of screen:
 *  - fixed: built once and kept (the roster screen keeps the roster you just generated);
 *  - fresh: rebuilt every time it is opened, so it always shows current data
 *    (Dashboard, Saved Schedules, Staffing Needs, Leave Requests).
 */
public final class AdminShell extends BorderPane {

    /** The screens reachable from the sidebar. */
    public enum Screen { DASHBOARD, ROSTER, PAYROLL, SAVED, STAFFING, HOLIDAYS, EMPLOYEES, LEAVE, FEEDBACK, WEIGHTS, ACCOUNTS }

    private final VBox nav = new VBox(2);
    private final ToggleGroup group = new ToggleGroup();
    private final Map<Screen, ToggleButton> buttons = new EnumMap<>(Screen.class);
    private final Map<Screen, Node> fixedNodes = new EnumMap<>(Screen.class);
    private final Map<Screen, Supplier<Node>> freshFactories = new EnumMap<>(Screen.class);
    private final Label leaveBadge = new Label();
    private final IntSupplier pendingLeaveCount;
    private final Label feedbackBadge = new Label();
    private IntSupplier openFeedbackCount = () -> 0;
    private boolean selecting = false;

    public AdminShell(String brand, String testDatabaseNote, String userName, String roleLabel,
                      Runnable onChangePassword, Runnable onLogout, IntSupplier pendingLeaveCount) {
        this.pendingLeaveCount = pendingLeaveCount;
        getStyleClass().add("admin-shell");

        Label brandLabel = new Label(brand);
        brandLabel.getStyleClass().add("brand-title");
        Label brandSub = new Label("SmartShift");
        brandSub.getStyleClass().add("brand-sub");
        VBox brandBox = new VBox(1, brandLabel, brandSub);
        if (testDatabaseNote != null) {
            Label badge = new Label(testDatabaseNote);
            badge.getStyleClass().add("test-db-badge");
            badge.setWrapText(true);
            brandBox.getChildren().add(badge);
            VBox.setMargin(badge, new Insets(8, 0, 0, 0));
        }
        brandBox.setPadding(new Insets(4, 6, 14, 6));

        Label userLabel = new Label(userName);
        userLabel.getStyleClass().add("user-name");
        Label roleChip = new Label(roleLabel);
        roleChip.getStyleClass().add("role-chip");
        Button passwordButton = new Button("Change Password");
        passwordButton.getStyleClass().add("side-button");
        passwordButton.setMaxWidth(Double.MAX_VALUE);
        passwordButton.setOnAction(e -> onChangePassword.run());
        Button logoutButton = new Button("Log Out");
        logoutButton.getStyleClass().add("side-button");
        logoutButton.setMaxWidth(Double.MAX_VALUE);
        logoutButton.setOnAction(e -> onLogout.run());
        HBox userRow = new HBox(8, userLabel, roleChip);
        userRow.setAlignment(Pos.CENTER_LEFT);
        VBox userBox = new VBox(8, userRow, passwordButton, logoutButton);
        userBox.getStyleClass().add("user-box");

        Region grow = new Region();
        VBox.setVgrow(grow, Priority.ALWAYS);
        VBox sidebar = new VBox(brandBox, nav, grow, userBox);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(232);
        sidebar.setMinWidth(232);
        sidebar.setMaxWidth(232);
        setLeft(sidebar);

        leaveBadge.getStyleClass().add("nav-badge");
        leaveBadge.setVisible(false);
        leaveBadge.setManaged(false);
        feedbackBadge.getStyleClass().add("nav-badge");
        feedbackBadge.setVisible(false);
        feedbackBadge.setManaged(false);

        // Never allow "nothing selected": clicking the selected item keeps it selected.
        group.selectedToggleProperty().addListener((obs, oldT, newT) -> {
            if (newT == null && oldT != null) oldT.setSelected(true);
        });
    }

    /** Adds a small grey heading such as OVERVIEW or PEOPLE above the next items. */
    public void addGroup(String title) {
        Label heading = new Label(title);
        heading.getStyleClass().add("nav-group");
        VBox.setMargin(heading, new Insets(12, 0, 4, 8));
        nav.getChildren().add(heading);
    }

    /** A screen that is built once and kept. */
    public void addScreen(Screen screen, String title, Node node) {
        fixedNodes.put(screen, node);
        addButton(screen, title);
    }

    /** A screen that is rebuilt each time it is opened. */
    public void addFreshScreen(Screen screen, String title, Supplier<Node> factory) {
        freshFactories.put(screen, factory);
        addButton(screen, title);
    }

    private void addButton(Screen screen, String title) {
        ToggleButton button = new ToggleButton();
        button.getStyleClass().add("nav-item");
        button.setToggleGroup(group);
        button.setMaxWidth(Double.MAX_VALUE);
        Label text = new Label(title);
        text.getStyleClass().add("nav-item-text");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox content = new HBox(text, spacer);
        content.setAlignment(Pos.CENTER_LEFT);
        if (screen == Screen.LEAVE) content.getChildren().add(leaveBadge);
        if (screen == Screen.FEEDBACK) content.getChildren().add(feedbackBadge);
        button.setGraphic(content);
        button.setOnAction(e -> select(screen));
        buttons.put(screen, button);
        nav.getChildren().add(button);
    }

    /** Shows a screen (and highlights its sidebar item). */
    public void select(Screen screen) {
        if (selecting) return;
        selecting = true;
        try {
            ToggleButton button = buttons.get(screen);
            if (button == null) return;
            button.setSelected(true);
            Node node = fixedNodes.get(screen);
            if (node == null) node = freshFactories.get(screen).get();
            setCenter(node);
            refreshLeaveBadge();
        } finally {
            selecting = false;
        }
    }

    /** Sets how many feedback messages are waiting for this user. */
    public void setFeedbackCounter(IntSupplier counter) {
        openFeedbackCount = counter;
    }

    /** Updates the numbers beside "Leave Requests" and "Feedback" without blocking the screen. */
    public void refreshLeaveBadge() {
        update(leaveBadge, pendingLeaveCount);
        update(feedbackBadge, openFeedbackCount);
    }

    private void update(Label badge, IntSupplier counter) {
        Thread worker = new Thread(() -> {
            int count;
            try {
                count = counter.getAsInt();
            } catch (Exception ex) {
                count = 0;
            }
            int shown = count;
            Platform.runLater(() -> {
                badge.setText(String.valueOf(shown));
                badge.setVisible(shown > 0);
                badge.setManaged(shown > 0);
            });
        });
        worker.setDaemon(true);
        worker.start();
    }
}
