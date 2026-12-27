package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.UserDao;
import com.questiu.scheduler.model.User;
import com.questiu.scheduler.util.PasswordHasher;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Admin only: give the manager or HR account a new password. */
public final class AccountsPane extends VBox {

    private static final int MIN_LENGTH = 8;

    public AccountsPane() {
        setSpacing(14);
        setPadding(new Insets(20));
        Label heading = new Label("Accounts");
        heading.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        Label hint = new Label("Reset a forgotten password. At least " + MIN_LENGTH + " characters.");
        hint.setWrapText(true);
        getChildren().addAll(heading, hint, row("Manager", "manager"), row("HR", "hr"));
    }

    private VBox row(String title, String username) {
        Label name = new Label(title + "  (username: " + username + ")");
        name.setStyle("-fx-font-weight: bold;");
        PasswordField first = new PasswordField();
        first.setPromptText("New password");
        PasswordField second = new PasswordField();
        second.setPromptText("Type it again");
        Button reset = new Button("Reset password");
        Label result = new Label();
        reset.setOnAction(e -> {
            String password = first.getText();
            if (password.length() < MIN_LENGTH || password.equals(username)) {
                result.setText("Use at least " + MIN_LENGTH + " characters, not the username.");
                return;
            }
            if (!password.equals(second.getText())) {
                result.setText("The two passwords are different.");
                return;
            }
            try {
                UserDao dao = new UserDao();
                User account = dao.findByUsername(username);
                if (account == null) {
                    result.setText("This account does not exist yet.");
                    return;
                }
                dao.updatePasswordHash(account.getUserId(), PasswordHasher.hash(password));
                first.clear();
                second.clear();
                result.setText("Password changed.");
            } catch (Exception ex) {
                result.setText("Could not change it: " + ex.getMessage());
            }
        });
        HBox fields = new HBox(10, first, second, reset);
        fields.setAlignment(Pos.CENTER_LEFT);
        return new VBox(6, name, fields, result);
    }
}
