package com.ams.ui;

import com.ams.domain.Item;
import com.ams.i18n.I18n;
import com.ams.money.Money;
import com.ams.service.ItemService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;

import java.math.BigDecimal;

public class ItemsView extends VBox {

    private final ItemService service = new ItemService();
    private final TableView<Item> table = new TableView<>();
    private final TextField search = new TextField();

    public ItemsView() {
        setSpacing(12);
        buildToolbar();
        buildTable();
        refresh();
    }

    private void buildToolbar() {
        Button add = new Button(I18n.t("action.new"));
        add.getStyleClass().add("btn-primary");
        add.setOnAction(e -> openEditor(new Item()));

        Button edit = new Button(I18n.t("action.edit"));
        edit.setOnAction(e -> {
            Item s = table.getSelectionModel().getSelectedItem();
            if (s != null) openEditor(s);
        });

        Button del = new Button(I18n.t("action.delete"));
        del.setOnAction(e -> {
            Item s = table.getSelectionModel().getSelectedItem();
            if (s == null) return;
            Alert a = new Alert(Alert.AlertType.CONFIRMATION, I18n.t("msg.confirm.delete"));
            a.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
                service.deactivate(s.id);
                refresh();
            });
        });

        search.setPromptText(I18n.t("action.search"));
        search.textProperty().addListener((o, a, b) -> refresh());

        Region spacer = new Region();
        HBox bar = new HBox(8, add, edit, del, spacer, search);
        HBox.setHgrow(spacer, Priority.ALWAYS);
        bar.setPadding(new Insets(0, 0, 8, 0));
        getChildren().add(bar);
    }

    private void buildTable() {
        TableColumn<Item, String> sku = col(I18n.t("item.sku"),  i -> i.sku);
        TableColumn<Item, String> name = col(I18n.t("item.name"), i -> i.name);
        TableColumn<Item, String> type = col(I18n.t("item.type"), i -> i.type.name());
        TableColumn<Item, String> unit = col(I18n.t("item.unit"), i -> i.unit);
        TableColumn<Item, String> sale = col(I18n.t("item.sale_price"),
                i -> Money.of(i.salePrice).formatted(I18n.locale()));
        TableColumn<Item, String> buy  = col(I18n.t("item.purchase_price"),
                i -> Money.of(i.purchasePrice).formatted(I18n.locale()));
        TableColumn<Item, String> tax  = col(I18n.t("item.tax"),
                i -> i.taxPercent == null ? "" : i.taxPercent.toPlainString() + "%");

        table.getColumns().setAll(sku, name, type, unit, sale, buy, tax);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);
        getChildren().add(table);
    }

    private static TableColumn<Item, String> col(String title, java.util.function.Function<Item, String> v) {
        TableColumn<Item, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new SimpleStringProperty(safe(v.apply(cd.getValue()))));
        return c;
    }

    private static String safe(String s) { return s == null ? "" : s; }

    private void refresh() {
        table.setItems(FXCollections.observableArrayList(service.list(search.getText())));
    }

    private void openEditor(Item it) {
        Dialog<Item> dlg = new Dialog<>();
        dlg.setTitle(I18n.t("nav.items"));
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField sku = new TextField(safe(it.sku));
        TextField name = new TextField(safe(it.name));
        TextArea desc = new TextArea(safe(it.description)); desc.setPrefRowCount(3);
        ComboBox<Item.Type> type = new ComboBox<>(FXCollections.observableArrayList(Item.Type.values()));
        type.setValue(it.type);
        TextField unit = new TextField(safe(it.unit));
        TextField sale = new TextField(it.salePrice == null ? "0" : it.salePrice.toPlainString());
        TextField buy  = new TextField(it.purchasePrice == null ? "0" : it.purchasePrice.toPlainString());
        TextField tax  = new TextField(it.taxPercent == null ? "16.00" : it.taxPercent.toPlainString());

        GridPane g = new GridPane();
        g.setHgap(8); g.setVgap(8); g.setPadding(new Insets(12));
        int r = 0;
        g.addRow(r++, new Label(I18n.t("item.name")),  name);
        g.addRow(r++, new Label(I18n.t("item.sku")),   sku);
        g.addRow(r++, new Label(I18n.t("item.type")),  type);
        g.addRow(r++, new Label(I18n.t("item.unit")),  unit);
        g.addRow(r++, new Label(I18n.t("item.sale_price")),     sale);
        g.addRow(r++, new Label(I18n.t("item.purchase_price")), buy);
        g.addRow(r++, new Label(I18n.t("item.tax")),   tax);
        g.addRow(r++, new Label(I18n.t("item.description")), desc);

        dlg.getDialogPane().setContent(g);
        dlg.setResultConverter(bt -> {
            if (bt != ButtonType.OK) return null;
            it.sku = blank(sku.getText());
            it.name = name.getText().trim();
            it.description = blank(desc.getText());
            it.type = type.getValue() == null ? Item.Type.GOODS : type.getValue();
            it.unit = blank(unit.getText());
            it.salePrice = parse(sale.getText());
            it.purchasePrice = parse(buy.getText());
            it.taxPercent = parse(tax.getText());
            return it;
        });
        dlg.showAndWait().ifPresent(saved -> {
            try { service.save(saved); refresh(); }
            catch (RuntimeException ex) { new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait(); }
        });
    }

    private static String blank(String s) { return s == null || s.isBlank() ? null : s.trim(); }
    private static BigDecimal parse(String s) {
        if (s == null || s.isBlank()) return BigDecimal.ZERO;
        return new BigDecimal(s.trim());
    }
}
