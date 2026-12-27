package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.FeedbackDao;
import com.questiu.scheduler.model.User;
import com.questiu.scheduler.model.UserRole;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/** The admin writes to the manager or HR; they read, reply and mark it done. */
public final class FeedbackPane extends VBox {

    private final User user;
    private final Runnable onChange;
    private final VBox list = new VBox(10);
    private final Label message = new Label();

    public FeedbackPane(User user, Runnable onChange) {
        this.user = user;
        this.onChange = onChange;
        setSpacing(12);
        setPadding(new Insets(20));

        Label heading = new Label("Feedback");
        heading.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        getChildren().add(heading);
        if (user.getRole() == UserRole.ADMIN) getChildren().add(writeBox());

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        message.setWrapText(true);
        getChildren().addAll(message, scroll);
        reload();
    }

    private VBox writeBox() {
        ComboBox<String> to = new ComboBox<>();
        to.getItems().setAll("Manager", "HR", "Manager and HR");
        to.getSelectionModel().selectFirst();
        TextArea text = new TextArea();
        text.setPromptText("Write your feedback. The manager cannot see pay, so do not put amounts in messages to them.");
        text.setWrapText(true);
        text.setPrefRowCount(3);
        Button send = new Button("Send");
        send.getStyleClass().add("primary-button");
        send.setOnAction(e -> {
            String body = text.getText().trim();
            if (body.isEmpty() || body.length() > FeedbackDao.MAX_LENGTH) {
                message.setText("Write between 1 and " + FeedbackDao.MAX_LENGTH + " characters.");
                return;
            }
            List<UserRole> recipients = to.getSelectionModel().getSelectedIndex() == 0 ? List.of(UserRole.MANAGER)
                    : to.getSelectionModel().getSelectedIndex() == 1 ? List.of(UserRole.HR)
                    : List.of(UserRole.MANAGER, UserRole.HR);
            try {
                new FeedbackDao().send(user.getUserId(), recipients, body);
                text.clear();
                reload();
                message.setText("Sent.");
            } catch (Exception ex) {
                message.setText("Could not send: " + ex.getMessage());
            }
        });
        HBox row = new HBox(10, new Label("To:"), to, send);
        row.setAlignment(Pos.CENTER_LEFT);
        return new VBox(8, row, text);
    }

    private void reload() {
        list.getChildren().clear();
        try {
            List<FeedbackDao.Item> items = new FeedbackDao().findFor(user.getRole());
            if (items.isEmpty()) list.getChildren().add(new Label("No feedback yet."));
            for (FeedbackDao.Item item : items) list.getChildren().add(card(item));
        } catch (Exception ex) {
            message.setText("Could not load feedback: " + ex.getMessage());
        }
    }

    private VBox card(FeedbackDao.Item item) {
        boolean admin = user.getRole() == UserRole.ADMIN;
        String who = admin ? "To " + (item.recipient() == UserRole.HR ? "HR" : "Manager") : "From Admin";
        Label top = new Label(who + "  \u00b7  " + item.sentAt() + "  \u00b7  "
                + (item.done() ? "Done " + item.doneAt() : "Open"));
        top.setStyle("-fx-font-weight: bold;");
        Label body = new Label(item.message());
        body.setWrapText(true);
        VBox card = new VBox(6, top, body);
        if (item.reply() != null) {
            Label reply = new Label("Reply: " + item.reply());
            reply.setWrapText(true);
            card.getChildren().add(reply);
        }
        if (!admin && !item.done()) {
            TextField reply = new TextField();
            reply.setPromptText("Reply (optional)");
            HBox.setHgrow(reply, Priority.ALWAYS);
            Button done = new Button("Mark done");
            done.setOnAction(e -> {
                String text = reply.getText().trim();
                if (text.length() > FeedbackDao.MAX_LENGTH) {
                    message.setText("A reply can be at most " + FeedbackDao.MAX_LENGTH + " characters.");
                    return;
                }
                try {
                    new FeedbackDao().markDone(item.id(), user.getRole(), text);
                    reload();
                    onChange.run();
                } catch (Exception ex) {
                    message.setText("Could not save: " + ex.getMessage());
                }
            });
            card.getChildren().add(new HBox(10, reply, done));
        }
        card.setPadding(new Insets(12));
        card.setStyle("-fx-background-color: white; -fx-border-color: #dddddd;"
                + " -fx-border-radius: 6; -fx-background-radius: 6;");
        return card;
    }
}
