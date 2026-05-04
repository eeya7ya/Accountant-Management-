package com.ams.ui;

import com.ams.i18n.I18n;
import com.ams.money.Money;
import com.ams.service.AnalyticsService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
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
 * Zoho-style dashboard: paired report cards (Receivables / Payables,
 * Profit & Loss / Expenses) and a wide Cash-Flow card.
 * The date-range pill lives in {@link #dateRangePill()} so the parent
 * can hoist it into the section header bar.
 */
public class DashboardView extends VBox {

    private final AnalyticsService analytics = new AnalyticsService();

    private final DatePicker fromPicker = new DatePicker();
    private final DatePicker toPicker   = new DatePicker();

    public DashboardView() {
        setSpacing(16);

        LocalDate today = LocalDate.now();
        fromPicker.setValue(today.withDayOfYear(1));
        toPicker.setValue(today.withMonth(12).withDayOfMonth(31));

        rebuild();
        fromPicker.valueProperty().addListener((o, a, b) -> rebuild());
        toPicker.valueProperty().addListener((o, a, b) -> rebuild());
    }

    /** Header pill containing the [from] – [to] range pickers. */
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

        BigDecimal revenue = analytics.dailyRevenue(from, to).stream()
                .map(AnalyticsService.TimeSeriesPoint::value)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal taxOwed = analytics.taxOwed(from, to);
        BigDecimal receivablesOpen = bucketSum("CURRENT");
        BigDecimal receivablesOverdue = totalAr().subtract(receivablesOpen);

        HBox row1 = new HBox(16,
                reportCard(I18n.t("dashboard.receivables"),
                        I18n.t("dashboard.receivables.sub"),
                        receivablesOpen, receivablesOverdue,
                        I18n.t("dashboard.open"), I18n.t("dashboard.overdue")),
                reportCard(I18n.t("dashboard.payables"),
                        I18n.t("dashboard.payables.sub"),
                        BigDecimal.ZERO, BigDecimal.ZERO,
                        I18n.t("dashboard.open"), I18n.t("dashboard.overdue"))
        );
        HBox.setHgrow(row1, Priority.ALWAYS);

        VBox cashFlow = wideReportCard(I18n.t("dashboard.cashflow"),
                I18n.t("dashboard.cashflow.sub"), revenue);

        HBox row2 = new HBox(16,
                reportCard(I18n.t("dashboard.pnl"),
                        I18n.t("dashboard.pnl.sub"),
                        revenue, taxOwed,
                        I18n.t("analytics.revenue"), I18n.t("analytics.tax_owed")),
                expensesCard()
        );

        for (var n : List.of(row1, cashFlow, row2)) {
            if (n instanceof HBox h) {
                for (var c : h.getChildren()) HBox.setHgrow(c, Priority.ALWAYS);
            }
        }

        getChildren().addAll(row1, cashFlow, row2);
    }

    // ---------- card factories ----------

    private VBox reportCard(String title, String subtitle,
                            BigDecimal openAmt, BigDecimal overdueAmt,
                            String openLabel, String overdueLabel) {
        VBox card = new VBox(12);
        card.getStyleClass().add("report-card");
        card.setMaxWidth(Double.MAX_VALUE);

        card.getChildren().add(headerRow(title));
        Label sub = new Label(subtitle);
        sub.getStyleClass().add("report-subtitle");
        sub.setWrapText(true);
        card.getChildren().add(sub);

        Label totalLbl = new Label(I18n.t("dashboard.total_unpaid") + ": "
                + Money.of(openAmt.add(overdueAmt)).formatted(I18n.locale()));
        totalLbl.getStyleClass().add("report-amount");
        card.getChildren().add(totalLbl);

        Region track = new Region();
        track.getStyleClass().add("report-divider");
        card.getChildren().add(track);

        HBox legend = new HBox(36,
                miniMetric(openLabel, openAmt),
                miniMetric(overdueLabel, overdueAmt));
        card.getChildren().add(legend);
        return card;
    }

    private VBox wideReportCard(String title, String subtitle, BigDecimal revenue) {
        VBox card = new VBox(12);
        card.getStyleClass().add("report-card");
        card.setMaxWidth(Double.MAX_VALUE);

        card.getChildren().add(headerRow(title));
        Label sub = new Label(subtitle);
        sub.getStyleClass().add("report-subtitle");
        card.getChildren().add(sub);

        HBox legend = new HBox(28,
                pill("● " + I18n.t("dashboard.incoming"), "#10b981"),
                pill("● " + I18n.t("dashboard.outgoing"), "#ef4444"),
                pill("● " + I18n.t("dashboard.profit"),   "#4f46e5"));
        card.getChildren().add(legend);

        Label preview = new Label(I18n.t("analytics.revenue") + ": "
                + Money.of(revenue).formatted(I18n.locale()));
        preview.getStyleClass().add("report-amount");
        card.getChildren().add(preview);
        return card;
    }

    private VBox expensesCard() {
        VBox card = new VBox(12);
        card.getStyleClass().add("report-card");
        card.setMaxWidth(Double.MAX_VALUE);

        card.getChildren().add(headerRow(I18n.t("dashboard.expenses")));
        Label sub = new Label(I18n.t("dashboard.expenses.sub"));
        sub.getStyleClass().add("report-subtitle");
        card.getChildren().add(sub);

        Label none = new Label("—");
        none.getStyleClass().add("report-subtitle");
        card.getChildren().add(none);
        return card;
    }

    private HBox headerRow(String title) {
        Label t = new Label(title);
        t.getStyleClass().add("report-title");
        Label link = new Label(I18n.t("dashboard.view_report"));
        link.getStyleClass().add("report-link");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(t, spacer, link);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private VBox miniMetric(String label, BigDecimal amount) {
        Label l = new Label(label);
        l.getStyleClass().addAll("report-amount", "muted");
        Label v = new Label(Money.of(amount).formatted(I18n.locale()));
        v.getStyleClass().add("report-amount");
        return new VBox(2, l, v);
    }

    private static StackPane pill(String text, String color) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 12px;");
        StackPane p = new StackPane(l);
        return p;
    }

    // ---------- analytics helpers ----------

    private BigDecimal bucketSum(String bucket) {
        for (var b : analytics.arAging()) {
            if (bucket.equals(b.label())) return b.amount() == null ? BigDecimal.ZERO : b.amount();
        }
        return BigDecimal.ZERO;
    }

    private BigDecimal totalAr() {
        BigDecimal sum = BigDecimal.ZERO;
        for (var b : analytics.arAging()) {
            if (b.amount() != null) sum = sum.add(b.amount());
        }
        return sum;
    }
}
