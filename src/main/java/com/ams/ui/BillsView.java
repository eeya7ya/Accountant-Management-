package com.ams.ui;

import com.ams.domain.Bill;
import com.ams.domain.BillLine;
import com.ams.domain.Vendor;
import com.ams.i18n.I18n;
import com.ams.money.Money;
import com.ams.service.BillService;
import com.ams.service.VendorService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.LocalDate;

public class BillsView extends VBox {

    private final BillService service = new BillService();
    private final VendorService vendors = new VendorService();
    private final TableView<Bill> table = new TableView<>();

    public BillsView() {
        setSpacing(12);

        Button add = new Button(I18n.t("action.new"));
        add.getStyleClass().add("btn-primary");
        add.setOnAction(e -> openEditor(new Bill()));

        Button edit = new Button(I18n.t("action.edit"));
        edit.setOnAction(e -> {
            Bill s = table.getSelectionModel().getSelectedItem();
            if (s != null) openEditor(service.byId(s.id));
        });

        Button refresh = new Button(I18n.t("action.refresh"));
        refresh.setOnAction(e -> refresh());

        HBox bar = new HBox(8, add, edit, refresh);
        bar.setPadding(new Insets(0, 0, 8, 0));
        getChildren().add(bar);

        table.getColumns().setAll(
                col(I18n.t("bill.number"), b -> b.number),
                col(I18n.t("bill.issue_date"), b -> b.issueDate == null ? "" : b.issueDate.toString()),
                col(I18n.t("bill.due_date"),   b -> b.dueDate == null ? "" : b.dueDate.toString()),
                col(I18n.t("bill.total"), b -> Money.of(nz(b.total)).formatted(I18n.locale())),
                col(I18n.t("bill.paid"),  b -> Money.of(nz(b.paidAmount)).formatted(I18n.locale())),
                col(I18n.t("bill.status"), b -> b.status == null ? "" : b.status.name()));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);
        getChildren().add(table);

        refresh();
    }

    private void refresh() {
        table.setItems(FXCollections.observableArrayList(service.list()));
    }

    private static TableColumn<Bill, String> col(String title, java.util.function.Function<Bill, String> v) {
        TableColumn<Bill, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new SimpleStringProperty(safe(v.apply(cd.getValue()))));
        return c;
    }

    private static String safe(String s) { return s == null ? "" : s; }
    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }

    private void openEditor(Bill bill) {
        if (bill == null) bill = new Bill();
        Bill b = bill;
        Dialog<Bill> dlg = new Dialog<>();
        dlg.setTitle(I18n.t("nav.bills"));
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.getDialogPane().setPrefWidth(900);

        ComboBox<Vendor> vendorBox = new ComboBox<>(FXCollections.observableArrayList(vendors.list(null)));
        vendorBox.setConverter(new StringConverter<>() {
            @Override public String toString(Vendor v) { return v == null ? "" : v.code + " - " + v.name; }
            @Override public Vendor fromString(String s) { return null; }
        });
        if (b.vendorId > 0) {
            vendorBox.getItems().stream().filter(v -> v.id == b.vendorId).findFirst().ifPresent(vendorBox::setValue);
        }

        DatePicker issue = new DatePicker(b.issueDate == null ? LocalDate.now() : b.issueDate);
        DatePicker due = new DatePicker(b.dueDate);
        TextField number = new TextField(safe(b.number));
        TextField taxPct = new TextField(b.taxPercent == null ? "16.00" : b.taxPercent.toPlainString());
        TextField paid   = new TextField(b.paidAmount == null ? "0" : b.paidAmount.toPlainString());

        TableView<BillLine> linesTable = new TableView<>(FXCollections.observableArrayList(b.lines));
        linesTable.setEditable(true);

        TableColumn<BillLine, String> desc = new TableColumn<>(I18n.t("invoice.line.desc"));
        desc.setCellValueFactory(cd -> new SimpleStringProperty(safe(cd.getValue().description)));
        desc.setCellFactory(TextFieldTableCell.forTableColumn());
        desc.setOnEditCommit(e -> e.getRowValue().description = e.getNewValue());

        TableColumn<BillLine, String> qty = new TableColumn<>(I18n.t("invoice.line.qty"));
        qty.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().quantity == null ? "1" : cd.getValue().quantity.toPlainString()));
        qty.setCellFactory(TextFieldTableCell.forTableColumn());
        qty.setOnEditCommit(e -> e.getRowValue().quantity = new BigDecimal(e.getNewValue()));

        TableColumn<BillLine, String> price = new TableColumn<>(I18n.t("invoice.line.price"));
        price.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().unitPrice == null ? "0" : cd.getValue().unitPrice.toPlainString()));
        price.setCellFactory(TextFieldTableCell.forTableColumn());
        price.setOnEditCommit(e -> e.getRowValue().unitPrice = new BigDecimal(e.getNewValue()));

        TableColumn<BillLine, String> ltot = new TableColumn<>(I18n.t("invoice.line.total"));
        ltot.setCellValueFactory(cd -> new SimpleStringProperty(
                nz(cd.getValue().quantity).multiply(nz(cd.getValue().unitPrice)).toPlainString()));

        linesTable.getColumns().addAll(java.util.List.of(desc, qty, price, ltot));
        linesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_LAST_COLUMN);
        linesTable.setPrefHeight(220);

        Button addLine = new Button(I18n.t("invoice.add_line"));
        addLine.setOnAction(e -> linesTable.getItems().add(new BillLine()));

        GridPane g = new GridPane();
        g.setHgap(8); g.setVgap(8); g.setPadding(new Insets(12));
        int r = 0;
        g.addRow(r++, new Label(I18n.t("bill.vendor")), vendorBox);
        g.addRow(r++, new Label(I18n.t("bill.number")), number);
        g.addRow(r++, new Label(I18n.t("bill.issue_date")), issue);
        g.addRow(r++, new Label(I18n.t("bill.due_date")), due);
        g.addRow(r++, new Label(I18n.t("bill.tax") + " %"), taxPct);
        g.addRow(r++, new Label(I18n.t("bill.paid")), paid);

        VBox content = new VBox(8, g, addLine, linesTable);
        dlg.getDialogPane().setContent(content);

        dlg.setResultConverter(bt -> {
            if (bt != ButtonType.OK) return null;
            if (vendorBox.getValue() == null) {
                new Alert(Alert.AlertType.ERROR, I18n.t("bill.vendor")).showAndWait();
                return null;
            }
            b.vendorId = vendorBox.getValue().id;
            b.number = number.getText().trim();
            b.issueDate = issue.getValue();
            b.dueDate = due.getValue();
            b.taxPercent = new BigDecimal(taxPct.getText().trim());
            b.paidAmount = new BigDecimal(paid.getText().trim());
            b.lines = new java.util.ArrayList<>(linesTable.getItems());
            return b;
        });

        dlg.showAndWait().ifPresent(saved -> {
            try { service.save(saved); refresh(); }
            catch (RuntimeException ex) { new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait(); }
        });
    }
}
