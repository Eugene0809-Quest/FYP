package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.LeaveRequestDao;
import com.questiu.scheduler.dao.PublicHolidayDao;
import com.questiu.scheduler.dao.ScheduleViewDao;
import com.questiu.scheduler.dao.ScheduleViewDao.ShiftRow;
import com.questiu.scheduler.model.LeaveRequest;
import com.questiu.scheduler.model.LeaveStatus;
import com.questiu.scheduler.model.PublicHoliday;
import com.questiu.scheduler.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The staff "My Schedule" tab (FYP2): a month calendar of the logged-in
 * employee's own shifts from PUBLISHED schedules, with today, the next shift,
 * public holidays and leave marked. Drafts are never shown.
 */
public class MyScheduleView {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter LONG_DATE =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_DATE =
            DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    public static Node build(User user) {
        if (user.getEmployeeId() == null) {
            return messageOnly("This login is not linked to an employee record. Please ask an administrator.");
        }
        try {
            ScheduleViewDao scheduleDao = new ScheduleViewDao();
            Map<LocalDate, String> holidays = new HashMap<>();
            for (PublicHoliday h : new PublicHolidayDao().findAll()) {
                holidays.put(h.getDate(), h.getDescription());
            }
            MyScheduleData data = new MyScheduleData(
                    scheduleDao.findPublishedShifts(user.getEmployeeId()),
                    scheduleDao.findPublishedWeeks(),
                    holidays,
                    new LeaveRequestDao().findByEmployee(user.getEmployeeId()));
            return screen(data, LocalDateTime.now());
        } catch (Exception ex) {
            return messageOnly("Could not load your schedule: " + ex.getMessage());
        }
    }

    private static Node messageOnly(String text) {
        Label message = new Label(text);
        message.setWrapText(true);
        VBox box = new VBox(message);
        box.setPadding(new Insets(20));
        return box;
    }

    /** The whole tab for the given data and moment (separate from build so it can be previewed). */
    static Node screen(MyScheduleData data, LocalDateTime now) {
        LocalDate today = now.toLocalDate();

        VBox banner = nextShiftCard(data, now);

        Label monthLabel = new Label();
        monthLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        Button previous = new Button("<");
        Button thisMonth = new Button("Today");
        Button next = new Button(">");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox monthBar = new HBox(8, monthLabel, spacer, previous, thisMonth, next);
        monthBar.setAlignment(Pos.CENTER_LEFT);

        GridPane grid = new GridPane();
        grid.setHgap(4);
        grid.setVgap(4);
        for (int i = 0; i < 7; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / 7);
            grid.getColumnConstraints().add(column);
        }

        Label detail = new Label();
        detail.setWrapText(true);
        Label key = new Label("Dark = you work.  Thick border = today.  Grey = approved leave.  "
                + "Faded date = roster not published yet.  Click a day for details.");
        key.setWrapText(true);
        key.getStyleClass().add("status-label");

        YearMonth[] shown = {YearMonth.from(today)};
        Runnable draw = () -> {
            monthLabel.setText(MONTH.format(shown[0]));
            grid.getChildren().clear();
            String[] names = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
            for (int i = 0; i < 7; i++) {
                grid.add(new Label(names[i]), i, 0);
            }
            List<LocalDate> days = MyScheduleData.monthGrid(shown[0]);
            for (int i = 0; i < days.size(); i++) {
                LocalDate day = days.get(i);
                Node cell = cell(data, day, today, shown[0]);
                cell.setOnMouseClicked(e -> detail.setText(dayText(data, day)));
                grid.add(cell, i % 7, i / 7 + 1);
            }
        };
        previous.setOnAction(e -> { shown[0] = shown[0].minusMonths(1); draw.run(); });
        next.setOnAction(e -> { shown[0] = shown[0].plusMonths(1); draw.run(); });
        thisMonth.setOnAction(e -> {
            shown[0] = YearMonth.from(today);
            detail.setText(dayText(data, today));
            draw.run();
        });
        detail.setText(dayText(data, today));
        draw.run();

        VBox coming = new VBox(6);
        Label comingTitle = new Label("Coming up");
        comingTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        coming.getChildren().add(comingTitle);
        List<ShiftRow> upcoming = data.upcoming(now, 5);
        if (upcoming.isEmpty()) {
            coming.getChildren().add(new Label("No upcoming shifts in the published rosters."));
        }
        for (ShiftRow s : upcoming) {
            Label when = new Label(MyScheduleData.relative(s.getDate(), today));
            when.setMinWidth(100);
            when.setStyle("-fx-font-weight: bold;");
            Label date = new Label(SHORT_DATE.format(s.getDate()));
            date.setMinWidth(90);
            coming.getChildren().add(new HBox(10, when, date,
                    new Label(times(s) + "  " + s.getDepartment())));
        }

        VBox box = new VBox(10, banner, monthBar, grid, detail, key, card(coming));
        box.setPadding(new Insets(16));
        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private static VBox card(VBox content) {
        content.setPadding(new Insets(12));
        content.setStyle("-fx-background-color: white; -fx-border-color: #e4e4e7;");
        return content;
    }

    private static Node cell(MyScheduleData data, LocalDate day, LocalDate today, YearMonth month) {
        List<ShiftRow> shifts = data.shiftsOn(day);
        LeaveRequest leave = data.leaveOn(day);
        boolean onLeave = data.isOnApprovedLeave(day);
        boolean works = !shifts.isEmpty() && !onLeave;

        String background = works ? "#27272a" : onLeave ? "#d4d4d8" : "white";
        String ink = works ? "white" : "#27272a";
        String faded = works ? "white" : data.isPublished(day) ? "#27272a" : "#a1a1aa";

        VBox cell = new VBox(1);
        cell.setPadding(new Insets(3, 5, 3, 5));
        cell.setMinHeight(54);
        cell.setStyle("-fx-background-color: " + background + "; -fx-border-color: "
                + (day.equals(today) ? "#000000; -fx-border-width: 3;" : "#e4e4e7; -fx-border-width: 1;")
                + " -fx-cursor: hand;");
        if (!YearMonth.from(day).equals(month)) cell.setOpacity(0.45);

        String tag = day.equals(today) ? " TODAY"
                : works && day.equals(today.plusDays(1)) ? " TMR" : "";
        cell.getChildren().add(text(day.getDayOfMonth() + tag, faded, true));
        if (works) {
            for (ShiftRow s : shifts) cell.getChildren().add(text(times(s), ink, false));
        }
        if (leave != null) {
            cell.getChildren().add(text(leave.getStatus() == LeaveStatus.APPROVED
                    ? "Leave" : "Leave?", ink, false));
        }
        if (data.holidayOn(day) != null) cell.getChildren().add(text("Holiday", ink, false));
        return cell;
    }

    private static Label text(String value, String colour, boolean bold) {
        Label label = new Label(value);
        label.setStyle("-fx-font-size: 11px; -fx-text-fill: " + colour + ";"
                + (bold ? " -fx-font-weight: bold;" : ""));
        return label;
    }

    private static String times(ShiftRow s) {
        return HM.format(s.getStartTime()) + "-" + HM.format(s.getEndTime());
    }

    /** The large card at the top: when the employee next works. */
    private static VBox nextShiftCard(MyScheduleData data, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        Label caption = new Label("NEXT WORKING DAY");
        caption.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #52525b;");
        Label todayLabel = new Label("Today is " + LONG_DATE.format(today));
        todayLabel.setStyle("-fx-font-weight: bold;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(8, caption, spacer, todayLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(3, header);
        card.setPadding(new Insets(10, 14, 12, 14));
        card.setStyle("-fx-background-color: #e4e4e7;");

        List<ShiftRow> next = data.nextWorkingDay(now);
        if (next.isEmpty()) {
            card.getChildren().add(new Label("No upcoming shifts in the published rosters yet."));
            return card;
        }
        LocalDate date = next.get(0).getDate();
        Label day = new Label(MyScheduleData.relative(date, today) + "  -  " + LONG_DATE.format(date));
        day.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        Label time = new Label(next.stream().map(MyScheduleView::times)
                .collect(Collectors.joining("   and   ")));
        time.setStyle("-fx-font-size: 30px; -fx-font-weight: bold;");
        Label department = new Label(next.stream().map(ShiftRow::getDepartment).distinct()
                .collect(Collectors.joining(", ")));
        card.getChildren().addAll(day, time, department);
        return card;
    }

    static String dayText(MyScheduleData data, LocalDate day) {
        List<String> parts = new ArrayList<>();
        List<ShiftRow> shifts = data.shiftsOn(day);
        LeaveRequest leave = data.leaveOn(day);
        if (!shifts.isEmpty()) {
            parts.add("Shift " + shifts.stream().map(s -> times(s) + " (" + s.getDepartment() + ")")
                    .collect(Collectors.joining(", ")));
        } else {
            parts.add(data.isPublished(day) ? "No shift" : "Roster not published yet");
        }
        if (leave != null) {
            parts.add(leave.getLeaveType().label()
                    + (leave.getStatus() == LeaveStatus.APPROVED ? " approved" : " waiting for approval"));
            if (!shifts.isEmpty() && leave.getStatus() == LeaveStatus.APPROVED) {
                parts.add("this shift is still on the published roster, please check with your manager");
            }
        }
        if (data.holidayOn(day) != null) parts.add("Public holiday: " + data.holidayOn(day));
        return SHORT_DATE.format(day) + ": " + String.join(". ", parts) + ".";
    }
}
