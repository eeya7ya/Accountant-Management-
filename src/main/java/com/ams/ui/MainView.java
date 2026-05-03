package com.ams.ui;

import com.ams.App;
import com.ams.domain.Session;
import com.ams.i18n.I18n;
import com.ams.service.AuthService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class MainView extends BorderPane {

    private final Map<String, Supplier<Node>> sections = new LinkedHashMap<>();
    private Label activeLabel;

    public MainView() {
        I18n.applyOrientation(this);

        sections.put("nav.dashboard", DashboardView::new);
        sections.put("nav.clients",   ClientsView::new);
        sections.put("nav.invoices",  InvoicesView::new);
        sections.put("nav.payments",  PaymentsView::new);
        sections.put("nav.pos",       PosView::new);
        sections.put("nav.analytics", AnalyticsView::new);
        sections.put("nav.settings",  SettingsView::new);

        setLeft(buildSidebar());
        showSection("nav.dashboard");
    }

    private Node buildSidebar() {
        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(220);
        sidebar.setMinWidth(220);

        Label brand = new Label(I18n.t("app.title"));
        brand.getStyleClass().add("sidebar-title");
        sidebar.getChildren().add(brand);

        for (String key : sections.keySet()) {
            Label item = new Label(I18n.t(key));
            item.setMaxWidth(Double.MAX_VALUE);
            item.setOnMouseClicked(e -> showSection(key));
            item.setUserData(key);
            sidebar.getChildren().add(item);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label user = new Label(Session.user() == null ? "" : Session.user().fullName);
        user.setStyle("-fx-text-fill: #9ca3af; -fx-padding: 0 16 0 16;");

        Label logout = new Label(I18n.t("nav.logout"));
        logout.setOnMouseClicked(e -> { new AuthService().logout(); App.showLogin(); });

        sidebar.getChildren().addAll(spacer, user, logout);
        return sidebar;
    }

    private void showSection(String key) {
        if (activeLabel != null) activeLabel.getStyleClass().remove("active");
        for (Node n : ((VBox) getLeft()).getChildren()) {
            if (n instanceof Label l && key.equals(l.getUserData())) {
                l.getStyleClass().add("active");
                activeLabel = l;
            }
        }
        Node content = sections.get(key).get();
        BorderPane wrapper = new BorderPane(content);
        wrapper.setPadding(new Insets(20));
        Label header = new Label(I18n.t(key));
        header.getStyleClass().add("section-header");
        wrapper.setTop(header);
        BorderPane.setAlignment(header, Pos.CENTER_LEFT);
        setCenter(wrapper);
    }
}
