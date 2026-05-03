package com.ams.ui;

import com.ams.config.AppConfig;
import com.ams.domain.Client;
import com.ams.domain.Invoice;
import com.ams.domain.InvoiceLine;
import com.ams.i18n.I18n;
import com.ams.money.Money;
import com.ams.service.ClientService;
import com.ams.service.InvoiceService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class InvoicesView extends VBox {

    private final InvoiceService service = new InvoiceService();
    private final ClientService clients = new ClientService();
    private final TableView<Invoice> table = new TableView<>();

    public InvoicesView() {
        setSpacing(12);

        Button add = new Button(I18n.t("action.new"));
        add.getStyleClass().add("btn-primary");
        add.setOnAction(e -> openEditor(new Invoice()));

        Button edit = new Button(I18n.t("action.edit"));
        edit.setOnAction(e -> {
            Invoice s = table.getSelectionModel().getSelectedItem();
            if (s != null) openEditor(service.byId(s.id));
        });

        Button refresh = new Button(I18n.t("action.refresh"));
        refresh.setOnAction(e -> refresh());

        HBox bar = new HBox(8, add, edit, refresh);
        bar.setPadding(new Insets(0, 0, 8, 0));
        getChildren().add(bar);

        TableColumn<Invoice, String> num = col(I18n.t("invoice.number"), i -> i.number);
        TableColumn<Invoice, String> date = col(I18n.t("invoice.issue_date"), i -> i.issueDate.toString());
        TableColumn<Invoice, String> due = col(I18n.t("invoice.due_date"), i -> i.dueDate == null ? "" : i.dueDate.toString());
        TableColumn<Invoice, String> total = col(I18n.t("invoice.total"), i -> Money.of(i.total).formatted(I18n.locale()));
        TableColumn<Invoice, String> paid = col(I18n.t("invoice.paid"), i -> Money.of(i.paidAmount == null ? BigDecimal.ZERO : i.paidAmount).formatted(I18n.locale()));
        TableColumn<Invoice, String> status = col(I18n.t("invoice.status"), i -> i.status.name());
        table.getColumns().setAll(num, date, due, total, paid, status);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);
        getChildren().add(table);

        refresh();
    }

    private void refresh() {
        var data = FXCollections.observableArrayList(service.list(null));
        javafx.application.Platform.runLater(() -> {
            table.setItems(data);
            table.refresh();
        });
    }

    private static TableColumn<Invoice, String> col(String title, java.util.function.Function<Invoice, String> v) {
        TableColumn<Invoice, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new SimpleStringProperty(v.apply(cd.getValue())));
        return c;
    }

    private void openEditor(Invoice inv) {
        Dialog<Invoice> dlg = new Dialog<>();
        dlg.setTitle(I18n.t("nav.invoices"));
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.getDialogPane().setPrefWidth(900);

        ComboBox<Client> clientBox = new ComboBox<>(FXCollections.observableArrayList(clients.list(null)));
        clientBox.setConverter(new StringConverter<>() {
            @Override public String toString(Client c) { return c == null ? "" : c.code + " - " + c.name; }
            @Override public Client fromString(String s) { return null; }
        });
        if (inv.clientId > 0) {
            clientBox.getItems().stream().filter(c -> c.id == inv.clientId).findFirst().ifPresent(clientBox::setValue);
        }

        DatePicker issue = new DatePicker(inv.issueDate == null ? LocalDate.now() : inv.issueDate);
        DatePicker due = new DatePicker(inv.dueDate);

        TextField number = new TextField(inv.number == null ? "" : inv.number);
        number.setPromptText("auto");

        TextField taxPct = new TextField(inv.taxPercent == null
                ? AppConfig.get().s("app.tax.gstPercent", "16.00")
                : inv.taxPercent.toPlainString());
        TextField discount = new TextField(inv.discountAmount == null ? "0" : inv.discountAmount.toPlainString());

        TableView<InvoiceLine> linesTable = new TableView<>(FXCollections.observableArrayList(inv.lines));
        linesTable.setEditable(true);

        TableColumn<InvoiceLine, String> desc = new TableColumn<>(I18n.t("invoice.line.desc"));
        desc.setCellValueFactory(cd -> new SimpleStringProperty(safe(cd.getValue().description)));
        desc.setCellFactory(TextFieldTableCell.forTableColumn());
        desc.setOnEditCommit(e -> e.getRowValue().description = e.getNewValue());

        TableColumn<InvoiceLine, String> qty = new TableColumn<>(I18n.t("invoice.line.qty"));
        qty.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().quantity.toPlainString()));
        qty.setCellFactory(TextFieldTableCell.forTableColumn());
        qty.setOnEditCommit(e -> { e.getRowValue().quantity = new BigDecimal(e.getNewValue()); });

        TableColumn<InvoiceLine, String> price = new TableColumn<>(I18n.t("invoice.line.price"));
        price.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().unitPrice.toPlainString()));
        price.setCellFactory(TextFieldTableCell.forTableColumn());
        price.setOnEditCommit(e -> { e.getRowValue().unitPrice = new BigDecimal(e.getNewValue()); });

        TableColumn<InvoiceLine, String> ltot = new TableColumn<>(I18n.t("invoice.line.total"));
        ltot.setCellValueFactory(cd -> new SimpleStringProperty(
                cd.getValue().quantity.multiply(cd.getValue().unitPrice).toPlainString()));

        linesTable.getColumns().addAll(java.util.List.of(desc, qty, price, ltot));
        linesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_LAST_COLUMN);
        linesTable.setPrefHeight(240);

        Button addLine = new Button(I18n.t("invoice.add_line"));
        addLine.setOnAction(e -> {
            InvoiceLine l = new InvoiceLine();
            linesTable.getItems().add(l);
        });

        GridPane g = new GridPane();
        g.setHgap(8); g.setVgap(8); g.setPadding(new Insets(12));
        int r = 0;
        g.addRow(r++, new Label(I18n.t("invoice.client")), clientBox);
        g.addRow(r++, new Label(I18n.t("invoice.number")), number);
        g.addRow(r++, new Label(I18n.t("invoice.issue_date")), issue);
        g.addRow(r++, new Label(I18n.t("invoice.due_date")), due);
        g.addRow(r++, new Label(I18n.t("invoice.tax") + " %"), taxPct);
        g.addRow(r++, new Label("Discount"), discount);

        VBox content = new VBox(8, g, addLine, linesTable);
        dlg.getDialogPane().setContent(content);

        dlg.setResultConverter(bt -> {
            if (bt != ButtonType.OK) return null;
            if (clientBox.getValue() == null) {
                new Alert(Alert.AlertType.ERROR, I18n.t("invoice.client")).showAndWait();
                return null;
            }
            inv.clientId = clientBox.getValue().id;
            inv.number = number.getText().isBlank() ? null : number.getText().trim();
            inv.issueDate = issue.getValue();
            inv.dueDate = due.getValue();
            inv.taxPercent = new BigDecimal(taxPct.getText().trim());
            inv.discountAmount = new BigDecimal(discount.getText().trim());
            inv.lines = new java.util.ArrayList<>(linesTable.getItems());
            inv.status = inv.status == null ? Invoice.Status.ISSUED : (inv.status == Invoice.Status.DRAFT ? Invoice.Status.ISSUED : inv.status);
            return inv;
        });

        dlg.showAndWait().ifPresent(s -> { service.save(s); refresh(); });
    }

    private static String safe(String s) { return s == null ? "" : s; }
}
