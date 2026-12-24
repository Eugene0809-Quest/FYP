package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.LeaveAttachmentDao;
import com.questiu.scheduler.model.LeaveAttachment;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Files;

/** Opens a leave request's file: pictures in a window, a PDF as "save a copy". */
public final class AttachmentViewer {

    private AttachmentViewer() {}

    public static void open(Window owner, int leaveId) {
        try {
            LeaveAttachment file = new LeaveAttachmentDao().find(leaveId);
            if (file == null) {
                new Alert(Alert.AlertType.INFORMATION, "This request has no file.").showAndWait();
            } else if (file.mimeType().startsWith("image/")) {
                ImageView view = new ImageView(new Image(new ByteArrayInputStream(file.content())));
                view.setPreserveRatio(true);
                view.setFitWidth(680);
                Stage stage = new Stage();
                stage.initOwner(owner);
                stage.initModality(Modality.WINDOW_MODAL);
                stage.setTitle(file.fileName());
                stage.setScene(new Scene(new ScrollPane(view), 700, 600));
                stage.show();
            } else {
                FileChooser chooser = new FileChooser();
                chooser.setTitle("Save a copy of the PDF");
                chooser.setInitialFileName(file.fileName());
                File target = chooser.showSaveDialog(owner);
                if (target != null) Files.write(target.toPath(), file.content());
            }
        } catch (Exception ex) {
            new Alert(Alert.AlertType.ERROR, "Could not open the file: " + ex.getMessage()).showAndWait();
        }
    }
}
