package com.ams.ui;

import com.ams.domain.Client;
import com.ams.i18n.I18n;
import com.ams.service.ClientService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class ClientsView extends VBox {

    private final ClientService service = new ClientService();
    private final TableView<Client> table = new TableView<>();
    private final TextField search = new TextField();

    public ClientsView() {
        setSpacing(12);
        buildToolbar();
        buildTable();
        refresh();
    }

    private void buildToolbar() {
        Button add = new Button(I18n.t("action.new"));
        add.getStyleClass().add("btn-primary");
        add.setOnAction(e -> openEditor(new Client()));

        Button edit = new Button(I18n.t("action.edit"));
        edit.setOnAction(e -> {
            Client sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) openEditor(sel);
        });

        Button del = new Button(I18n.t("action.delete"));
        del.setOnAction(e -> {
            Client sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            Alert a = new Alert(Alert.AlertType.CONFIRMATION, I18n.t("msg.confirm.delete"));
            a.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
                service.deactivate(sel.id);
                refresh();
            });
        });

        Button folder = new Button(I18n.t("client.documents"));
        folder.setOnAction(e -> openFolder(table.getSelectionModel().getSelectedItem()));

        Button attach = new Button(I18n.t("action.attach"));
        attach.setOnAction(e -> attachFile(table.getSelectionModel().getSelectedItem()));

        search.setPromptText(I18n.t("action.search"));
        search.textProperty().addListener((o, a2, b) -> refresh());

        HBox bar = new HBox(8, add, edit, del, new Separator(), folder, attach,
                new Region(), search);
        HBox.setHgrow(bar.getChildren().get(6), Priority.ALWAYS);
        bar.setPadding(new Insets(0, 0, 8, 0));
        getChildren().add(bar);
    }

    @SuppressWarnings("unchecked")
    private void buildTable() {
        TableColumn<Client, String> code = col(I18n.t("client.code"), c -> c.code);
        TableColumn<Client, String> name = col(I18n.t("client.name"), c -> c.name);
        TableColumn<Client, String> trn  = col(I18n.t("client.trn"),  c -> c.trn);
        TableColumn<Client, String> phone = col(I18n.t("client.phone"), c -> c.phone);
        TableColumn<Client, String> city = col(I18n.t("client.city"), c -> c.city);
        TableColumn<Client, String> bal  = col(I18n.t("client.balance"), c -> String.valueOf(c.openingBalance));

        table.getColumns().setAll(code, name, trn, phone, city, bal);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);
        getChildren().add(table);
    }

    private static TableColumn<Client, String> col(String title, java.util.function.Function<Client, String> v) {
        TableColumn<Client, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new SimpleStringProperty(safe(v.apply(cd.getValue()))));
        return c;
    }

    private static String safe(String s) { return s == null ? "" : s; }

    private void refresh() {
        table.setItems(FXCollections.observableArrayList(service.list(search.getText())));
    }

    private void openEditor(Client c) {
        Dialog<Client> dlg = new Dialog<>();
        dlg.setTitle(I18n.t("nav.clients"));
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane g = new GridPane();
        g.setHgap(8); g.setVgap(8); g.setPadding(new Insets(12));
        TextField code = new TextField(safe(c.code));
        TextField name = new TextField(safe(c.name));
        TextField nameAr = new TextField(safe(c.nameAr));
        TextField trn = new TextField(safe(c.trn));
        TextField contact = new TextField(safe(c.contactName));
        TextField email = new TextField(safe(c.email));
        TextField phone = new TextField(safe(c.phone));
        TextField address = new TextField(safe(c.address));
        TextField city = new TextField(safe(c.city));
        TextArea  notes = new TextArea(safe(c.notes)); notes.setPrefRowCount(3);

        int r = 0;
        g.addRow(r++, new Label(I18n.t("client.code")), code);
        g.addRow(r++, new Label(I18n.t("client.name")), name);
        g.addRow(r++, new Label(I18n.t("client.name_ar")), nameAr);
        g.addRow(r++, new Label(I18n.t("client.trn")), trn);
        g.addRow(r++, new Label(I18n.t("client.contact")), contact);
        g.addRow(r++, new Label(I18n.t("client.email")), email);
        g.addRow(r++, new Label(I18n.t("client.phone")), phone);
        g.addRow(r++, new Label(I18n.t("client.address")), address);
        g.addRow(r++, new Label(I18n.t("client.city")), city);
        g.addRow(r++, new Label(I18n.t("client.notes")), notes);

        dlg.getDialogPane().setContent(g);
        dlg.setResultConverter(bt -> {
            if (bt != ButtonType.OK) return null;
            c.code = code.getText().trim();
            c.name = name.getText().trim();
            c.nameAr = nameAr.getText().trim();
            c.trn = trn.getText().trim();
            c.contactName = contact.getText().trim();
            c.email = email.getText().trim();
            c.phone = phone.getText().trim();
            c.address = address.getText().trim();
            c.city = city.getText().trim();
            c.notes = notes.getText();
            return c;
        });
        dlg.showAndWait().ifPresent(saved -> { service.save(saved); refresh(); });
    }

    private void openFolder(Client c) {
        if (c == null) return;
        try {
            Path p = service.attachmentFolder(c);
            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(p.toFile());
        } catch (IOException ignored) { }
    }

    private void attachFile(Client c) {
        if (c == null) return;
        DirectoryChooser dc = new DirectoryChooser();
        dc.setTitle("Source folder");
        File src = dc.showDialog(getScene().getWindow());
        if (src == null) return;
        try {
            Path dest = service.attachmentFolder(c);
            File[] files = src.listFiles();
            if (files == null) return;
            for (File f : files) {
                if (f.isFile()) Files.copy(f.toPath(), dest.resolve(f.getName()), StandardCopyOption.REPLACE_EXISTING);
            }
            new Alert(Alert.AlertType.INFORMATION, I18n.t("msg.saved")).showAndWait();
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }
}
