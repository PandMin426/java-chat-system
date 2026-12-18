package com.chatapp.user;

import com.chatapp.user.api.AuthApi;
import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.ChatApi.Conversation;
import com.chatapp.user.api.FriendApi;
import com.chatapp.user.net.MockAuth;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerException;
import com.chatapp.user.sample.SampleData;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** S03, the S04 AI panel and D02 on the mock server (UC-04, UC-21, UC-14). Each test starts from fresh sample data. */
class ResetAiSpamScreenTest {

    private static final String BICH = "Trần Thị Bích";

    private Stage stage;

    @BeforeAll
    static void startToolkit() {
        FxTestSupport.startToolkit();
    }

    @BeforeEach
    void openLogin() throws Exception {
        FxTestSupport.openMockSession();
        stage = FxTestSupport.onFx(() -> {
            Stage s = new Stage();
            Navigator.init(s);
            s.setScene(Navigator.scene(Navigator.load("LoginView"), Navigator.WIDTH, Navigator.HEIGHT));
            return s;
        });
    }

    @AfterEach
    void closeAll() throws Exception {
        FxTestSupport.onFx(() -> {
            for (Window w : List.copyOf(Window.getWindows())) {
                if (w instanceof Stage s) {
                    s.close();
                }
            }
            return null;
        });
        AppSession.close();
    }

    // ---- S03 ----

    @Test
    void resetChecksTheFormatThenNamesAnUnknownEmail() throws Exception {
        showForgot();

        FxTestSupport.onFx(() -> {
            sendReset("an.nguyen");
            assertEquals("Email không đúng định dạng.", visibleText("#errorLabel"));
            sendReset("khongco@gmail.com");
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Email không hợp lệ".equals(visibleText("#errorLabel"))
                && !((Button) root().lookup("#sendButton")).isDisabled()));
    }

    @Test
    void resetGoesBackToLoginWithANoteAndTheAccountMustChangeItsPassword() throws Exception {
        showForgot();

        FxTestSupport.onFx(() -> {
            sendReset("an.nguyen@gmail.com");
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> root().lookup("#loginButton") != null
                && visibleText("#noticeLabel").startsWith("Đã gửi mật khẩu mới tới an***@gmail.com.")));
        AuthApi.Profile profile = AuthApi.login("an_nguyen", MockAuth.RESET_PASSWORD)
                .get(2, TimeUnit.SECONDS).profile();
        assertTrue(profile.mustChangePassword());
    }

    @Test
    void aMailFailureShowsTheServerTextAndCanBeRetried() throws Exception {
        mock().handle("RESET_PASSWORD", p -> {
            throw new ServerException("UNAVAILABLE", "Không gửi được email, thử lại sau");
        });
        showForgot();

        FxTestSupport.onFx(() -> {
            sendReset("an.nguyen@gmail.com");
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Không gửi được email, thử lại sau".equals(visibleText("#errorLabel"))
                && !((Button) root().lookup("#sendButton")).isDisabled()
                && !root().lookup("#backLink").isDisabled()));
    }

    // ---- S04 AI panel ----

    @Test
    void aSuggestionGoesIntoTheComposerWithoutBeingSent() throws Exception {
        showChats();
        String lastBefore = FxTestSupport.onFx(() -> last(bubbles()));

        FxTestSupport.onFx(() -> {
            assertEquals(0, cards().size());
            fire("#suggestButton");
            return null;
        });
        assertTrue(FxTestSupport.waitFor(() -> cards().size() == 3));

        FxTestSupport.onFx(() -> {
            assertEquals("Tạo gợi ý khác", ((Button) root().lookup("#suggestButton")).getText());
            cards().get(0).fire();
            assertEquals(SampleData.AI_SUGGESTIONS.get(0), composer().getText());
            return null;
        });
        Thread.sleep(200);
        FxTestSupport.onFx(() -> {
            assertEquals(lastBefore, last(bubbles()));
            return null;
        });
    }

    @Test
    void rewriteIsOffForABlankDraftAndItsResultReplacesTheDraft() throws Exception {
        showChats();

        FxTestSupport.onFx(() -> {
            ((ToggleButton) root().lookup("#rewriteTab")).fire();
            assertTrue(root().lookup("#rewritePane").isVisible());
            assertTrue(root().lookup("#rewriteButton").isDisabled());
            composer().setText("gửi lại file nhé");
            assertFalse(root().lookup("#rewriteButton").isDisabled());
            styleButton("Lịch sự hơn").fire();
            fire("#rewriteButton");
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> root().lookup("#rewriteResult").isVisible()));
        FxTestSupport.onFx(() -> {
            assertEquals("gửi lại file nhé", ((Label) root().lookup("#originalLabel")).getText());
            assertEquals("Bạn ơi, gửi lại file nhé Cảm ơn bạn nhiều!",
                    ((Label) root().lookup("#rewrittenLabel")).getText());
            fire("#useRewriteButton");
            assertEquals("Bạn ơi, gửi lại file nhé Cảm ơn bạn nhiều!", composer().getText());
            return null;
        });
    }

    @Test
    void anAiFailureShowsTheServerTextAndUnlocksThePanel() throws Exception {
        mock().handle("LLM_SUGGEST", p -> {
            throw new ServerException("UNAVAILABLE", "Trợ lý AI chưa phản hồi, thử lại sau.");
        });
        showChats();

        FxTestSupport.onFx(() -> {
            fire("#suggestButton");
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Trợ lý AI chưa phản hồi, thử lại sau.".equals(visibleText("#aiStatus"))
                && !root().lookup("#suggestButton").isDisabled()));
        FxTestSupport.onFx(() -> {
            assertTrue(root().lookup("#aiStatus").getStyleClass().contains("error-text"));
            assertEquals(0, cards().size());
            return null;
        });
    }

    @Test
    void thePanelClosesAndOpensAgain() throws Exception {
        showChats();

        FxTestSupport.onFx(() -> {
            Node panel = root().lookup("#aiPanel");
            ToggleButton toggle = (ToggleButton) root().lookup("#aiToggle");
            assertTrue(panel.isVisible() && toggle.isSelected());
            button(panel, null).fire();
            assertFalse(panel.isVisible() || panel.isManaged() || toggle.isSelected());
            toggle.fire();
            assertTrue(panel.isVisible() && panel.isManaged());
            return null;
        });
    }

    // ---- D02 ----

    @Test
    void reportingIsOffForSomeoneWhoNeverWrote() throws Exception {
        showChats();
        long minh = FriendApi.friends().get(2, TimeUnit.SECONDS).stream()
                .filter(f -> f.fullName().equals("Võ Minh")).findFirst().orElseThrow().userId();

        FxTestSupport.onFx(() -> {
            assertFalse(menuItem("Báo cáo spam…").isDisable());
            Navigator.showChat(minh);
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Võ Minh".equals(visibleText("#peerNameLabel"))
                && menuItem("Báo cáo spam…").isDisable()));
    }

    @Test
    void aReportWithBlockLocksTheComposer() throws Exception {
        showChats();

        Parent dialog = FxTestSupport.onFx(() -> {
            menuItem("Báo cáo spam…").fire();
            Parent d = lastDialog();
            assertEquals("Báo cáo " + BICH + " tới quản trị viên. Người này không được thông báo.",
                    ((Label) d.lookup("#subtitleLabel")).getText());
            assertTrue(d.lookup("#sendButton").isDisabled());
            reasons(d).get(3).setSelected(true);
            assertFalse(d.lookup("#sendButton").isDisabled());
            ((CheckBox) d.lookup("#blockBox")).setSelected(true);
            ((Button) d.lookup("#sendButton")).fire();
            return d;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Đã gửi báo cáo và chặn người này."
                .equals(((Label) dialog.lookup("#doneLabel")).getText())
                && !dialog.lookup("#sendButton").isVisible()
                && root().lookup("#blockedBar").isVisible()));
        assertTrue(row(BICH).blockedByMe());
    }

    @Test
    void aSecondReportWhileTheFirstIsPendingShowsTheServerText() throws Exception {
        showChats();
        report();

        Parent dialog = FxTestSupport.onFx(() -> {
            lastStage().close();
            menuItem("Báo cáo spam…").fire();
            Parent d = lastDialog();
            reasons(d).get(0).setSelected(true);
            ((Button) d.lookup("#sendButton")).fire();
            return d;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Bạn đã báo cáo người này, báo cáo đang chờ xử lý."
                .equals(((Label) dialog.lookup("#errorLabel")).getText())
                && dialog.lookup("#errorLabel").isVisible()
                && !dialog.lookup("#sendButton").isDisabled()));
        assertFalse(row(BICH).blockedByMe());
    }

    // ---- helpers ----

    /** Files a report without block from the open chat and waits for the success state. */
    private void report() throws Exception {
        Parent dialog = FxTestSupport.onFx(() -> {
            menuItem("Báo cáo spam…").fire();
            Parent d = lastDialog();
            reasons(d).get(0).setSelected(true);
            ((Button) d.lookup("#sendButton")).fire();
            return d;
        });
        assertTrue(FxTestSupport.waitFor(() -> dialog.lookup("#doneBox").isVisible()));
    }

    private static MockServerConnection mock() {
        return (MockServerConnection) AppSession.connection();
    }

    private static Conversation row(String fullName) throws Exception {
        return ChatApi.conversations().get(2, TimeUnit.SECONDS).stream()
                .filter(c -> c.peer().fullName().equals(fullName))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no conversation with " + fullName));
    }

    private void showForgot() throws Exception {
        FxTestSupport.onFx(() -> {
            Navigator.showAuth("ForgotPasswordView");
            return null;
        });
    }

    private void sendReset(String email) {
        ((TextField) root().lookup("#emailField")).setText(email);
        fire("#sendButton");
    }

    /** Opens S04 from the rail and waits for the newest chat (Trần Thị Bích) to load. */
    private void showChats() throws Exception {
        FxTestSupport.onFx(() -> {
            Navigator.showMain("ChatView");
            return null;
        });
        assertTrue(FxTestSupport.waitFor(() -> BICH.equals(visibleText("#peerNameLabel")) && bubbles().size() == 50));
    }

    private Parent root() {
        return stage.getScene().getRoot();
    }

    private void fire(String id) {
        ((ButtonBase) root().lookup(id)).fire();
    }

    /** The label's text, or {@code null} while it is hidden. */
    private String visibleText(String id) {
        Label label = (Label) root().lookup(id);
        return label != null && label.isVisible() ? label.getText() : null;
    }

    private TextArea composer() {
        return (TextArea) root().lookup("#composerField");
    }

    private List<Button> cards() {
        return ((VBox) root().lookup("#suggestionBox")).getChildren().stream().map(n -> (Button) n).toList();
    }

    private ToggleButton styleButton(String text) {
        return root().lookup("#rewritePane").lookupAll(".toggle-button").stream()
                .map(n -> (ToggleButton) n)
                .filter(b -> text.equals(b.getText()))
                .findFirst().orElseThrow();
    }

    private List<String> bubbles() {
        Node messages = ((ScrollPane) root().lookup("#messageScroll")).getContent();
        return messages.lookupAll(".bubble").stream()
                .map(n -> ((TextFlow) n).getChildren().stream()
                        .map(t -> ((Text) t).getText())
                        .collect(Collectors.joining()))
                .toList();
    }

    private MenuItem menuItem(String text) {
        return ((MenuButton) root().lookup("#chatMenu")).getItems().stream()
                .filter(i -> text.equals(i.getText()))
                .findFirst().orElseThrow();
    }

    private static Stage lastStage() {
        return (Stage) Window.getWindows().get(Window.getWindows().size() - 1);
    }

    private static Parent lastDialog() {
        return lastStage().getScene().getRoot();
    }

    private static List<CheckBox> reasons(Parent dialog) {
        return ((VBox) dialog.lookup("#reasonBox")).getChildren().stream().map(n -> (CheckBox) n).toList();
    }

    /** The first button under {@code parent} with this text; {@code null} text = an icon-only button. */
    private static ButtonBase button(Node parent, String text) {
        return parent.lookupAll(".button").stream()
                .filter(n -> n instanceof ButtonBase b && (text == null ? b.getText() == null || b.getText().isEmpty()
                        : text.equals(b.getText())))
                .map(n -> (ButtonBase) n)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no button \"" + text + "\""));
    }

    private static String last(List<String> items) {
        return items.get(items.size() - 1);
    }
}
