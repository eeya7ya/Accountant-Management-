package com.ams.ui;

import com.ams.domain.Expense;
import com.ams.domain.ExpenseCategory;
import com.ams.domain.Vendor;
import com.ams.i18n.I18n;
import com.ams.money.Money;
import com.ams.service.ExpenseService;
import com.ams.service.VendorService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ExpensesView extends VBox {

    private final ExpenseService service = new ExpenseService();
    private final VendorService vendors = new VendorService();
    private final TableView<Expense> table = new TableView<>();

    public ExpensesView() {
        setSpacing(12);

        Button add = new Button(I18n.t("action.new"));
        add.getStyleClass().add("btn-primary");
        add.setOnAction(e -> openEditor(new Expense()));

        Button edit = new Button(I18n.t("action.edit"));
        edit.setOnAction(e -> {
            Expense s = table.getSelectionModel().getSelectedItem();
            if (s != null) openEditor(s);
        });

        Button del = new Button(I18n.t("action.delete"));
        del.setOnAction(e -> {
            Expense s = table.getSelectionModel().getSelectedItem();
            if (s == null) return;
            Alert a = new Alert(Alert.AlertType.CONFIRMATION, I18n.t("msg.confirm.delete"));
            a.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> { service.delete(s.id); refresh(); });
        });

        HBox bar = new HBox(8, add, edit, del);
        bar.setPadding(new Insets(0, 0, 8, 0));
        getChildren().add(bar);

        table.getColumns().setAll(
                col(I18n.t("expense.date"), e -> e.spentAt == null ? "" : e.spentAt.toString()),
                col(I18n.t("expense.category"), e -> e.categoryName),
                col(I18n.t("expense.vendor"),   e -> e.vendorName),
                col(I18n.t("expense.description"), e -> e.description),
                col(I18n.t("expense.amount"), e -> Money.of(e.amount == null ? BigDecimal.ZERO : e.amount).formatted(I18n.locale())),
                col(I18n.t("expense.method"), e -> e.paymentMethod == null ? "" : e.paymentMethod.name()),
                col(I18n.t("expense.reference"), e -> e.reference));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);
        getChildren().add(table);

        refresh();
    }

    private void refresh() {
        table.setItems(FXCollections.observableArrayList(service.list()));
    }

    private static TableColumn<Expense, String> col(String title, java.util.function.Function<Expense, String> v) {
        TableColumn<Expense, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new SimpleStringProperty(safe(v.apply(cd.getValue()))));
        return c;
    }

    private static String safe(String s) { return s == null ? "" : s; }

    private void openEditor(Expense exp) {
        Dialog<Expense> dlg = new Dialog<>();
        dlg.setTitle(I18n.t("nav.expenses"));
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        DatePicker date = new DatePicker(exp.spentAt == null ? LocalDate.now() : exp.spentAt);

        ComboBox<ExpenseCategory> catBox = new ComboBox<>(FXCollections.observableArrayList(service.categories()));
        catBox.setConverter(new StringConverter<>() {
            @Override public String toString(ExpenseCategory c) { return c == null ? "" : c.name; }
            @Override public ExpenseCategory fromString(String s) { return null; }
        });
        if (exp.categoryId != null) {
            catBox.getItems().stream().filter(c -> c.id == exp.categoryId).findFirst().ifPresent(catBox::setValue);
        }

        ComboBox<Vendor> vendorBox = new ComboBox<>(FXCollections.observableArrayList(vendors.list(null)));
        vendorBox.setConverter(new StringConverter<>() {
            @Override public String toString(Vendor v) { return v == null ? "" : v.name; }
            @Override public Vendor fromString(String s) { return null; }
        });
        if (exp.vendorId != null) {
            vendorBox.getItems().stream().filter(v -> v.id == exp.vendorId).findFirst().ifPresent(vendorBox::setValue);
        }

        TextField amount = new TextField(exp.amount == null ? "" : exp.amount.toPlainString());
        TextField description = new TextField(safe(exp.description));
        ComboBox<Expense.Method> method = new ComboBox<>(FXCollections.observableArrayList(Expense.Method.values()));
        method.setValue(exp.paymentMethod == null ? Expense.Method.CASH : exp.paymentMethod);
        TextField reference = new TextField(safe(exp.reference));

        GridPane g = new GridPane();
        g.setHgap(8); g.setVgap(8); g.setPadding(new Insets(12));
        int r = 0;
        g.addRow(r++, new Label(I18n.t("expense.date")), date);
        g.addRow(r++, new Label(I18n.t("expense.category")), catBox);
        g.addRow(r++, new Label(I18n.t("expense.vendor")), vendorBox);
        g.addRow(r++, new Label(I18n.t("expense.amount")), amount);
        g.addRow(r++, new Label(I18n.t("expense.description")), description);
        g.addRow(r++, new Label(I18n.t("expense.method")), method);
        g.addRow(r++, new Label(I18n.t("expense.reference")), reference);

        dlg.getDialogPane().setContent(g);
        dlg.setResultConverter(bt -> {
            if (bt != ButtonType.OK) return null;
            exp.spentAt = date.getValue();
            exp.categoryId = catBox.getValue() == null ? null : catBox.getValue().id;
            exp.vendorId   = vendorBox.getValue() == null ? null : vendorBox.getValue().id;
            try { exp.amount = new BigDecimal(amount.getText().trim()); }
            catch (NumberFormatException ex) {
                new Alert(Alert.AlertType.ERROR, "Amount must be a number").showAndWait();
                return null;
            }
            exp.description = description.getText().trim();
            exp.paymentMethod = method.getValue();
            exp.reference = reference.getText().trim();
            return exp;
        });

        dlg.showAndWait().ifPresent(saved -> {
            try { service.save(saved); refresh(); }
            catch (RuntimeException ex) { new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait(); }
        });
    }
}
