package com.questiu.scheduler.ui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The administrator's first screen: what needs attention this week, at a glance.
 * Grey-and-white, no extra libraries (bars are plain styled regions).
 *
 * Data comes from a Loader (DashboardDao in the real app) and is fetched on a
 * background thread, so the window never freezes. Nothing here writes data;
 * the buttons only move to other screens through the Actions callbacks.
 */
public final class DashboardPane extends ScrollPane {

    /** Supplies the data for one week. */
    public interface Loader {
        DashboardData load(LocalDate weekStart, LocalDate today) throws Exception;
    }

    /** What the Dashboard buttons do in the rest of the app. */
    public interface Actions {
        /** Open the Roster & Payroll screen with this week selected (does not generate by itself). */
        void generate(LocalDate weekStart);
        void openLeave();
        void openSavedSchedules();
    }

    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH);

    private final Loader loader;
    private final Actions actions;
    private final String userName;
    private final String hoursText;
    private final LocalDate today;
    private LocalDate week;
    private int requestId = 0;
    private boolean showPay = true;
    private boolean manageTime = true;
    private final Button generate = new Button("Generate roster");

    private final Label weekLabel = new Label();
    private final Label crumb = new Label();
    private final VBox body = new VBox(16);

    public DashboardPane(String userName, String hoursText, Loader loader, Actions actions) {
        this(userName, hoursText, loader, actions, LocalDate.now());
    }

    /** Same, with a fixed "today" (used for tests and screenshots). */
    public DashboardPane(String userName, String hoursText, Loader loader, Actions actions, LocalDate today) {
        this.userName = userName;
        this.hoursText = hoursText;
        this.loader = loader;
        this.actions = actions;
        this.today = today;
        this.week = DashboardData.nextMonday(today);

        getStyleClass().add("dash-scroll");
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);

        Label title = new Label("Dashboard");
        title.getStyleClass().add("page-title");
        crumb.getStyleClass().add("page-crumb");

        Button prev = new Button("\u2039");
        prev.getStyleClass().add("nav-arrow");
        prev.setOnAction(e -> goTo(week.minusWeeks(1)));
        Button next = new Button("\u203A");
        next.getStyleClass().add("nav-arrow");
        next.setOnAction(e -> goTo(week.plusWeeks(1)));
        weekLabel.getStyleClass().add("week-label");
        Button nextWeek = new Button("Next Week");
        nextWeek.setOnAction(e -> goTo(week.plusWeeks(1)));
        HBox navigator = new HBox(6, prev, weekLabel, next, nextWeek);
        navigator.setAlignment(Pos.CENTER);
        navigator.getStyleClass().add("week-nav");

        generate.getStyleClass().add("primary-button");
        generate.setTooltip(new Tooltip("Opens the Roster screen for this week. Nothing is saved until you click Save."));
        generate.setOnAction(e -> actions.generate(week));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(14, title, crumb, spacer, navigator, generate);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox root = new VBox(18, header, body);
        root.setPadding(new Insets(22, 26, 26, 26));
        root.getStyleClass().add("dash-root");
        setContent(root);

        updateWeekLabels();
        refresh();
    }

    /** Hides pay from the manager, and roster and leave work from HR. */
    void limitTo(boolean showPay, boolean manageTime) {
        this.showPay = showPay;
        this.manageTime = manageTime;
        generate.setVisible(manageTime);
        generate.setManaged(manageTime);
    }

    private void goTo(LocalDate newWeek) {
        week = newWeek;
        updateWeekLabels();
        refresh();
    }

    private void updateWeekLabels() {
        weekLabel.setText(DashboardData.formatWeek(week));
        crumb.setText("Week starting " + week.format(LONG_DATE));
    }

    /** Reloads the data for the chosen week on a background thread. */
    public void refresh() {
        int id = ++requestId;
        body.getChildren().setAll(note("Loading\u2026"));
        Thread worker = new Thread(() -> {
            try {
                DashboardData data = loader.load(week, today);
                Platform.runLater(() -> { if (id == requestId) render(data); });
            } catch (Throwable ex) {
                String message = ex.getMessage() == null ? ex.toString() : ex.getMessage();
                Platform.runLater(() -> {
                    if (id == requestId) body.getChildren().setAll(note("Could not load the dashboard: " + message));
                });
            }
        });
        worker.setDaemon(true);
        worker.start();
    }

    // ---------------------------------------------------------------
    // Rendering
    // ---------------------------------------------------------------

    private void render(DashboardData d) {
        body.getChildren().setAll(greetingRow(d), cards(d), chartsRow(d));
        if (manageTime && !d.pendingLeave.isEmpty()) body.getChildren().add(pendingPanel(d));
    }

    private Node greetingRow(DashboardData d) {
        Label hello = new Label(DashboardData.greeting(LocalTime.now()) + ", " + userName);
        hello.getStyleClass().add("hello");
        String sub = "Today: " + d.today.format(LONG_DATE) + (hoursText == null ? "" : " \u00b7 " + hoursText);
        Label subLabel = new Label(sub);
        subLabel.getStyleClass().add("page-crumb");
        VBox left = new VBox(2, hello, subLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(12, left, spacer);
        row.setAlignment(Pos.CENTER_LEFT);

        DashboardData.Holiday h = d.nextHoliday;
        if (h != null) {
            long days = DashboardData.daysAway(d.today, h.date);
            String when = days == 0 ? "today" : days == 1 ? "tomorrow" : days + " days away";
            Label banner = new Label("Next holiday: " + h.description + " (" + h.date.format(SHORT_DATE)
                    + ") \u00b7 " + when + (showPay ? " \u00b7 2\u00d7 pay" : ""));
            banner.getStyleClass().add("banner");
            row.getChildren().add(banner);
        }
        return row;
    }

    private Node cards(DashboardData d) {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(50);
            grid.getColumnConstraints().add(cc);
        }
        List<Node> shown = new ArrayList<>();
        shown.add(coverageCard(d));
        if (showPay) shown.add(costCard(d));
        shown.add(staffCard(d));
        if (manageTime) shown.add(leaveCard(d));
        for (int i = 0; i < shown.size(); i++) grid.add(shown.get(i), i % 2, i / 2);
        return grid;
    }

    private Node coverageCard(DashboardData d) {
        if (!d.hasRoster()) {
            return card("Roster coverage", "\u2014", "No roster saved for this week yet",
                    chip(manageTime ? "Click Generate roster to create one" : "Waiting for the manager", "chip-muted"));
        }
        int pct = DashboardData.coveragePercent(d.positionsFilled, d.positionsTotal);
        Label compliance;
        if (d.hardViolations == null) {
            compliance = chip("Compliance report not saved", "chip-muted");
        } else if (d.hardViolations == 0) {
            compliance = chip("\u2713 0 hard-rule violations", "chip-ok");
        } else {
            compliance = chip("! " + d.hardViolations + " hard-rule violation(s)", "chip-warn");
        }
        Label state = d.isPublished()
                ? chip("\u2713 Published to staff", "chip-ok")
                : chip("! Saved, not published yet", "chip-warn");
        return card("Roster coverage", pct + "%",
                d.positionsFilled + " of " + d.positionsTotal + " positions filled", compliance, state);
    }

    private Node costCard(DashboardData d) {
        if (d.costs == null) {
            return card("Estimated employer cost", "\u2014", "Save a roster to see its payroll here",
                    chip("Wages plus employer EPF, SOCSO and EIS", "chip-muted"));
        }
        Label detail = d.costs.holidayPay > 0
                ? chip("Includes " + DashboardData.money(d.costs.holidayPay) + " holiday pay (2\u00d7)", "chip-muted")
                : chip("Wages plus employer EPF, SOCSO and EIS", "chip-muted");
        return card("Estimated employer cost", DashboardData.money(d.costs.employerTotal),
                "Net payroll: " + DashboardData.money(d.costs.net), detail);
    }

    private Node staffCard(DashboardData d) {
        StringBuilder sub = new StringBuilder();
        for (Map.Entry<String, Integer> e : DashboardData.headcountByDepartment(d.staff).entrySet()) {
            if (sub.length() > 0) sub.append(" \u00b7 ");
            sub.append(e.getKey()).append(": ").append(e.getValue());
        }
        int missing = DashboardData.withoutAvailability(d.staff);
        Label status = missing == 0
                ? chip("\u2713 All have availability set", "chip-ok")
                : chip("! " + missing + " without availability (cannot be scheduled)", "chip-warn");
        return card("Active staff", String.valueOf(d.staff.size()), sub.toString(), status);
    }

    private Node leaveCard(DashboardData d) {
        int n = d.pendingLeave.size();
        Label status = n > 0 ? chip("! Action needed", "chip-warn") : chip("\u2713 Nothing waiting", "chip-ok");
        return card("Pending leave", String.valueOf(n), "leave requests awaiting decision", status);
    }

    private Node chartsRow(DashboardData d) {
        Node hours = hoursPanel(d);
        if (!showPay) {
            HBox alone = new HBox(hours);
            HBox.setHgrow(hours, Priority.ALWAYS);
            return alone;
        }
        Node cost = costPanel(d);
        HBox row = new HBox(14, hours, cost);
        HBox.setHgrow(hours, Priority.ALWAYS);
        HBox.setHgrow(cost, Priority.ALWAYS);
        ((Region) hours).setPrefWidth(560);
        ((Region) cost).setPrefWidth(360);
        ((Region) hours).setMinWidth(0);
        ((Region) cost).setMinWidth(0);
        return row;
    }

    // ---- weekly hours per employee ----

    private Node hoursPanel(DashboardData d) {
        VBox panel = panel();
        Label title = new Label("Weekly hours per employee");
        title.getStyleClass().add("panel-title");
        HBox titleRow = new HBox(10, title);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        panel.getChildren().add(titleRow);

        if (!d.hasRoster()) {
            panel.getChildren().add(note("Save a roster for this week to see everyone's hours."));
            return panel;
        }

        double spread = DashboardData.fairnessSpread(d.staff);
        Label spreadChip = chip("Hours spread: " + hoursText(spread), "chip-muted");
        spreadChip.setTooltip(new Tooltip("Most hours minus fewest hours inside each department, added together.\n"
                + "People with no availability are left out. Lower means a more even roster."));
        titleRow.getChildren().add(spreadChip);

        List<String> departments = new ArrayList<>(DashboardData.headcountByDepartment(d.staff).keySet());
        double scale = 45;
        for (DashboardData.StaffMember s : d.staff) scale = Math.max(scale, Math.max(s.weeklyCap, s.hours));
        final double axis = scale;

        ToggleGroup filter = new ToggleGroup();
        HBox filterRow = new HBox(4);
        ToggleButton all = segButton("All", filter);
        all.setUserData(null);
        filterRow.getChildren().add(all);
        for (String dept : departments) {
            ToggleButton b = segButton(dept, filter);
            b.setUserData(dept);
            filterRow.getChildren().add(b);
        }
        all.setSelected(true);
        filter.selectedToggleProperty().addListener((obs, o, n) -> { if (n == null && o != null) o.setSelected(true); });

        VBox rows = new VBox(9);
        Runnable draw = () -> {
            Object chosen = filter.getSelectedToggle() == null ? null : filter.getSelectedToggle().getUserData();
            rows.getChildren().clear();
            for (DashboardData.StaffMember s : d.staff) {
                if (chosen != null && !chosen.equals(s.department)) continue;
                rows.getChildren().add(hoursRow(s, departments.indexOf(s.department), axis));
            }
        };
        filter.selectedToggleProperty().addListener((obs, o, n) -> draw.run());
        draw.run();

        HBox legend = new HBox(14);
        legend.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < departments.size(); i++) {
            Region swatch = new Region();
            swatch.getStyleClass().addAll("swatch", "bar-d" + Math.min(i, 2));
            Label name = new Label(departments.get(i));
            name.getStyleClass().add("legend-text");
            legend.getChildren().addAll(swatch, name);
        }
        Region capMark = new Region();
        capMark.getStyleClass().add("swatch-cap");
        Label capText = new Label("weekly hour cap");
        capText.getStyleClass().add("legend-text");
        legend.getChildren().addAll(capMark, capText);

        panel.getChildren().addAll(filterRow, rows, legend);
        return panel;
    }

    private Node hoursRow(DashboardData.StaffMember s, int departmentIndex, double axis) {
        Label name = new Label(s.name + (s.hasAvailability ? "" : "  (no availability)"));
        name.getStyleClass().add("bar-name");
        name.setMinWidth(170);
        name.setPrefWidth(170);
        name.setMaxWidth(170);

        StackPane track = new StackPane();
        track.getStyleClass().add("bar-track");
        track.setAlignment(Pos.CENTER_LEFT);
        track.setMinHeight(14);
        track.setPrefHeight(14);
        track.setMaxHeight(14);

        Region fill = new Region();
        fill.getStyleClass().addAll("bar-fill", "bar-d" + Math.min(Math.max(departmentIndex, 0), 2));
        fill.setMinWidth(0);
        fill.maxWidthProperty().bind(track.widthProperty().multiply(Math.min(1.0, s.hours / axis)));
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);

        Region cap = new Region();
        cap.getStyleClass().add("bar-cap");
        cap.setMinWidth(2);
        cap.setMaxWidth(2);
        cap.translateXProperty().bind(track.widthProperty().multiply(Math.min(1.0, s.weeklyCap / axis)).subtract(2));
        StackPane.setAlignment(cap, Pos.CENTER_LEFT);

        track.getChildren().addAll(fill, cap);
        HBox.setHgrow(track, Priority.ALWAYS);

        Label hours = new Label(hoursText(s.hours));
        hours.getStyleClass().add("bar-value");
        hours.setMinWidth(46);
        hours.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(10, name, track, hours);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    // ---- cost split ----

    private Node costPanel(DashboardData d) {
        VBox panel = panel();
        Label title = new Label("Payroll and cost breakdown");
        title.getStyleClass().add("panel-title");
        Label sub = new Label("Weekly employer cost: wages plus employer EPF, SOCSO and EIS");
        sub.getStyleClass().add("panel-sub");
        sub.setWrapText(true);
        panel.getChildren().addAll(title, sub);

        if (d.costs == null) {
            panel.getChildren().add(note("Save a roster for this week to see its cost split."));
            return panel;
        }

        Label total = new Label(DashboardData.money(d.costs.employerTotal));
        total.getStyleClass().add("card-big");
        panel.getChildren().add(total);

        List<DashboardData.Segment> segments = DashboardData.costSegments(d.costs);
        GridPane bar = new GridPane();
        bar.getStyleClass().add("stack-bar");
        for (int i = 0; i < segments.size(); i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(Math.max(segments.get(i).share * 100.0, 0.1));
            bar.getColumnConstraints().add(cc);
            Region seg = new Region();
            seg.getStyleClass().addAll("stack-seg", "seg-" + i);
            seg.setMinHeight(18);
            seg.setPrefHeight(18);
            GridPane.setHgrow(seg, Priority.ALWAYS);
            bar.add(seg, i, 0);
        }
        panel.getChildren().add(bar);

        VBox legend = new VBox(7);
        for (int i = 0; i < segments.size(); i++) {
            DashboardData.Segment s = segments.get(i);
            Region swatch = new Region();
            swatch.getStyleClass().addAll("swatch", "seg-" + i);
            Label label = new Label(s.label);
            label.getStyleClass().add("legend-text");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label amount = new Label(DashboardData.money(s.amount));
            amount.getStyleClass().add("legend-value");
            Label pct = new Label(String.format(Locale.ENGLISH, "%.1f%%", s.share * 100));
            pct.getStyleClass().add("legend-text");
            pct.setMinWidth(48);
            pct.setAlignment(Pos.CENTER_RIGHT);
            HBox line = new HBox(8, swatch, label, spacer, amount, pct);
            line.setAlignment(Pos.CENTER_LEFT);
            legend.getChildren().add(line);
        }
        panel.getChildren().add(legend);
        return panel;
    }

    // ---- pending leave ----

    private Node pendingPanel(DashboardData d) {
        VBox panel = panel();
        Label title = new Label("Leave requests waiting for you");
        title.getStyleClass().add("panel-title");
        panel.getChildren().add(title);
        int shown = Math.min(5, d.pendingLeave.size());
        for (int i = 0; i < shown; i++) {
            DashboardData.PendingLeave l = d.pendingLeave.get(i);
            Label who = new Label(l.employeeName);
            who.getStyleClass().add("bar-name");
            Label what = new Label(l.leaveType + " \u00b7 " + l.from.format(DMY)
                    + (l.to.equals(l.from) ? "" : " \u2013 " + l.to.format(DMY))
                    + " (" + l.days + (l.days == 1 ? " day)" : " days)"));
            what.getStyleClass().add("page-crumb");
            VBox text = new VBox(1, who, what);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Button review = new Button("Review");
            review.setOnAction(e -> actions.openLeave());
            HBox row = new HBox(10, text, spacer, review);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("list-row");
            panel.getChildren().add(row);
        }
        if (d.pendingLeave.size() > shown) {
            Label more = new Label("and " + (d.pendingLeave.size() - shown) + " more on the Leave Requests screen");
            more.getStyleClass().add("page-crumb");
            panel.getChildren().add(more);
        }
        return panel;
    }

    // ---------------------------------------------------------------
    // Small builders
    // ---------------------------------------------------------------

    private static VBox card(String title, String big, String sub, Label... chips) {
        Label t = new Label(title);
        t.getStyleClass().add("card-title");
        Label b = new Label(big);
        b.getStyleClass().add("card-big");
        Label s = new Label(sub);
        s.getStyleClass().add("card-sub");
        s.setWrapText(true);
        HBox chipRow = new HBox(8, chips);
        chipRow.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(6, t, b, s, chipRow);
        card.getStyleClass().add("card");
        card.setMinWidth(0);
        return card;
    }

    private static Label chip(String text, String kind) {
        Label l = new Label(text);
        l.getStyleClass().addAll("chip", kind);
        return l;
    }

    private static VBox panel() {
        VBox p = new VBox(12);
        p.getStyleClass().add("panel");
        return p;
    }

    private static Label note(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("note-label");
        l.setWrapText(true);
        return l;
    }

    private static ToggleButton segButton(String text, ToggleGroup group) {
        ToggleButton b = new ToggleButton(text);
        b.getStyleClass().add("seg-button");
        b.setToggleGroup(group);
        return b;
    }

    private static String hoursText(double h) {
        return Math.abs(h - Math.rint(h)) < 0.05
                ? String.format(Locale.ENGLISH, "%.0f h", h)
                : String.format(Locale.ENGLISH, "%.1f h", h);
    }
}
