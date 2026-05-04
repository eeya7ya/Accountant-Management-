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
        sections.put("nav.company",   CompanyView::new);
        sections.put("nav.settings",  SettingsView::new);

        setLeft(buildSidebar());
        showSection("nav.dashboard");
    }

    private Node buildSidebar() {
        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(220);
        sidebar.setMinWidth(220);

        var t = Session.tenant();
        String brandText = (t == null || t.name == null || t.name.isBlank())
                ? I18n.t("app.title") : t.name;
        Label brand = new Label(brandText);
        brand.getStyleClass().add("sidebar-title");
        sidebar.getChildren().add(brand);

        for (String key : sections.keySet()) {
            Label item = new Label(I18n.t(key));
            item.getStyleClass().add("nav-item");
            item.setMaxWidth(Double.MAX_VALUE);
            item.setOnMouseClicked(e -> showSection(key));
            item.setUserData(key);
            sidebar.getChildren().add(item);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label user = new Label(Session.user() == null ? "" : Session.user().fullName);
        user.getStyleClass().add("sidebar-footer-label");

        Label logout = new Label(I18n.t("nav.logout"));
        logout.getStyleClass().add("sidebar-footer-link");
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

        Label title = new Label(I18n.t(key));
        title.getStyleClass().add("section-title");

        HBox header = new HBox(title);
        header.getStyleClass().add("section-bar");
        header.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        header.getChildren().add(spacer);

        if (content instanceof DashboardView dv) {
            header.getChildren().add(dv.dateRangePill());
        }

        BorderPane wrapper = new BorderPane();
        wrapper.setTop(header);
        StackPane scroller = new StackPane(content);
        scroller.getStyleClass().add("content-area");
        wrapper.setCenter(scroller);
        setCenter(wrapper);
    }
}
