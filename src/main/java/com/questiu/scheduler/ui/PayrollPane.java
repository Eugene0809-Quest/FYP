package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.PayrollRecordDao;
import com.questiu.scheduler.dao.ScheduleViewDao;
import com.questiu.scheduler.dao.ScheduleViewDao.ScheduleSummary;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;

/** HR and admin: the pay saved with each roster. Read only. */
public final class PayrollPane extends VBox {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ComboBox<ScheduleSummary> picker = new ComboBox<>();
    private final TableView<PayrollRecordDao.Line> table = new TableView<>();
    private final Label totals = new Label();

    public PayrollPane() {
        setSpacing(12);
        setPadding(new Insets(20));

        Label heading = new Label("Payroll");
        heading.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        picker.setPrefWidth(320);
        picker.setConverter(new StringConverter<>() {
            @Override public String toString(ScheduleSummary s) {
                if (s == null) return "";
                return "#" + s.getScheduleId() + "  week " + DMY.format(s.getWeekStart())
                        + ("APPROVED".equals(s.getStatus()) ? "  (published)" : "  (not published)");
            }
            @Override public ScheduleSummary fromString(String text) { return null; }
        });
        picker.valueProperty().addListener((obs, o, n) -> load(n));
        HBox pickRow = new HBox(10, new Label("Saved roster:"), picker);
        pickRow.setAlignment(Pos.CENTER_LEFT);

        column("Employee", 160, PayrollRecordDao.Line::employee);
        column("Hours", 55, l -> String.format("%.1f", l.hours()));
        column("OT (h)", 55, l -> String.format("%.1f", l.overtimeHours()));
        column("Holiday\n(RM)", 70, l -> amount(l.holidayPay()));
        column("Gross\n(RM)", 75, l -> amount(l.gross()));
        column("EPF\n(RM)", 65, l -> amount(l.epf()));
        column("SOCSO\n(RM)", 65, l -> amount(l.socso()));
        column("EIS\n(RM)", 55, l -> amount(l.eis()));
        column("Net\n(RM)", 75, l -> amount(l.net()));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No saved roster to show yet."));
        VBox.setVgrow(table, Priority.ALWAYS);

        totals.setWrapText(true);
        getChildren().addAll(heading, pickRow, table, totals);
        loadRosters();
    }

    private static String amount(double value) {
        return String.format("%,.2f", value);
    }

    private void column(String title, double width, Function<PayrollRecordDao.Line, String> text) {
        TableColumn<PayrollRecordDao.Line, String> c = new TableColumn<>(title);
        c.setCellValueFactory(d -> new SimpleStringProperty(text.apply(d.getValue())));
        c.setPrefWidth(width);
        table.getColumns().add(c);
    }

    private void loadRosters() {
        try {
            List<ScheduleSummary> rosters = new ScheduleViewDao().findSchedules();
            picker.setItems(FXCollections.observableArrayList(rosters));
            if (!rosters.isEmpty()) picker.getSelectionModel().selectFirst();
        } catch (Exception ex) {
            totals.setText("Could not load saved rosters: " + ex.getMessage());
        }
    }

    private void load(ScheduleSummary roster) {
        if (roster == null) return;
        try {
            List<PayrollRecordDao.Line> lines = new PayrollRecordDao().findBySchedule(roster.getScheduleId());
            table.setItems(FXCollections.observableArrayList(lines));
            double gross = lines.stream().mapToDouble(PayrollRecordDao.Line::gross).sum();
            double net = lines.stream().mapToDouble(PayrollRecordDao.Line::net).sum();
            double cost = lines.stream().mapToDouble(PayrollRecordDao.Line::employerCost).sum();
            totals.setText(String.format("Gross RM%,.2f   |   Net RM%,.2f   |   Employer cost RM%,.2f", gross, net, cost));
        } catch (Exception ex) {
            totals.setText("Could not load payroll: " + ex.getMessage());
        }
    }
}
