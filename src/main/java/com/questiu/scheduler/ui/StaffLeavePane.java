package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.LeaveAttachmentDao;
import com.questiu.scheduler.dao.LeaveRequestDao;
import com.questiu.scheduler.model.LeaveAttachment;
import com.questiu.scheduler.model.LeaveRequest;
import com.questiu.scheduler.model.LeaveStatus;
import com.questiu.scheduler.model.LeaveType;
import com.questiu.scheduler.model.User;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The "My Leave" tab of the staff screen (FYP2, lecturer feedback: staff ask
 * for leave and the administrator approves or not). A staff member can send
 * a request, see its status and the administrator's note, and cancel a
 * request that is still pending. They only ever see their own requests.
 */
public class StaffLeavePane {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DMY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static Node build(User user) {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        Integer employeeId = user.getEmployeeId();
        if (employeeId == null) {
            box.getChildren().addAll(
                    new Label("This login is not linked to an employee record. Please ask an administrator."));
            return box;
        }

        ComboBox<LeaveType> typeBox = new ComboBox<>(FXCollections.observableArrayList(LeaveType.values()));
        typeBox.getSelectionModel().select(LeaveType.ANNUAL);
        DatePicker fromPicker = new DatePicker(LocalDate.now());
        fromPicker.setConverter(DateFormats.dayMonthYear());
        DatePicker toPicker = new DatePicker(LocalDate.now());
        toPicker.setConverter(DateFormats.dayMonthYear());
        TextField reasonField = new TextField();
        reasonField.setPromptText("Reason (optional)");
        Button submitButton = new Button("Submit request");
        submitButton.getStyleClass().add("primary-button");
        Label message = new Label();
        message.setWrapText(true);

        // The optional medical certificate, shown only for sick leave.
        LeaveAttachment[] file = {null};
        Button attachButton = new Button("Attach picture or PDF");
        Button removeButton = new Button("Remove");
        Label fileLabel = new Label();
        Runnable showFile = () -> {
            fileLabel.setText(file[0] == null ? "Optional  -  JPG, PNG or PDF, up to 2 MB" : file[0].fileName());
            removeButton.setVisible(file[0] != null);
            removeButton.setManaged(file[0] != null);
        };
        showFile.run();
        attachButton.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Choose your medical certificate");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    "Pictures and PDF", "*.jpg", "*.jpeg", "*.png", "*.pdf"));
            File chosen = chooser.showOpenDialog(attachButton.getScene().getWindow());
            if (chosen == null) return;
            try {
                if (chosen.length() > AttachmentRules.MAX_BYTES) {
                    throw new IllegalArgumentException("That file is larger than 2 MB.");
                }
                file[0] = AttachmentRules.check(chosen.getName(), Files.readAllBytes(chosen.toPath()));
                message.setText("");
            } catch (IllegalArgumentException ex) {
                show(message, ex.getMessage(), false);
            } catch (Exception ex) {
                show(message, "Could not read that file: " + ex.getMessage(), false);
            }
            showFile.run();
        });
        removeButton.setOnAction(e -> {
            file[0] = null;
            showFile.run();
        });
        HBox attachRow = new HBox(12, attachButton, fileLabel, removeButton);
        attachRow.setAlignment(Pos.CENTER_LEFT);
        attachRow.setPadding(new Insets(10));
        attachRow.setStyle("-fx-border-color: #a1a1aa; -fx-border-style: dashed; -fx-background-color: #fafafa;");
        VBox certificate = new VBox(4, bold("Medical certificate"), attachRow);
        certificate.visibleProperty().bind(typeBox.valueProperty().isEqualTo(LeaveType.SICK));
        certificate.managedProperty().bind(certificate.visibleProperty());

        HBox dates = new HBox(12, field("Leave type", typeBox), field("From", fromPicker), field("To", toPicker));

        VBox history = new VBox();
        Runnable[] reload = new Runnable[1];
        reload[0] = () -> {
            try {
                Set<Integer> withFile = new LeaveAttachmentDao().findLeaveIds();
                List<LeaveRequest> requests = new LeaveRequestDao().findByEmployee(employeeId);
                history.getChildren().clear();
                if (requests.isEmpty()) history.getChildren().add(new Label("You have no leave requests yet."));
                for (LeaveRequest r : requests) {
                    history.getChildren().add(historyRow(r, withFile.contains(r.getLeaveId()), () -> {
                        try {
                            boolean done = new LeaveRequestDao().cancel(r.getLeaveId(), employeeId);
                            show(message, done ? "Request cancelled."
                                    : "That request can no longer be cancelled (it was already decided).", done);
                        } catch (Exception ex) {
                            show(message, "Could not cancel: " + ex.getMessage(), false);
                        }
                        reload[0].run();
                    }));
                }
            } catch (Exception ex) {
                show(message, "Could not load your requests: " + ex.getMessage(), false);
            }
        };

        submitButton.setOnAction(e -> {
            LeaveType type = typeBox.getValue();
            LocalDate from = fromPicker.getValue();
            LocalDate to = toPicker.getValue();
            if (type == null || from == null || to == null) {
                show(message, "Choose a leave type and both dates.", false);
                return;
            }
            if (to.isBefore(from)) {
                show(message, "The end date cannot be before the start date.", false);
                return;
            }
            boolean mayBackdate = type == LeaveType.SICK || type == LeaveType.EMERGENCY;
            if (from.isBefore(LocalDate.now()) && !mayBackdate) {
                show(message, "The start date cannot be in the past (only sick or emergency leave can be backdated).", false);
                return;
            }
            try {
                LeaveRequestDao dao = new LeaveRequestDao();
                if (dao.countOverlapping(employeeId, from, to, true) > 0) {
                    show(message, "You already have a pending or approved request that overlaps these dates.", false);
                    return;
                }
                if (type == LeaveType.SICK && file[0] != null) {
                    dao.createWithAttachment(employeeId, type, from, to,
                            blankToNull(reasonField.getText()), file[0]);
                } else {
                    dao.create(employeeId, type, from, to, blankToNull(reasonField.getText()),
                            LeaveStatus.PENDING, null, null);
                }
                show(message, "Request submitted. It is waiting for the administrator's decision.", true);
                reasonField.clear();
                file[0] = null;
                showFile.run();
                reload[0].run();
            } catch (Exception ex) {
                show(message, "Could not submit the request: " + ex.getMessage(), false);
            }
        });

        VBox form = card("REQUEST LEAVE", dates, field("Reason", reasonField), certificate, submitButton, message);
        VBox requests = card("MY REQUESTS", history);
        box.getChildren().addAll(form, requests);
        box.setPadding(new Insets(16));
        reload[0].run();
        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private static Node historyRow(LeaveRequest r, boolean hasFile, Runnable cancel) {
        Label type = bold(r.getLeaveType().toString());
        type.setMinWidth(115);
        String when = DMY.format(r.getStartDate())
                + (r.getStartDate().equals(r.getEndDate()) ? "" : " - " + DMY.format(r.getEndDate()));
        Label dates = new Label(when + "  (" + r.getDays() + (r.getDays() == 1 ? " day)" : " days)"));
        dates.setMinWidth(230);
        Label status = new Label(r.getStatus().toString());
        status.setStyle("-fx-padding: 2 10 2 10; -fx-background-color: "
                + (r.getStatus() == LeaveStatus.APPROVED ? "#27272a; -fx-text-fill: white;" : "#e4e4e7;"));
        status.setMinWidth(Region.USE_PREF_SIZE);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(10, type, dates, status, spacer);
        top.setAlignment(Pos.CENTER_LEFT);
        if (hasFile) {
            Button view = new Button("View MC");
            view.setOnAction(e -> AttachmentViewer.open(view.getScene().getWindow(), r.getLeaveId()));
            top.getChildren().add(view);
        }
        if (r.getStatus() == LeaveStatus.PENDING) {
            Button button = new Button("Cancel request");
            button.setOnAction(e -> cancel.run());
            top.getChildren().add(button);
        }

        List<String> details = new ArrayList<>();
        if (r.getReason() != null) details.add("Reason: " + r.getReason());
        if (r.getDeciderName() != null) details.add("Decided by " + r.getDeciderName());
        if (r.getAdminNote() != null) details.add("Note: " + r.getAdminNote());
        if (r.getRequestedAt() != null) details.add("Requested " + DMY_TIME.format(r.getRequestedAt()));
        Label more = new Label(String.join("   |   ", details));
        more.setWrapText(true);
        more.setStyle("-fx-font-size: 11px; -fx-text-fill: #71717a;");

        VBox row = new VBox(3, top, more);
        row.setPadding(new Insets(7, 0, 7, 0));
        row.setStyle("-fx-border-color: transparent transparent #e4e4e7 transparent;");
        return row;
    }

    private static VBox card(String title, Node... content) {
        Label heading = new Label(title);
        heading.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #52525b;");
        VBox card = new VBox(9, heading);
        card.getChildren().addAll(content);
        card.setPadding(new Insets(14));
        card.setStyle("-fx-background-color: white; -fx-border-color: #e4e4e7;");
        return card;
    }

    private static VBox field(String name, Control control) {
        control.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(4, bold(name), control);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private static Label bold(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold;");
        return label;
    }

    private static void show(Label label, String text, boolean good) {
        label.setStyle("-fx-text-fill: " + (good ? "#15803d" : "red") + ";");
        label.setText(text);
    }

    private static String orBlank(String value) {
        return value == null ? "" : value;
    }

    private static String blankToNull(String value) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
