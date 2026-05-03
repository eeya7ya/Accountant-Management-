package com.ams.ui;

import com.ams.dao.PosDao;
import com.ams.domain.PosTransaction;
import com.ams.domain.Session;
import com.ams.i18n.I18n;
import com.ams.money.Money;
import com.ams.pos.PosImportScheduler;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class PosView extends VBox {

    private final PosDao dao = new PosDao();
    private final TableView<PosTransaction> table = new TableView<>();

    public PosView() {
        setSpacing(12);

        Button importNow = new Button(I18n.t("action.import"));
        importNow.getStyleClass().add("btn-primary");
        importNow.setOnAction(e -> {
            int n = new PosImportScheduler().runOnce();
            new Alert(Alert.AlertType.INFORMATION, I18n.t("pos.imported") + ": " + n).showAndWait();
            refresh();
        });
        Button refresh = new Button(I18n.t("action.refresh"));
        refresh.setOnAction(e -> refresh());

        HBox bar = new HBox(8, importNow, refresh);
        bar.setPadding(new Insets(0, 0, 8, 0));
        getChildren().add(bar);

        TableColumn<PosTransaction, String> when = col("When", t -> t.occurredAt == null ? "" : t.occurredAt.toString());
        TableColumn<PosTransaction, String> ext  = col("ID",   t -> t.externalId);
        TableColumn<PosTransaction, String> term = col(I18n.t("pos.terminal"), t -> t.terminal);
        TableColumn<PosTransaction, String> ca   = col(I18n.t("pos.cashier"),  t -> t.cashier);
        TableColumn<PosTransaction, String> it   = col(I18n.t("pos.items"), t -> t.itemCount == null ? "" : String.valueOf(t.itemCount));
        TableColumn<PosTransaction, String> sub  = col(I18n.t("invoice.subtotal"), t -> Money.of(t.subtotal).formatted(I18n.locale()));
        TableColumn<PosTransaction, String> tax  = col(I18n.t("invoice.tax"),      t -> Money.of(t.taxAmount).formatted(I18n.locale()));
        TableColumn<PosTransaction, String> tot  = col(I18n.t("invoice.total"),    t -> Money.of(t.total).formatted(I18n.locale()));
        table.getColumns().setAll(when, ext, term, ca, it, sub, tax, tot);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);
        getChildren().add(table);

        refresh();
    }

    private static TableColumn<PosTransaction, String> col(String title, java.util.function.Function<PosTransaction, String> v) {
        TableColumn<PosTransaction, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new SimpleStringProperty(safe(v.apply(cd.getValue()))));
        return c;
    }

    private static String safe(String s) { return s == null ? "" : s; }

    private void refresh() {
        table.setItems(FXCollections.observableArrayList(dao.recent(Session.tenantId(), 200)));
    }
}
