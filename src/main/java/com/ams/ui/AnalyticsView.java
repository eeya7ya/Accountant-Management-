package com.ams.ui;

import com.ams.i18n.I18n;
import com.ams.service.AnalyticsService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class AnalyticsView extends VBox {

    private final AnalyticsService service = new AnalyticsService();
    private final DatePicker fromPick = new DatePicker(LocalDate.now().minusMonths(6).withDayOfMonth(1));
    private final DatePicker toPick = new DatePicker(LocalDate.now());
    private final ToggleGroup grouping = new ToggleGroup();
    private final RadioButton daily = new RadioButton(I18n.t("analytics.daily"));
    private final RadioButton monthly = new RadioButton(I18n.t("analytics.monthly"));
    private final StackPane chartHost = new StackPane();
    private final StackPane topClientsHost = new StackPane();

    public AnalyticsView() {
        setSpacing(12);
        setPadding(new Insets(12));

        daily.setToggleGroup(grouping);
        monthly.setToggleGroup(grouping);
        monthly.setSelected(true);

        Button apply = new Button(I18n.t("action.refresh"));
        apply.getStyleClass().add("btn-primary");
        apply.setOnAction(e -> refresh());

        HBox bar = new HBox(8,
                new Label(I18n.t("analytics.range") + ":"),
                fromPick, new Label("→"), toPick,
                new Separator(javafx.geometry.Orientation.VERTICAL),
                daily, monthly, apply);
        bar.setPadding(new Insets(0, 0, 8, 0));
        bar.setAlignment(Pos.CENTER_LEFT);

        chartHost.setMinHeight(280);
        topClientsHost.setMinHeight(280);

        getChildren().addAll(bar, chartHost, topClientsHost);
        VBox.setVgrow(chartHost, Priority.ALWAYS);
        VBox.setVgrow(topClientsHost, Priority.ALWAYS);
        refresh();
    }

    private void refresh() {
        LocalDate from = fromPick.getValue();
        LocalDate to = toPick.getValue();

        List<AnalyticsService.TimeSeriesPoint> pts = monthly.isSelected()
                ? service.monthlyRevenue(from, to)
                : service.dailyRevenue(from, to);

        chartHost.getChildren().clear();
        if (pts.isEmpty() || pts.stream().allMatch(p -> p.value() == null || p.value().signum() == 0)) {
            chartHost.getChildren().add(placeholder(I18n.t("analytics.revenue")));
        } else {
            CategoryAxis x = new CategoryAxis();
            NumberAxis y = new NumberAxis();
            BarChart<String, Number> chart = new BarChart<>(x, y);
            chart.setTitle(I18n.t("analytics.revenue"));
            chart.setLegendVisible(false);
            chart.setAnimated(false);
            XYChart.Series<String, Number> s = new XYChart.Series<>();
            for (var p : pts) {
                BigDecimal v = p.value() == null ? BigDecimal.ZERO : p.value();
                s.getData().add(new XYChart.Data<>(p.label(), v.doubleValue()));
            }
            chart.getData().add(s);
            chartHost.getChildren().add(chart);
        }

        List<AnalyticsService.ClientRevenue> clients = service.topClients(from, to, 5);
        topClientsHost.getChildren().clear();
        if (clients.isEmpty() || clients.stream().allMatch(c -> c.total() == null || c.total().signum() == 0)) {
            topClientsHost.getChildren().add(placeholder(I18n.t("analytics.top_clients")));
        } else {
            PieChart pie = new PieChart();
            pie.setTitle(I18n.t("analytics.top_clients"));
            pie.setAnimated(false);
            for (var c : clients) {
                pie.getData().add(new PieChart.Data(c.name(), c.total().doubleValue()));
            }
            topClientsHost.getChildren().add(pie);
        }
    }

    private static StackPane placeholder(String title) {
        Label t = new Label(title);
        t.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        Label msg = new Label("No data for the selected range");
        msg.setStyle("-fx-text-fill: #888;");
        VBox box = new VBox(8, t, msg);
        box.setAlignment(Pos.CENTER);
        StackPane p = new StackPane(box);
        p.setStyle("-fx-background-color: #fafafa; -fx-border-color: #e0e0e0; -fx-border-width: 1; -fx-border-radius: 4;");
        return p;
    }
}
