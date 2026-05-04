package com.ams.ui;

import com.ams.i18n.I18n;
import com.ams.money.Money;
import com.ams.service.AnalyticsService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Read-only summary reports across the standard accounting views. */
public class ReportsView extends VBox {

    private final AnalyticsService analytics = new AnalyticsService();

    private final DatePicker fromPicker = new DatePicker();
    private final DatePicker toPicker   = new DatePicker();

    private final Label receivablesLbl = new Label();
    private final Label payablesLbl    = new Label();
    private final Label incomeLbl      = new Label();
    private final Label expensesLbl    = new Label();
    private final Label profitLbl      = new Label();

    private final TableView<AnalyticsService.CategoryAmount> expTable = new TableView<>();
    private final TableView<AnalyticsService.CashFlowPoint>  cashTable = new TableView<>();

    public ReportsView() {
        setSpacing(16);

        LocalDate today = LocalDate.now();
        fromPicker.setValue(today.withDayOfYear(1));
        toPicker.setValue(today);
        fromPicker.valueProperty().addListener((o, a, b) -> refresh());
        toPicker.valueProperty().addListener((o, a, b) -> refresh());

        HBox range = new HBox(8,
                new Label(I18n.t("analytics.range") + ":"),
                fromPicker, new Label("—"), toPicker);
        range.setPadding(new Insets(0, 0, 8, 0));

        VBox kpi = new VBox(6,
                kpiRow(I18n.t("dashboard.receivables"), receivablesLbl),
                kpiRow(I18n.t("dashboard.payables"),    payablesLbl),
                kpiRow(I18n.t("analytics.revenue"),     incomeLbl),
                kpiRow(I18n.t("nav.expenses"),          expensesLbl),
                kpiRow(I18n.t("dashboard.profit"),      profitLbl));
        kpi.setPadding(new Insets(12));
        kpi.getStyleClass().add("report-card");

        TableColumn<AnalyticsService.CategoryAmount, String> cat = new TableColumn<>(I18n.t("expense.category"));
        cat.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().label()));
        TableColumn<AnalyticsService.CategoryAmount, String> amt = new TableColumn<>(I18n.t("expense.amount"));
        amt.setCellValueFactory(cd -> new SimpleStringProperty(
                Money.of(nz(cd.getValue().amount())).formatted(I18n.locale())));
        expTable.getColumns().setAll(java.util.List.of(cat, amt));
        expTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_LAST_COLUMN);
        expTable.setPrefHeight(220);

        TableColumn<AnalyticsService.CashFlowPoint, String> month = new TableColumn<>(I18n.t("analytics.monthly"));
        month.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().label()));
        TableColumn<AnalyticsService.CashFlowPoint, String> in = new TableColumn<>(I18n.t("dashboard.incoming"));
        in.setCellValueFactory(cd -> new SimpleStringProperty(Money.of(nz(cd.getValue().incoming())).formatted(I18n.locale())));
        TableColumn<AnalyticsService.CashFlowPoint, String> out = new TableColumn<>(I18n.t("dashboard.outgoing"));
        out.setCellValueFactory(cd -> new SimpleStringProperty(Money.of(nz(cd.getValue().outgoing())).formatted(I18n.locale())));
        TableColumn<AnalyticsService.CashFlowPoint, String> pft = new TableColumn<>(I18n.t("dashboard.profit"));
        pft.setCellValueFactory(cd -> new SimpleStringProperty(Money.of(nz(cd.getValue().profit())).formatted(I18n.locale())));
        cashTable.getColumns().setAll(java.util.List.of(month, in, out, pft));
        cashTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_LAST_COLUMN);
        cashTable.setPrefHeight(220);

        Label expHdr = new Label(I18n.t("dashboard.expenses"));
        expHdr.getStyleClass().add("report-title");
        Label cashHdr = new Label(I18n.t("dashboard.cashflow"));
        cashHdr.getStyleClass().add("report-title");

        VBox.setVgrow(expTable, Priority.ALWAYS);
        getChildren().addAll(range, kpi, expHdr, expTable, cashHdr, cashTable);

        refresh();
    }

    private HBox kpiRow(String label, Label valueLbl) {
        Label l = new Label(label);
        l.getStyleClass().add("report-subtitle");
        l.setMinWidth(180);
        valueLbl.getStyleClass().add("report-amount");
        return new HBox(8, l, valueLbl);
    }

    private void refresh() {
        LocalDate from = fromPicker.getValue();
        LocalDate to   = toPicker.getValue();
        if (from == null || to == null || from.isAfter(to)) return;

        var rec = analytics.receivables();
        var pay = analytics.payables();
        var pl  = analytics.profitLoss(from, to);

        receivablesLbl.setText(Money.of(rec.total()).formatted(I18n.locale())
                + "  (" + I18n.t("dashboard.overdue") + ": "
                + Money.of(rec.overdue()).formatted(I18n.locale()) + ")");
        payablesLbl.setText(Money.of(pay.total()).formatted(I18n.locale())
                + "  (" + I18n.t("dashboard.overdue") + ": "
                + Money.of(pay.overdue()).formatted(I18n.locale()) + ")");
        incomeLbl.setText(Money.of(pl.income()).formatted(I18n.locale()));
        expensesLbl.setText(Money.of(pl.expenses()).formatted(I18n.locale()));
        profitLbl.setText(Money.of(pl.profit()).formatted(I18n.locale()));

        List<AnalyticsService.CategoryAmount> byCat = analytics.expensesByCategory(from, to, 50);
        expTable.setItems(FXCollections.observableArrayList(byCat));

        List<AnalyticsService.CashFlowPoint> cf = analytics.monthlyCashFlow(from, to);
        cashTable.setItems(FXCollections.observableArrayList(cf));
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
