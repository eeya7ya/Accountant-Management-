package com.ams.ui;

import com.ams.i18n.I18n;
import com.ams.money.Money;
import com.ams.service.AnalyticsService;
import com.ams.service.AnalyticsService.CashFlowPoint;
import com.ams.service.AnalyticsService.CategoryAmount;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.chart.*;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Dashboard with real data: Receivables, Payables (open vs overdue),
 * Cash Flow line chart (incoming/outgoing/profit), Profit & Loss totals,
 * and Expenses By Category. Each "View Report" link navigates to the
 * corresponding tab via the {@link MainView.Navigator} the parent passes in.
 */
public class DashboardView extends VBox {

    private final AnalyticsService analytics = new AnalyticsService();
    private final MainView.Navigator navigator;

    private final DatePicker fromPicker = new DatePicker();
    private final DatePicker toPicker   = new DatePicker();

    public DashboardView() { this(key -> {}); }

    public DashboardView(MainView.Navigator navigator) {
        this.navigator = navigator;
        setSpacing(16);

        LocalDate today = LocalDate.now();
        fromPicker.setValue(today.withDayOfYear(1));
        toPicker.setValue(today.withMonth(12).withDayOfMonth(31));

        rebuild();
        fromPicker.valueProperty().addListener((o, a, b) -> rebuild());
        toPicker.valueProperty().addListener((o, a, b) -> rebuild());
    }

    /** Header pill that drives all dashboard queries. */
    public HBox dateRangePill() {
        Label dash = new Label("—");
        dash.setPadding(new Insets(0, 4, 0, 4));
        HBox box = new HBox(4, fromPicker, dash, toPicker);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("daterange-pill");
        return box;
    }

    private void rebuild() {
        getChildren().clear();
        LocalDate from = fromPicker.getValue();
        LocalDate to   = toPicker.getValue();
        if (from == null || to == null || from.isAfter(to)) return;

        var rec = analytics.receivables();
        var pay = analytics.payables();
        var pl  = analytics.profitLoss(from, to);
        List<CashFlowPoint> cf = analytics.monthlyCashFlow(from, to);
        List<CategoryAmount> byCat = analytics.expensesByCategory(from, to, 7);

        HBox row1 = new HBox(16,
                openOverdueCard(I18n.t("dashboard.receivables"),
                        I18n.t("dashboard.receivables.sub"),
                        I18n.t("dashboard.total_unpaid_invoices"),
                        rec.open(), rec.overdue(),
                        () -> navigator.go("nav.invoices")),
                openOverdueCard(I18n.t("dashboard.payables"),
                        I18n.t("dashboard.payables.sub"),
                        I18n.t("dashboard.total_unpaid_bills"),
                        pay.open(), pay.overdue(),
                        () -> navigator.go("nav.bills")));
        for (Node c : row1.getChildren()) HBox.setHgrow((Region) c, Priority.ALWAYS);

        VBox cashFlow = cashFlowCard(cf);

        HBox row3 = new HBox(16,
                pnlCard(pl),
                expensesCard(byCat));
        for (Node c : row3.getChildren()) HBox.setHgrow((Region) c, Priority.ALWAYS);

        getChildren().addAll(row1, cashFlow, row3);
    }

    // ---------- card factories ----------

    private VBox openOverdueCard(String title, String subtitle, String unpaidLabel,
                                 BigDecimal open, BigDecimal overdue, Runnable onView) {
        VBox card = baseCard(title, onView);
        Label sub = new Label(subtitle);
        sub.getStyleClass().add("report-subtitle");
        sub.setWrapText(true);

        BigDecimal total = nz(open).add(nz(overdue));
        Label totalLbl = new Label(unpaidLabel + ": " + Money.of(total).formatted(I18n.locale()));
        totalLbl.getStyleClass().add("report-amount");

        // Filled progress proportional to overdue share.
        double overdueRatio = total.signum() == 0 ? 0
                : nz(overdue).doubleValue() / total.doubleValue();
        Region track = new Region();
        track.getStyleClass().add("report-divider");
        Region fill = new Region();
        fill.setStyle("-fx-background-color: #ef4444; -fx-background-radius: 3;");
        fill.setMaxHeight(6);
        StackPane bar = new StackPane(track, fill);
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);
        bar.widthProperty().addListener((o, a, b) ->
                fill.setPrefWidth(b.doubleValue() * Math.max(0, Math.min(1, overdueRatio))));

        HBox legend = new HBox(36,
                miniMetric(I18n.t("dashboard.open"), open),
                miniMetric(I18n.t("dashboard.overdue"), overdue));

        card.getChildren().addAll(sub, totalLbl, bar, legend);
        return card;
    }

    private VBox cashFlowCard(List<CashFlowPoint> series) {
        VBox card = baseCard(I18n.t("dashboard.cashflow"), () -> navigator.go("nav.reports"));
        Label sub = new Label(I18n.t("dashboard.cashflow.sub"));
        sub.getStyleClass().add("report-subtitle");

        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        LineChart<String, Number> chart = new LineChart<>(x, y);
        chart.setLegendSide(Side.TOP);
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setPrefHeight(260);

        XYChart.Series<String, Number> sIn   = new XYChart.Series<>(); sIn.setName(I18n.t("dashboard.incoming"));
        XYChart.Series<String, Number> sOut  = new XYChart.Series<>(); sOut.setName(I18n.t("dashboard.outgoing"));
        XYChart.Series<String, Number> sProf = new XYChart.Series<>(); sProf.setName(I18n.t("dashboard.profit"));
        for (CashFlowPoint p : series) {
            sIn.getData().add(new XYChart.Data<>(p.label(), nz(p.incoming())));
            sOut.getData().add(new XYChart.Data<>(p.label(), nz(p.outgoing())));
            sProf.getData().add(new XYChart.Data<>(p.label(), nz(p.profit())));
        }
        chart.getData().add(sIn);
        chart.getData().add(sOut);
        chart.getData().add(sProf);

        card.getChildren().addAll(sub, chart);
        return card;
    }

    private VBox pnlCard(AnalyticsService.ProfitLoss pl) {
        VBox card = baseCard(I18n.t("dashboard.pnl"), () -> navigator.go("nav.reports"));
        Label sub = new Label(I18n.t("dashboard.pnl.sub"));
        sub.getStyleClass().add("report-subtitle");

        HBox metrics = new HBox(36,
                miniMetric(I18n.t("analytics.revenue"), pl.income()),
                miniMetric(I18n.t("nav.expenses"), pl.expenses()),
                miniMetric(I18n.t("dashboard.profit"), pl.profit()));
        card.getChildren().addAll(sub, metrics);
        return card;
    }

    private VBox expensesCard(List<CategoryAmount> rows) {
        VBox card = baseCard(I18n.t("dashboard.expenses"), () -> navigator.go("nav.expenses"));
        Label sub = new Label(I18n.t("dashboard.expenses.sub"));
        sub.getStyleClass().add("report-subtitle");
        card.getChildren().add(sub);

        if (rows.isEmpty()) {
            Label none = new Label("—");
            none.getStyleClass().add("report-subtitle");
            card.getChildren().add(none);
            return card;
        }

        PieChart pie = new PieChart();
        pie.setLegendVisible(true);
        pie.setLabelsVisible(false);
        pie.setPrefHeight(220);
        pie.setData(FXCollections.observableArrayList(
                rows.stream()
                    .map(r -> new PieChart.Data(r.label(), nz(r.amount()).doubleValue()))
                    .toList()));
        card.getChildren().add(pie);
        return card;
    }

    // ---------- helpers ----------

    private VBox baseCard(String title, Runnable onView) {
        Label t = new Label(title);
        t.getStyleClass().add("report-title");
        Label link = new Label(I18n.t("dashboard.view_report"));
        link.getStyleClass().add("report-link");
        link.setOnMouseClicked(e -> { if (onView != null) onView.run(); });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(t, spacer, link);
        row.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(12, row);
        card.getStyleClass().add("report-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox miniMetric(String label, BigDecimal amount) {
        Label l = new Label(label);
        l.getStyleClass().addAll("report-amount", "muted");
        Label v = new Label(Money.of(nz(amount)).formatted(I18n.locale()));
        v.getStyleClass().add("report-amount");
        return new VBox(2, l, v);
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
