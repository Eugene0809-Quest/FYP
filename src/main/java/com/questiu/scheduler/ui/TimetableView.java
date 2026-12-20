package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.ScheduleViewDao.ShiftRow;
import com.questiu.scheduler.ui.TimetableData.Slot;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.transform.Transform;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The timetable window opened by "View Timetable": the whole team's week as a
 * grid that can be read at a glance and saved as a picture to send to staff.
 * Two layouts of the same data (see TimetableData):
 *   - Weekly grid:    rows are shifts, columns are Monday to Sunday;
 *   - Daily schedule: rows are dates, columns are shifts.
 */
public final class TimetableView {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH);

    /** The three ways to lay out the same roster. */
    public enum Layout {
        WEEKLY("WEEKLY TIMETABLE", "weekly"),
        DAILY("DAILY SCHEDULE", "daily"),
        EMPLOYEE("TIMETABLE BY EMPLOYEE", "employee");

        final String title;
        final String fileTag;

        Layout(String title, String fileTag) {
            this.title = title;
            this.fileTag = fileTag;
        }
    }

    /** Folder the last picture was saved in, so the next save opens there. */
    private static File lastFolder;

    private TimetableView() {}

    /** Where the save dialog starts: the last folder used, else the Desktop, else the home folder. */
    private static File startFolder() {
        if (lastFolder != null && lastFolder.isDirectory()) return lastFolder;
        File home = new File(System.getProperty("user.home", "."));
        File desktop = new File(home, "Desktop");
        if (desktop.isDirectory()) return desktop;
        return home.isDirectory() ? home : null;
    }

    private static Layout selectedLayout(ToggleGroup group) {
        Object chosen = group.getSelectedToggle() == null ? null : group.getSelectedToggle().getUserData();
        return chosen instanceof Layout ? (Layout) chosen : Layout.WEEKLY;
    }

    /** Opens the window. 'subtitle' is shown under the title, e.g. "Schedule #6 - Published - 42 shift assignments". */
    public static void show(Window owner, int scheduleId, LocalDate weekStart, String subtitle,
                            List<ShiftRow> rows, Map<LocalDate, String> holidays) {
        TimetableData data = new TimetableData(rows, weekStart, holidays);

        VBox sheetHolder = new VBox();
        sheetHolder.setPadding(new Insets(4));
        Label message = new Label();
        message.getStyleClass().add("tt-message");

        ToggleGroup layout = new ToggleGroup();
        ToggleButton weekly = layoutButton("Weekly grid", layout, Layout.WEEKLY);
        ToggleButton daily = layoutButton("Daily schedule", layout, Layout.DAILY);
        ToggleButton byEmployee = layoutButton("By employee", layout, Layout.EMPLOYEE);
        layout.selectedToggleProperty().addListener((obs, o, n) -> { if (n == null && o != null) o.setSelected(true); });

        Node[] currentSheet = new Node[1];
        Runnable draw = () -> {
            currentSheet[0] = buildSheet(data, selectedLayout(layout), subtitle);
            sheetHolder.getChildren().setAll(currentSheet[0]);
            message.setText("");
        };
        layout.selectedToggleProperty().addListener((obs, o, n) -> draw.run());
        weekly.setSelected(true);

        Button save = new Button("Save as image\u2026");
        save.getStyleClass().add("primary-button");
        save.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save timetable as image");
            chooser.setInitialFileName("timetable_" + weekStart + "_" + selectedLayout(layout).fileTag + ".png");
            File start = startFolder();
            if (start != null) chooser.setInitialDirectory(start);
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG image", "*.png"));
            File file = chooser.showSaveDialog(owner);
            if (file == null) return;
            try {
                savePng(currentSheet[0], file);
                lastFolder = file.getParentFile();
                message.setText("Saved: " + file.getAbsolutePath());
            } catch (Exception ex) {
                message.setText("Could not save the image: " + ex.getMessage());
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox toolbar = new HBox(8, weekly, daily, byEmployee, spacer, save);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(12, 16, 6, 16));

        ScrollPane scroll = new ScrollPane(sheetHolder);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("tt-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        message.setPadding(new Insets(0, 16, 10, 16));
        VBox root = new VBox(toolbar, scroll, message);
        root.getStyleClass().add("tt-root");

        Stage stage = new Stage();
        if (owner != null) stage.initOwner(owner);
        stage.setTitle("Timetable - schedule #" + scheduleId);
        Scene scene = new Scene(root, 1120, 680);
        applyStyles(scene);
        stage.setScene(scene);
        stage.show();
    }

    /** Adds the same style sheets as the main window (public so previews can reuse it). */
    public static void applyStyles(Scene scene) {
        scene.getStylesheets().add(TimetableView.class.getResource("/css/app.css").toExternalForm());
        if (MainApp.USE_MONO_THEME) {
            scene.getStylesheets().add(TimetableView.class.getResource("/css/theme-mono.css").toExternalForm());
        }
        scene.getStylesheets().add(TimetableView.class.getResource("/css/timetable.css").toExternalForm());
    }

    // ---------------------------------------------------------------
    // The sheet (the part that is saved as a picture)
    // ---------------------------------------------------------------

    /** Title, week range and the grid in the chosen layout. */
    public static Node buildSheet(TimetableData data, Layout layout, String subtitle) {
        Label title = new Label(layout.title);
        title.getStyleClass().add("tt-title");
        Label range = new Label(data.weekHeading());
        range.getStyleClass().add("tt-range");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(title, spacer, range);
        top.setAlignment(Pos.BOTTOM_LEFT);

        Label sub = new Label(subtitle);
        sub.getStyleClass().add("tt-subtitle");

        Node grid = data.getSlots().isEmpty()
                ? emptyNote()
                : (layout == Layout.WEEKLY ? weeklyGrid(data)
                   : layout == Layout.DAILY ? dailyGrid(data) : employeeGrid(data));

        VBox sheet = new VBox(8, top, sub, grid);
        sheet.getStyleClass().add("tt-sheet");
        sheet.setMinWidth(980);
        return sheet;
    }

    private static Node emptyNote() {
        Label l = new Label("This roster has no assignments.");
        l.getStyleClass().add("tt-subtitle");
        return l;
    }

    /** Rows = shifts, columns = Monday to Sunday (like a posted weekly assignment sheet). */
    private static Node weeklyGrid(TimetableData data) {
        GridPane grid = newGrid(1 + 7, 150);
        List<LocalDate> dates = data.getDates();
        grid.add(head("Shift", null, false), 0, 0);
        for (int c = 0; c < dates.size(); c++) {
            LocalDate d = dates.get(c);
            grid.add(dayHead(data, d), c + 1, 0);
        }
        int row = 1;
        for (Slot slot : data.getSlots()) {
            boolean alt = row % 2 == 0;
            grid.add(slotHead(slot, alt), 0, row);
            for (int c = 0; c < dates.size(); c++) {
                LocalDate d = dates.get(c);
                grid.add(cell(data.cellText(slot, d), data.isHoliday(d), alt), c + 1, row);
            }
            row++;
        }
        return grid;
    }

    /** Rows = dates, columns = shifts (like a posted daily duty schedule). */
    private static Node dailyGrid(TimetableData data) {
        List<Slot> slots = data.getSlots();
        GridPane grid = newGrid(1 + slots.size(), 150);
        grid.add(head("Date", null, false), 0, 0);
        for (int c = 0; c < slots.size(); c++) grid.add(slotHead(slots.get(c), false), c + 1, 0);
        int row = 1;
        for (LocalDate d : data.getDates()) {
            boolean alt = row % 2 == 0;
            grid.add(dateCell(data, d, alt), 0, row);
            for (int c = 0; c < slots.size(); c++) {
                grid.add(cell(data.cellText(slots.get(c), d), data.isHoliday(d), alt), c + 1, row);
            }
            row++;
        }
        return grid;
    }

    /** Rows = people, columns = Monday to Sunday (their shift times) and a total-hours column. */
    private static Node employeeGrid(TimetableData data) {
        List<LocalDate> dates = data.getDates();
        GridPane grid = newGrid(1 + 7 + 1, 185);
        ColumnConstraints hoursColumn = grid.getColumnConstraints().get(8);
        hoursColumn.setHgrow(Priority.NEVER);
        hoursColumn.setMinWidth(80);
        hoursColumn.setPrefWidth(80);
        grid.add(head("Employee", null, false), 0, 0);
        for (int c = 0; c < dates.size(); c++) grid.add(dayHead(data, dates.get(c)), c + 1, 0);
        grid.add(head("Hours", null, false), 8, 0);
        int row = 1;
        for (String person : data.getEmployees()) {
            boolean alt = row % 2 == 0;
            grid.add(head(person, null, false), 0, row);
            for (int c = 0; c < dates.size(); c++) {
                LocalDate d = dates.get(c);
                grid.add(cell(data.employeeCellText(person, d), data.isHoliday(d), alt), c + 1, row);
            }
            Label total = cell(TimetableData.hoursText(data.totalHours(person)), false, alt);
            total.getStyleClass().add("tt-total");
            grid.add(total, 8, row);
            row++;
        }
        return grid;
    }

    private static GridPane newGrid(int columns, double firstColumnWidth) {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("tt-grid");
        for (int c = 0; c < columns; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setHgrow(Priority.ALWAYS);
            cc.setFillWidth(true);
            if (c == 0) {
                cc.setMinWidth(firstColumnWidth);
                cc.setPrefWidth(firstColumnWidth);
                cc.setHgrow(Priority.NEVER);
            } else {
                cc.setMinWidth(90);
                cc.setPrefWidth(120);
            }
            grid.getColumnConstraints().add(cc);
        }
        return grid;
    }

    private static Node dayHead(TimetableData data, LocalDate d) {
        Label name = new Label(d.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        name.getStyleClass().add("tt-head-text");
        Label date = new Label(DMY.format(d));
        date.getStyleClass().add("tt-head-sub");
        VBox box = new VBox(1, name, date);
        if (data.isHoliday(d)) {
            Label h = new Label("Public holiday");
            h.getStyleClass().add("tt-holiday-tag");
            h.setTooltip(new javafx.scene.control.Tooltip(data.holidayName(d)));
            box.getChildren().add(h);
        }
        return wrapHead(box, data.isHoliday(d));
    }

    private static Node slotHead(Slot slot, boolean alt) {
        Label dept = new Label(slot.department);
        dept.getStyleClass().add("tt-head-text");
        Label time = new Label(slot.timeText());
        time.getStyleClass().add("tt-head-sub");
        return wrapHead(new VBox(1, dept, time), false);
    }

    private static Node dateCell(TimetableData data, LocalDate d, boolean alt) {
        Label day = new Label(d.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        day.getStyleClass().add("tt-head-text");
        Label date = new Label(DMY.format(d));
        date.getStyleClass().add("tt-head-sub");
        VBox box = new VBox(1, day, date);
        if (data.isHoliday(d)) {
            Label h = new Label("Public holiday");
            h.getStyleClass().add("tt-holiday-tag");
            box.getChildren().add(h);
        }
        return wrapHead(box, data.isHoliday(d));
    }

    private static Node head(String text, String sub, boolean holiday) {
        Label t = new Label(text);
        t.setWrapText(true);   // long names wrap onto a second line instead of being cut off
        t.getStyleClass().add("tt-head-text");
        return wrapHead(new VBox(1, t), holiday);
    }

    private static Node wrapHead(VBox box, boolean holiday) {
        box.getStyleClass().add("tt-head");
        if (holiday) box.getStyleClass().add("tt-holiday");
        box.setMaxWidth(Double.MAX_VALUE);
        box.setMaxHeight(Double.MAX_VALUE);
        return box;
    }

    private static Label cell(String text, boolean holidayColumn, boolean alt) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.setMaxWidth(Double.MAX_VALUE);
        l.setMaxHeight(Double.MAX_VALUE);
        l.getStyleClass().add("tt-cell");
        if (alt) l.getStyleClass().add("tt-alt");
        if (holidayColumn) l.getStyleClass().add("tt-holiday");
        if ("\u2013".equals(text)) l.getStyleClass().add("tt-empty");
        return l;
    }

    private static ToggleButton layoutButton(String text, ToggleGroup group, Layout layout) {
        ToggleButton b = new ToggleButton(text);
        b.setUserData(layout);
        b.getStyleClass().add("seg-button");
        b.setToggleGroup(group);
        return b;
    }

    // ---------------------------------------------------------------
    // Saving the sheet as a PNG picture
    // ---------------------------------------------------------------

    /** Renders the node at 2x size on a white background and writes it as a PNG file. */
    public static void savePng(Node node, File file) throws IOException {
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.WHITE);
        params.setTransform(Transform.scale(2, 2));
        WritableImage image = node.snapshot(params, null);
        writePng(image, file);
    }

    static void writePng(WritableImage image, File file) throws IOException {
        int w = (int) image.getWidth();
        int h = (int) image.getHeight();
        PixelReader reader = image.getPixelReader();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) out.setRGB(x, y, reader.getArgb(x, y) & 0xFFFFFF);
        }
        if (!ImageIO.write(out, "png", file)) throw new IOException("PNG writer not available");
    }
}
