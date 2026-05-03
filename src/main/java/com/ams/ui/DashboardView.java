package com.ams.ui;

import com.ams.i18n.I18n;
import com.ams.money.Money;
import com.ams.service.AnalyticsService;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public class DashboardView extends VBox {

    private final AnalyticsService analytics = new AnalyticsService();

    public DashboardView() {
        setSpacing(16);

        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);

        BigDecimal mtdRevenue = analytics.dailyRevenue(monthStart, today).stream()
                .map(AnalyticsService.TimeSeriesPoint::value)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal taxOwed = analytics.taxOwed(monthStart, today);

        HBox cards = new HBox(16,
                kpi(I18n.t("analytics.revenue") + " (MTD)", Money.of(mtdRevenue).formatted(I18n.locale())),
                kpi(I18n.t("analytics.tax_owed") + " (MTD)", Money.of(taxOwed).formatted(I18n.locale())),
                kpi(I18n.t("analytics.ar_aging"), aging())
        );
        cards.setFillHeight(true);
        getChildren().add(cards);
    }

    private VBox kpi(String label, String value) {
        VBox box = new VBox(4);
        box.getStyleClass().add("kpi-card");
        box.setPadding(new Insets(16));
        Label lbl = new Label(label);
        lbl.getStyleClass().add("kpi-label");
        Label val = new Label(value);
        val.getStyleClass().add("kpi-value");
        val.setWrapText(true);
        box.getChildren().addAll(lbl, val);
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private String aging() {
        StringBuilder sb = new StringBuilder();
        for (var b : analytics.arAging()) {
            sb.append(b.label()).append(": ").append(Money.of(b.amount()).formatted(I18n.locale())).append("\n");
        }
        return sb.length() == 0 ? "—" : sb.toString();
    }
}
