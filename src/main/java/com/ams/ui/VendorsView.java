package com.ams.ui;

import com.ams.domain.Vendor;
import com.ams.i18n.I18n;
import com.ams.service.VendorService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class VendorsView extends VBox {

    private final VendorService service = new VendorService();
    private final TableView<Vendor> table = new TableView<>();
    private final TextField search = new TextField();

    public VendorsView() {
        setSpacing(12);
        Button add = new Button(I18n.t("action.new"));
        add.getStyleClass().add("btn-primary");
        add.setOnAction(e -> openEditor(new Vendor()));

        Button edit = new Button(I18n.t("action.edit"));
        edit.setOnAction(e -> {
            Vendor v = table.getSelectionModel().getSelectedItem();
            if (v != null) openEditor(v);
        });

        Button del = new Button(I18n.t("action.delete"));
        del.setOnAction(e -> {
            Vendor v = table.getSelectionModel().getSelectedItem();
            if (v == null) return;
            Alert a = new Alert(Alert.AlertType.CONFIRMATION, I18n.t("msg.confirm.delete"));
            a.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> { service.deactivate(v.id); refresh(); });
        });

        search.setPromptText(I18n.t("action.search"));
        search.textProperty().addListener((o, a, b) -> refresh());

        Region spacer = new Region();
        HBox bar = new HBox(8, add, edit, del, spacer, search);
        HBox.setHgrow(spacer, Priority.ALWAYS);
        bar.setPadding(new Insets(0, 0, 8, 0));
        getChildren().add(bar);

        table.getColumns().setAll(
                col(I18n.t("client.code"), v -> v.code),
                col(I18n.t("client.name"), v -> v.name),
                col(I18n.t("client.trn"),  v -> v.trn),
                col(I18n.t("client.contact"), v -> v.contactName),
                col(I18n.t("client.phone"), v -> v.phone),
                col(I18n.t("client.email"), v -> v.email),
                col(I18n.t("client.city"),  v -> v.city));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);
        getChildren().add(table);

        refresh();
    }

    private void refresh() {
        table.setItems(FXCollections.observableArrayList(service.list(search.getText())));
    }

    private static TableColumn<Vendor, String> col(String title, java.util.function.Function<Vendor, String> v) {
        TableColumn<Vendor, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new SimpleStringProperty(safe(v.apply(cd.getValue()))));
        return c;
    }

    private static String safe(String s) { return s == null ? "" : s; }

    private void openEditor(Vendor v) {
        Dialog<Vendor> dlg = new Dialog<>();
        dlg.setTitle(I18n.t("nav.vendors"));
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField code = new TextField(safe(v.code));
        TextField name = new TextField(safe(v.name));
        TextField trn = new TextField(safe(v.trn));
        TextField contact = new TextField(safe(v.contactName));
        TextField email = new TextField(safe(v.email));
        TextField phone = new TextField(safe(v.phone));
        TextField address = new TextField(safe(v.address));
        TextField city = new TextField(safe(v.city));
        TextArea  notes = new TextArea(safe(v.notes)); notes.setPrefRowCount(3);

        GridPane g = new GridPane();
        g.setHgap(8); g.setVgap(8); g.setPadding(new Insets(12));
        int r = 0;
        g.addRow(r++, new Label(I18n.t("client.code")), code);
        g.addRow(r++, new Label(I18n.t("client.name")), name);
        g.addRow(r++, new Label(I18n.t("client.trn")),  trn);
        g.addRow(r++, new Label(I18n.t("client.contact")), contact);
        g.addRow(r++, new Label(I18n.t("client.email")), email);
        g.addRow(r++, new Label(I18n.t("client.phone")), phone);
        g.addRow(r++, new Label(I18n.t("client.address")), address);
        g.addRow(r++, new Label(I18n.t("client.city")),  city);
        g.addRow(r++, new Label(I18n.t("client.notes")), notes);

        dlg.getDialogPane().setContent(g);
        dlg.setResultConverter(bt -> {
            if (bt != ButtonType.OK) return null;
            v.code = code.getText().trim();
            v.name = name.getText().trim();
            v.trn = trn.getText().trim();
            v.contactName = contact.getText().trim();
            v.email = email.getText().trim();
            v.phone = phone.getText().trim();
            v.address = address.getText().trim();
            v.city = city.getText().trim();
            v.notes = notes.getText();
            return v;
        });
        dlg.showAndWait().ifPresent(saved -> {
            try { service.save(saved); refresh(); }
            catch (RuntimeException ex) { new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait(); }
        });
    }
}
