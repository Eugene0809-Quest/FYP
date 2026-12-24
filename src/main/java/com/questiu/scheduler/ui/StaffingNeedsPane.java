package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.EmployeeDao;
import com.questiu.scheduler.dao.RoleDao;
import com.questiu.scheduler.dao.ShiftDao;
import com.questiu.scheduler.model.Employee;
import com.questiu.scheduler.model.Role;
import com.questiu.scheduler.model.Shift;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Admin page: how many people each shift of the weekly pattern needs (FYP2). */
public final class StaffingNeedsPane {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] DAYS =
            {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};

    private StaffingNeedsPane() {}

    /** @param onSaved run after new numbers are saved, so other screens drop the old ones */
    public static Node build(Runnable onSaved) {
        try {
            StaffingPlan plan = new StaffingPlan(new ShiftDao().findAll());
            Map<Integer, String> departments = new LinkedHashMap<>();
            for (Role r : new RoleDao().findAll()) departments.put(r.getRoleId(), r.getRoleName());
            Map<Integer, Integer> activeStaff = new HashMap<>();
            int staffCount = 0;
            for (Employee e : new EmployeeDao().findAllActive()) {
                activeStaff.merge(e.getRoleId(), 1, Integer::sum);
                staffCount++;
            }
            return page(plan, departments, activeStaff, staffCount, onSaved);
        } catch (Exception ex) {
            VBox box = new VBox(new Label("Could not load the staffing numbers: " + ex.getMessage()));
            box.setPadding(new Insets(20));
            return box;
        }
    }

    private static Node page(StaffingPlan plan, Map<Integer, String> departments,
                             Map<Integer, Integer> activeStaff, int staffCount, Runnable onSaved) {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(7);
        grid.setPadding(new Insets(14));
        grid.setStyle("-fx-background-color: white; -fx-border-color: #e4e4e7;");

        Label placesTotal = new Label();
        placesTotal.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        Label average = new Label();
        Label warning = new Label();
        warning.setWrapText(true);
        warning.setStyle("-fx-font-weight: bold;");
        Label message = new Label();
        message.setWrapText(true);
        Button save = new Button("Save changes");
        save.getStyleClass().add("primary-button");
        Button undo = new Button("Undo changes");
        Button copy = new Button("Copy Monday to all days");

        Map<Integer, Spinner<Integer>> spinners = new HashMap<>();
        Label[] dayTotals = new Label[7];
        Runnable refresh = () -> {
            for (int day = 1; day <= 7; day++) dayTotals[day - 1].setText(String.valueOf(plan.placesOn(day)));
            placesTotal.setText(plan.totalPlaces() + " shift places  =  "
                    + number(plan.totalHours()) + " work hours");
            average.setText(staffCount == 0 ? "No active staff."
                    : staffCount + " active staff  -  about "
                    + number(plan.totalHours() / staffCount) + " hours each on average");
            List<String> warnings = plan.warnings(departments, activeStaff);
            warning.setText(String.join("\n", warnings));
            warning.setVisible(!warnings.isEmpty());
            warning.setManaged(!warnings.isEmpty());
            boolean unchanged = plan.changes().isEmpty();
            save.setDisable(unchanged);
            undo.setDisable(unchanged);
            if (!unchanged) message.setText("You have changes that are not saved.");
            else if (message.getText().startsWith("You have")) message.setText("");
        };
        Runnable showValues = () -> {
            spinners.forEach((id, spinner) -> spinner.getValueFactory().setValue(plan.get(id)));
            refresh.run();
        };

        List<StaffingPlan.Slot> slots = plan.slots();
        List<Integer> roleIds = new ArrayList<>(departments.keySet());
        // Front-of-House is listed before Kitchen, as on the roster.
        roleIds.sort((a, b) -> departments.get(a).compareTo(departments.get(b)));
        grid.add(caption("Day"), 0, 1);
        int column = 1;
        for (StaffingPlan.Slot slot : slots) {
            Label time = bold(HM.format(slot.start()) + " - " + HM.format(slot.end()));
            grid.add(time, column, 0, roleIds.size(), 1);
            for (int roleId : roleIds) grid.add(caption(departments.get(roleId)), column++, 1);
        }
        int placesColumn = column;
        grid.add(caption("Places"), placesColumn, 1);

        for (int day = 1; day <= 7; day++) {
            grid.add(bold(DAYS[day - 1]), 0, day + 1);
            int c = 1;
            for (StaffingPlan.Slot slot : slots) {
                for (int roleId : roleIds) {
                    Shift shift = plan.shiftAt(day, slot, roleId);
                    if (shift == null) {
                        grid.add(new Label("-"), c++, day + 1);
                        continue;
                    }
                    Spinner<Integer> spinner = spinner(plan.get(shift.getShiftId()));
                    spinner.valueProperty().addListener((obs, old, value) -> {
                        if (value != null && value >= StaffingPlan.MIN && value <= StaffingPlan.MAX) {
                            plan.set(shift.getShiftId(), value);
                            refresh.run();
                        }
                    });
                    spinners.put(shift.getShiftId(), spinner);
                    grid.add(spinner, c++, day + 1);
                }
            }
            dayTotals[day - 1] = bold("");
            grid.add(dayTotals[day - 1], placesColumn, day + 1);
        }

        undo.setOnAction(e -> {
            plan.undo();
            message.setText("");
            showValues.run();
        });
        copy.setOnAction(e -> {
            plan.copyMondayToAll();
            showValues.run();
        });
        save.setOnAction(e -> {
            try {
                new ShiftDao().updateRequiredStaff(plan.changes());
                plan.markSaved();
                message.setText("Saved. Rosters generated from now on use these numbers.");
                refresh.run();
                onSaved.run();
            } catch (Exception ex) {
                message.setText("Could not save: " + ex.getMessage());
            }
        });

        Label heading = new Label("Staffing Needs");
        heading.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        Label help = new Label("How many people each shift needs (" + StaffingPlan.MIN + " to "
                + StaffingPlan.MAX + "). This is the pattern used for every week you generate.");
        help.setWrapText(true);
        Label summaryTitle = caption("WEEKLY SUMMARY");
        VBox summary = new VBox(3, summaryTitle, placesTotal, average, warning);
        summary.setPadding(new Insets(12, 14, 12, 14));
        summary.setStyle("-fx-background-color: #e4e4e7;");
        VBox box = new VBox(12, heading, help, grid, summary, new HBox(10, save, undo, copy), message);
        box.setPadding(new Insets(18));
        refresh.run();
        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        return scroll;
    }

    /** A number box that only lets whole numbers from 1 to 30 be typed. */
    private static Spinner<Integer> spinner(int value) {
        SpinnerValueFactory.IntegerSpinnerValueFactory factory =
                new SpinnerValueFactory.IntegerSpinnerValueFactory(
                        StaffingPlan.MIN, StaffingPlan.MAX, value);
        Spinner<Integer> spinner = new Spinner<>(factory);
        spinner.setPrefWidth(92);
        spinner.setEditable(true);
        spinner.getEditor().setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("|[1-9]|[12][0-9]|30") ? change : null));
        factory.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(Integer number) {
                return number == null ? "" : number.toString();
            }

            @Override
            public Integer fromString(String text) {
                Integer parsed = StaffingPlan.parse(text);
                return parsed != null ? parsed : factory.getValue();
            }
        });
        // Take typed numbers straight away, so Save never misses one.
        spinner.getEditor().textProperty().addListener((obs, old, text) -> {
            Integer parsed = StaffingPlan.parse(text);
            if (parsed != null) factory.setValue(parsed);
        });
        spinner.focusedProperty().addListener((obs, old, focused) -> {
            if (!focused) spinner.getEditor().setText(String.valueOf(factory.getValue()));
        });
        return spinner;
    }

    private static String number(double value) {
        double rounded = Math.round(value * 10) / 10.0;
        return rounded == Math.floor(rounded) ? String.valueOf((long) rounded) : String.valueOf(rounded);
    }

    private static Label bold(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold;");
        return label;
    }

    private static Label caption(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 11px; -fx-text-fill: #52525b;");
        return label;
    }
}
