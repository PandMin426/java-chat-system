package com.chatapp.user.controller;

import com.chatapp.common.protocol.dto.SpamDto.Reason;
import com.chatapp.user.Navigator;
import com.chatapp.user.api.ChatApi;
import com.chatapp.user.net.ErrorText;
import com.chatapp.user.net.ServerException;
import javafx.application.Platform;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * D02 Báo cáo spam (UC-14). "Gửi báo cáo" is off until a reason is ticked (D37) and while the report is on its way;
 * on success the dialog says so and only "Đóng" is left.
 */
public class ReportSpamController {

    @FXML
    private Label subtitleLabel;
    @FXML
    private VBox formBox;
    @FXML
    private VBox reasonBox;
    @FXML
    private CheckBox blockBox;
    @FXML
    private Label errorLabel;
    @FXML
    private VBox doneBox;
    @FXML
    private Label doneLabel;
    @FXML
    private Button cancelButton;
    @FXML
    private Button sendButton;

    private final Map<CheckBox, Reason> reasons = new LinkedHashMap<>();
    private final BooleanProperty busy = new SimpleBooleanProperty();
    private long conversationId;
    private Consumer<Boolean> onReported = blocked -> {
    };

    @FXML
    private void initialize() {
        for (Reason reason : Reason.values()) {
            CheckBox box = new CheckBox(reason.label());
            reasons.put(box, reason);
            reasonBox.getChildren().add(box);
        }
        List<Observable> watched = new ArrayList<>(List.of(busy));
        reasons.keySet().forEach(box -> watched.add(box.selectedProperty()));
        sendButton.disableProperty().bind(Bindings.createBooleanBinding(
                () -> busy.get() || reasons.keySet().stream().noneMatch(CheckBox::isSelected),
                watched.toArray(Observable[]::new)));
    }

    /** {@code onReported} gets whether the person was blocked too; it runs on the FX thread after success. */
    public void setup(long conversationId, String peerName, Consumer<Boolean> onReported) {
        this.conversationId = conversationId;
        this.onReported = onReported;
        subtitleLabel.setText("Báo cáo " + peerName + " tới quản trị viên. Người này không được thông báo.");
    }

    @FXML
    private void onSend() {
        List<Reason> chosen = reasons.entrySet().stream()
                .filter(e -> e.getKey().isSelected())
                .map(Map.Entry::getValue)
                .toList();
        boolean block = blockBox.isSelected();
        showError(null);
        busy.set(true);
        ChatApi.reportSpam(conversationId, chosen, block).whenComplete((v, error) -> Platform.runLater(() -> {
            busy.set(false);
            if (error != null) {
                showError(errorText(error));
                return;
            }
            doneLabel.setText(block ? "Đã gửi báo cáo và chặn người này." : "Đã gửi báo cáo.");
            formBox.setVisible(false);
            formBox.setManaged(false);
            doneBox.setVisible(true);
            doneBox.setManaged(true);
            sendButton.setVisible(false);
            sendButton.setManaged(false);
            cancelButton.setText("Đóng");
            onReported.accept(block);
        }));
    }

    /** The server words a pending report (CONFLICT) and a person who never wrote to me (VALIDATION). */
    private static String errorText(Throwable error) {
        ServerException e = ErrorText.server(error);
        boolean own = e != null && ("CONFLICT".equals(e.code()) || "VALIDATION".equals(e.code()));
        return own ? e.getMessage() : ErrorText.of(error);
    }

    private void showError(String text) {
        errorLabel.setText(text);
        errorLabel.setVisible(text != null);
        errorLabel.setManaged(text != null);
    }

    @FXML
    private void onClose() {
        Navigator.close(cancelButton);
    }
}
