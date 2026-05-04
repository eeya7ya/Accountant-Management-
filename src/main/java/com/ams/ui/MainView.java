package com.ams.ui;

import com.ams.App;
import com.ams.domain.Session;
import com.ams.i18n.I18n;
import com.ams.service.AuthService;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class MainView extends BorderPane {

    /** Lets child views (e.g. dashboard cards) request a section switch. */
    public interface Navigator { void go(String key); }

    private final Map<String, Supplier<Node>> sections = new LinkedHashMap<>();
    private final Map<String, Label> navItems = new LinkedHashMap<>();
    private Label activeLabel;
    private final Navigator navigator = this::showSection;

    public MainView() {
        I18n.applyOrientation(this);

        sections.put("nav.dashboard", () -> new DashboardView(navigator));
        sections.put("nav.items",     ItemsView::new);
        sections.put("nav.clients",   ClientsView::new);
        sections.put("nav.invoices",  InvoicesView::new);
        sections.put("nav.payments",  PaymentsView::new);
        sections.put("nav.vendors",   VendorsView::new);
        sections.put("nav.bills",     BillsView::new);
        sections.put("nav.expenses",  ExpensesView::new);
        sections.put("nav.pos",       PosView::new);
        sections.put("nav.reports",   ReportsView::new);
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

        sidebar.getChildren().add(navLeaf("nav.dashboard"));
        sidebar.getChildren().add(navLeaf("nav.items"));
        sidebar.getChildren().add(navGroup("nav.sales", List.of("nav.clients", "nav.invoices", "nav.payments")));
        sidebar.getChildren().add(navGroup("nav.purchases", List.of("nav.vendors", "nav.bills", "nav.expenses")));
        sidebar.getChildren().add(navGroup("nav.banking", List.of("nav.pos")));
        sidebar.getChildren().add(navLeaf("nav.reports"));
        sidebar.getChildren().add(navLeaf("nav.analytics"));
        sidebar.getChildren().add(navLeaf("nav.company"));
        sidebar.getChildren().add(navLeaf("nav.settings"));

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

    private Label navLeaf(String key) {
        Label item = new Label(I18n.t(key));
        item.getStyleClass().add("nav-item");
        item.setMaxWidth(Double.MAX_VALUE);
        item.setUserData(key);
        item.setOnMouseClicked(e -> showSection(key));
        navItems.put(key, item);
        return item;
    }

    private VBox navGroup(String groupKey, List<String> children) {
        Label header = new Label(I18n.t(groupKey) + "  ▸");
        header.getStyleClass().addAll("nav-item", "nav-group");
        header.setMaxWidth(Double.MAX_VALUE);

        VBox childBox = new VBox();
        childBox.getStyleClass().add("nav-children");
        childBox.setVisible(false);
        childBox.setManaged(false);
        for (String key : children) childBox.getChildren().add(navLeaf(key));

        header.setOnMouseClicked(e -> {
            boolean open = !childBox.isVisible();
            childBox.setVisible(open);
            childBox.setManaged(open);
            header.setText(I18n.t(groupKey) + (open ? "  ▾" : "  ▸"));
        });

        return new VBox(header, childBox);
    }

    private void showSection(String key) {
        if (!sections.containsKey(key)) return;
        if (activeLabel != null) activeLabel.getStyleClass().remove("active");
        Label l = navItems.get(key);
        if (l != null) {
            l.getStyleClass().add("active");
            activeLabel = l;
            // Make sure parent group is expanded.
            Node parent = l.getParent();
            if (parent instanceof VBox v && v.getStyleClass().contains("nav-children")) {
                v.setVisible(true);
                v.setManaged(true);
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
