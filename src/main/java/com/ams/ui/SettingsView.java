package com.ams.ui;

import com.ams.config.AppConfig;
import com.ams.i18n.I18n;
import com.ams.service.EmailService;
import jakarta.mail.MessagingException;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class SettingsView extends VBox {

    public SettingsView() {
        setSpacing(16);

        TitledPane email = new TitledPane(I18n.t("settings.email"), emailForm());
        TitledPane gateway = new TitledPane(I18n.t("settings.gateway"), gatewayForm());
        TitledPane pos = new TitledPane(I18n.t("settings.pos"), posForm());
        email.setExpanded(true);

        Label hint = new Label(I18n.t("settings.company_hint"));
        hint.setStyle("-fx-text-fill: #6b7280;");

        getChildren().addAll(hint, email, gateway, pos);
    }

    private GridPane emailForm() {
        GridPane g = grid();
        AppConfig c = AppConfig.get();
        int r = 0;
        g.addRow(r++, new Label("Enabled"), readOnly(String.valueOf(c.b("mail.enabled", false))));
        g.addRow(r++, new Label("Host"), readOnly(c.s("mail.host", "")));
        g.addRow(r++, new Label("From"), readOnly(c.s("mail.from", "")));

        TextField testTo = new TextField(); testTo.setPromptText("test@example.com");
        Button send = new Button("Send test");
        send.setOnAction(e -> {
            try {
                new EmailService().send(testTo.getText().trim(), "AMS test", "<b>Hello from AMS</b>");
                new Alert(Alert.AlertType.INFORMATION, I18n.t("msg.saved")).showAndWait();
            } catch (MessagingException ex) {
                new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait();
            }
        });
        g.addRow(r++, new Label("Test"), new HBox(8, testTo, send));
        return g;
    }

    private GridPane gatewayForm() {
        GridPane g = grid();
        AppConfig c = AppConfig.get();
        int r = 0;
        g.addRow(r++, new Label("Provider"), readOnly(c.s("payment.gateway", "none")));
        g.addRow(r++, new Label("Stripe currency"), readOnly(c.s("payment.stripe.currency", "")));
        g.add(new Label("(Set credentials in application.properties.)"), 0, r, 2, 1);
        return g;
    }

    private GridPane posForm() {
        GridPane g = grid();
        AppConfig c = AppConfig.get();
        int r = 0;
        g.addRow(r++, new Label("Mode"), readOnly(c.s("pos.mode", "")));
        g.addRow(r++, new Label("Watch folder"), readOnly(c.s("pos.csv.watchFolder", "")));
        g.addRow(r++, new Label("Poll seconds"), readOnly(c.s("pos.poll.intervalSeconds", "")));
        return g;
    }

    private static GridPane grid() {
        GridPane g = new GridPane();
        g.setHgap(8); g.setVgap(8);
        g.setPadding(new Insets(12));
        return g;
    }

    private static TextField readOnly(String v) {
        TextField t = new TextField(v);
        t.setEditable(false);
        t.setPrefColumnCount(28);
        return t;
    }
}
