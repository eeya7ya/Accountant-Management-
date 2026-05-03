package com.ams.ui;

import com.ams.domain.Client;
import com.ams.domain.Invoice;
import com.ams.domain.Payment;
import com.ams.i18n.I18n;
import com.ams.money.Money;
import com.ams.payment.GatewayCharge;
import com.ams.service.ClientService;
import com.ams.service.InvoiceService;
import com.ams.service.PaymentService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

import java.math.BigDecimal;

public class PaymentsView extends VBox {

    private final PaymentService service = new PaymentService();
    private final ClientService clients = new ClientService();
    private final InvoiceService invoices = new InvoiceService();
    private final TableView<Payment> table = new TableView<>();

    public PaymentsView() {
        setSpacing(12);

        Button add = new Button(I18n.t("action.pay"));
        add.getStyleClass().add("btn-primary");
        add.setOnAction(e -> openDialog());

        Button refresh = new Button(I18n.t("action.refresh"));
        refresh.setOnAction(e -> refresh());

        HBox bar = new HBox(8, add, refresh);
        bar.setPadding(new Insets(0, 0, 8, 0));
        getChildren().add(bar);

        TableColumn<Payment, String> date = col(I18n.t("payment.date"), p -> p.paidAt == null ? "" : p.paidAt.toLocalDate().toString());
        TableColumn<Payment, String> amt  = col(I18n.t("payment.amount"), p -> Money.of(p.amount).formatted(I18n.locale()));
        TableColumn<Payment, String> meth = col(I18n.t("payment.method"), p -> p.method.name());
        TableColumn<Payment, String> ref  = col(I18n.t("payment.reference"), p -> p.reference == null ? "" : p.reference);
        TableColumn<Payment, String> st   = col(I18n.t("payment.status"), p -> p.status.name());
        table.getColumns().setAll(date, amt, meth, ref, st);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);
        getChildren().add(table);

        refresh();
    }

    private static TableColumn<Payment, String> col(String title, java.util.function.Function<Payment, String> v) {
        TableColumn<Payment, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new SimpleStringProperty(v.apply(cd.getValue())));
        return c;
    }

    private void refresh() {
        table.setItems(FXCollections.observableArrayList(service.list(null)));
    }

    private void openDialog() {
        Dialog<Payment> dlg = new Dialog<>();
        dlg.setTitle(I18n.t("action.pay"));
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<Client> clientBox = new ComboBox<>(FXCollections.observableArrayList(clients.list(null)));
        clientBox.setConverter(new StringConverter<>() {
            @Override public String toString(Client c) { return c == null ? "" : c.code + " - " + c.name; }
            @Override public Client fromString(String s) { return null; }
        });

        ComboBox<Invoice> invBox = new ComboBox<>();
        invBox.setConverter(new StringConverter<>() {
            @Override public String toString(Invoice i) {
                return i == null ? "" : i.number + "  " + Money.of(i.total).formatted(I18n.locale());
            }
            @Override public Invoice fromString(String s) { return null; }
        });

        clientBox.valueProperty().addListener((o, a, b) -> {
            if (b == null) invBox.getItems().clear();
            else invBox.setItems(FXCollections.observableArrayList(invoices.list(b.id)));
        });

        TextField amount = new TextField();
        amount.setPromptText("0.000");

        ComboBox<Payment.Method> method = new ComboBox<>(FXCollections.observableArrayList(Payment.Method.values()));
        method.getSelectionModel().select(Payment.Method.CASH);

        TextField reference = new TextField();
        TextField notes = new TextField();
        TextField cardToken = new TextField();
        cardToken.setPromptText("Stripe pm_token (CARD only)");

        GridPane g = new GridPane();
        g.setHgap(8); g.setVgap(8); g.setPadding(new Insets(12));
        int r = 0;
        g.addRow(r++, new Label(I18n.t("invoice.client")), clientBox);
        g.addRow(r++, new Label(I18n.t("nav.invoices")), invBox);
        g.addRow(r++, new Label(I18n.t("payment.amount")), amount);
        g.addRow(r++, new Label(I18n.t("payment.method")), method);
        g.addRow(r++, new Label(I18n.t("payment.reference")), reference);
        g.addRow(r++, new Label("Card token"), cardToken);
        g.addRow(r++, new Label("Notes"), notes);
        dlg.getDialogPane().setContent(g);

        dlg.setResultConverter(bt -> {
            if (bt != ButtonType.OK) return null;
            if (clientBox.getValue() == null) return null;
            BigDecimal amt = new BigDecimal(amount.getText().trim());
            Long invId = invBox.getValue() == null ? null : invBox.getValue().id;
            Payment p;
            switch (method.getValue()) {
                case CARD -> {
                    GatewayCharge ch = new GatewayCharge()
                            .withCurrency("JOD")
                            .withDescription("Invoice " + (invBox.getValue() != null ? invBox.getValue().number : ""))
                            .withEmail(clientBox.getValue().email)
                            .withToken(cardToken.getText().isBlank() ? null : cardToken.getText().trim());
                    p = service.chargeCard(clientBox.getValue().id, invId, amt, ch);
                }
                case BANK_TRANSFER -> p = service.recordBankTransfer(clientBox.getValue().id, invId, amt, reference.getText(), notes.getText());
                default -> p = service.recordCash(clientBox.getValue().id, invId, amt, reference.getText(), notes.getText());
            }
            return p;
        });

        dlg.showAndWait().ifPresent(p -> {
            if (p.status == Payment.Status.FAILED) {
                new Alert(Alert.AlertType.ERROR, "Payment failed: " + (p.notes == null ? "" : p.notes)).showAndWait();
            }
            refresh();
        });
    }
}
