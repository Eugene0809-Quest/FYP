package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.PublicHolidayDao;
import com.questiu.scheduler.model.PublicHoliday;
import com.questiu.scheduler.util.HolidayCalendar;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Public Holidays screen: a year calendar with the holidays marked. Holidays
 * apply by themselves (HolidayCalendar); an extra one announced by the
 * government can still be added, and removed again by clicking its day.
 */
public class PublicHolidayPane extends BorderPane {

    private static final int FIRST_YEAR = 2026;
    /** Last year whose moving holidays (Chinese New Year, Hari Raya and so on) are known. */
    private static final int LAST_FULL_YEAR = 2027;
    private static final String[] WEEKDAYS = {"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"};

    private final Label yearLabel = new Label();
    private final Label noteLabel = new Label();
    private final Label statusLabel = new Label();
    private final FlowPane months = new FlowPane(10, 10);
    private final VBox names = new VBox(4);
    private final Button previous = new Button("<");
    private final Button next = new Button(">");

    private final ToggleButton extra = new ToggleButton("Add extra holiday");
    private boolean viewOnly;
    private List<PublicHoliday> holidays = List.of();
    private int year;

    public PublicHolidayPane() {
        // In December the coming year is the one being planned.
        LocalDate today = LocalDate.now();
        year = today.getMonth() == Month.DECEMBER ? today.getYear() + 1 : today.getYear();

        yearLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        yearLabel.setMinWidth(60);
        yearLabel.setAlignment(Pos.CENTER);
        previous.setOnAction(e -> { year--; draw(); });
        next.setOnAction(e -> { year++; draw(); });

        DatePicker datePicker = new DatePicker();
        datePicker.setPrefWidth(150);
        TextField descField = new TextField();
        descField.setPromptText("Holiday name");
        descField.setPrefWidth(240);
        Button addButton = new Button("Add");
        HBox addBar = new HBox(10, datePicker, descField, addButton);
        addBar.setAlignment(Pos.CENTER_LEFT);
        addBar.setVisible(false);
        addBar.setManaged(false);
        addButton.setOnAction(e -> {
            LocalDate date = datePicker.getValue();
            String desc = descField.getText().trim();
            if (date == null || desc.isEmpty()) {
                statusLabel.setText("Pick a date and enter a name first.");
                return;
            }
            year = date.getYear();
            change(() -> new PublicHolidayDao().add(date, desc), "Error adding: ");
            datePicker.setValue(null);
            descField.clear();
        });

        extra.setOnAction(e -> {
            addBar.setVisible(extra.isSelected());
            addBar.setManaged(extra.isSelected());
        });

        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox yearBar = new HBox(10, previous, yearLabel, next, gap, extra);
        yearBar.setAlignment(Pos.CENTER_LEFT);
        VBox top = new VBox(8, yearBar, addBar, noteLabel);
        top.setPadding(new Insets(10));

        VBox body = new VBox(16, months, names);
        body.setPadding(new Insets(10));
        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);

        setTop(top);
        setCenter(scroll);
        setBottom(statusLabel);
        BorderPane.setMargin(statusLabel, new Insets(6, 10, 6, 10));

        draw();
        refresh();
    }

    /** Manager: the calendar without adding or removing. */
    void viewOnly() {
        viewOnly = true;
        extra.setVisible(false);
        extra.setManaged(false);
        draw();
    }

    /** Shows the given holidays. */
    void show(List<PublicHoliday> list) {
        holidays = list;
        draw();
    }

    private void draw() {
        year = Math.max(FIRST_YEAR, Math.min(year, LocalDate.now().getYear() + 5));
        previous.setDisable(year <= FIRST_YEAR);
        next.setDisable(year >= LocalDate.now().getYear() + 5);
        yearLabel.setText(String.valueOf(year));
        noteLabel.setText(year > LAST_FULL_YEAR
                ? "Only the fixed-date holidays are known for " + year + " so far." : "");
        noteLabel.setManaged(year > LAST_FULL_YEAR);

        Map<LocalDate, PublicHoliday> byDate = holidays.stream()
                .filter(h -> h.getDate().getYear() == year)
                .collect(Collectors.toMap(PublicHoliday::getDate, h -> h, (a, b) -> a));

        months.getChildren().clear();
        for (Month m : Month.values()) months.getChildren().add(month(YearMonth.of(year, m), byDate));

        names.getChildren().clear();
        Label heading = new Label(byDate.size() + " holiday(s) in " + year);
        heading.setStyle("-fx-font-weight: bold;");
        names.getChildren().add(heading);
        DateTimeFormatter format = DateTimeFormatter.ofPattern("d MMM, EEE", Locale.ENGLISH);
        byDate.values().stream()
                .sorted((a, b) -> a.getDate().compareTo(b.getDate()))
                .forEach(h -> {
                    Label date = new Label(h.getDate().format(format));
                    date.setMinWidth(100);
                    names.getChildren().add(new HBox(10, date, new Label(h.getDescription())));
                });
    }

    private VBox month(YearMonth month, Map<LocalDate, PublicHoliday> byDate) {
        Label title = new Label(month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        title.setStyle("-fx-font-weight: bold;");

        GridPane grid = new GridPane();
        for (int i = 0; i < 7; i++) {
            Label day = cell(WEEKDAYS[i]);
            day.setStyle("-fx-text-fill: #777777; -fx-font-size: 11px;");
            grid.add(day, i, 0);
        }
        int column = month.atDay(1).getDayOfWeek().getValue() - 1;
        int row = 1;
        for (int d = 1; d <= month.lengthOfMonth(); d++) {
            Label day = cell(String.valueOf(d));
            PublicHoliday holiday = byDate.get(month.atDay(d));
            if (holiday != null) {
                day.setStyle("-fx-background-color: #333333; -fx-background-radius: 12;"
                        + " -fx-text-fill: white; -fx-font-weight: bold;");
                day.setTooltip(new Tooltip(holiday.getDescription()));
                if (!viewOnly && holiday.getHolidayId() != HolidayCalendar.AUTOMATIC_ID) {
                    day.setOnMouseClicked(e -> confirmRemove(holiday));
                }
            }
            grid.add(day, column, row);
            if (++column == 7) {
                column = 0;
                row++;
            }
        }

        VBox box = new VBox(6, title, grid);
        box.setPadding(new Insets(8));
        box.setPrefSize(226, 196);
        box.setStyle("-fx-background-color: white; -fx-border-color: #dddddd;"
                + " -fx-border-radius: 6; -fx-background-radius: 6;");
        return box;
    }

    private static Label cell(String text) {
        Label label = new Label(text);
        label.setMinSize(30, 22);
        label.setAlignment(Pos.CENTER);
        return label;
    }

    private void confirmRemove(PublicHoliday h) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Remove " + h.getDescription() + " on " + h.getDate() + "?");
        alert.setHeaderText(null);
        alert.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .ifPresent(button -> change(() -> new PublicHolidayDao().delete(h.getHolidayId()),
                        "Error removing: "));
    }

    private interface Change {
        void run() throws Exception;
    }

    private void change(Change action, String errorPrefix) {
        Thread worker = new Thread(() -> {
            try {
                action.run();
                javafx.application.Platform.runLater(this::refresh);
            } catch (Exception ex) {
                javafx.application.Platform.runLater(() -> statusLabel.setText(errorPrefix + ex.getMessage()));
            }
        });
        worker.setDaemon(true);
        worker.start();
    }

    /** Reloads the holidays from the database. */
    public void refresh() {
        Thread worker = new Thread(() -> {
            try {
                List<PublicHoliday> loaded = new PublicHolidayDao().findAll();
                javafx.application.Platform.runLater(() -> {
                    statusLabel.setText("");
                    show(loaded);
                });
            } catch (Exception ex) {
                javafx.application.Platform.runLater(() ->
                        statusLabel.setText("Error loading holidays: " + ex.getMessage()));
            }
        });
        worker.setDaemon(true);
        worker.start();
    }
}
