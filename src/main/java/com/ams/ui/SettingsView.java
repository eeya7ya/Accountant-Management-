package com.ams.ui;

import com.ams.config.AppConfig;
import com.ams.dao.TenantDao;
import com.ams.domain.Session;
import com.ams.domain.Tenant;
import com.ams.i18n.I18n;
import com.ams.service.EmailService;
import jakarta.mail.MessagingException;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;

public class SettingsView extends VBox {

    private final TenantDao tenantDao = new TenantDao();

    private TextField nameField;
    private TextField countryField;
    private TextField currencyField;
    private TextField gstField;
    private TextField trnField;

    public SettingsView() {
        setSpacing(16);

        TitledPane company = new TitledPane(I18n.t("settings.company"), companyForm());
        TitledPane email = new TitledPane(I18n.t("settings.email"), emailForm());
        TitledPane gateway = new TitledPane(I18n.t("settings.gateway"), gatewayForm());
        TitledPane pos = new TitledPane(I18n.t("settings.pos"), posForm());
        company.setExpanded(true);

        getChildren().addAll(company, email, gateway, pos);
    }

    private VBox companyForm() {
        GridPane g = grid();
        var t = Session.tenant();
        int r = 0;

        nameField = editable(t == null ? "" : t.name);
        countryField = editable(t == null ? "" : t.country);
        currencyField = editable(t == null ? "" : t.currency);
        gstField = editable(t == null || t.gstPercent == null ? "" : t.gstPercent.toPlainString());
        trnField = editable(t == null || t.trn == null ? "" : t.trn);

        g.addRow(r++, new Label("Name"), nameField);
        g.addRow(r++, new Label("Country"), countryField);
        g.addRow(r++, new Label("Currency"), currencyField);
        g.addRow(r++, new Label("GST %"), gstField);
        g.addRow(r++, new Label("TRN"), trnField);

        Button save = new Button(I18n.t("action.save"));
        save.getStyleClass().add("btn-primary");
        save.setOnAction(e -> saveCompany());

        Label hint = new Label("(Email/Gateway/POS values live in application.properties.)");

        VBox box = new VBox(8, g, save, hint);
        box.setPadding(new Insets(0, 0, 8, 0));
        return box;
    }

    private void saveCompany() {
        Tenant t = Session.tenant();
        if (t == null) {
            new Alert(Alert.AlertType.ERROR, "No active tenant").showAndWait();
            return;
        }
        try {
            t.name = nameField.getText().trim();
            t.country = countryField.getText().trim();
            t.currency = currencyField.getText().trim();
            t.trn = trnField.getText().trim().isEmpty() ? null : trnField.getText().trim();
            String gst = gstField.getText().trim();
            t.gstPercent = gst.isEmpty() ? BigDecimal.ZERO : new BigDecimal(gst);

            tenantDao.update(t);
            new Alert(Alert.AlertType.INFORMATION, I18n.t("msg.saved")).showAndWait();
        } catch (NumberFormatException ex) {
            new Alert(Alert.AlertType.ERROR, "GST % must be a number").showAndWait();
        } catch (RuntimeException ex) {
            new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait();
        }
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

    private static TextField editable(String v) {
        TextField t = new TextField(v);
        t.setPrefColumnCount(28);
        return t;
    }

    private static TextField readOnly(String v) {
        TextField t = new TextField(v);
        t.setEditable(false);
        t.setPrefColumnCount(28);
        return t;
    }
}
