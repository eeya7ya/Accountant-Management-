package com.ams.ui;

import com.ams.i18n.I18n;
import com.ams.service.AnalyticsService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.util.List;

public class AnalyticsView extends VBox {

    private final AnalyticsService service = new AnalyticsService();
    private final DatePicker fromPick = new DatePicker(LocalDate.now().minusMonths(6).withDayOfMonth(1));
    private final DatePicker toPick = new DatePicker(LocalDate.now());
    private final ToggleGroup grouping = new ToggleGroup();
    private final RadioButton daily = new RadioButton(I18n.t("analytics.daily"));
    private final RadioButton monthly = new RadioButton(I18n.t("analytics.monthly"));
    private final BorderPane chartHost = new BorderPane();
    private final BorderPane topClientsHost = new BorderPane();

    public AnalyticsView() {
        setSpacing(12);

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

        getChildren().addAll(bar, chartHost, topClientsHost);
        VBox.setVgrow(chartHost, Priority.ALWAYS);
        VBox.setVgrow(topClientsHost, Priority.ALWAYS);
        refresh();
    }

    private void refresh() {
        LocalDate from = fromPick.getValue();
        LocalDate to = toPick.getValue();

        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setTitle(I18n.t("analytics.revenue"));
        XYChart.Series<String, Number> s = new XYChart.Series<>();
        List<AnalyticsService.TimeSeriesPoint> pts = monthly.isSelected()
                ? service.monthlyRevenue(from, to)
                : service.dailyRevenue(from, to);
        for (var p : pts) s.getData().add(new XYChart.Data<>(p.label(), p.value()));
        chart.getData().add(s);
        chart.setLegendVisible(false);
        chartHost.setCenter(chart);

        PieChart pie = new PieChart();
        pie.setTitle(I18n.t("analytics.top_clients"));
        for (var c : service.topClients(from, to, 5)) {
            pie.getData().add(new PieChart.Data(c.name(), c.total().doubleValue()));
        }
        topClientsHost.setCenter(pie);
    }
}
