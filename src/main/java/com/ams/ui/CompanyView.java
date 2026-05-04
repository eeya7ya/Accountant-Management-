package com.ams.ui;

import com.ams.dao.TenantDao;
import com.ams.domain.Session;
import com.ams.domain.Tenant;
import com.ams.i18n.I18n;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Company tab — lets the user edit the same fields the setup wizard
 * captured on first launch.
 */
public class CompanyView extends VBox {

    private final TenantDao tenantDao = new TenantDao();

    public CompanyView() {
        setSpacing(16);

        Tenant t = Session.tenant();
        if (t == null) {
            getChildren().add(new Label("No active tenant"));
            return;
        }

        CompanyForm form = new CompanyForm(t, false);

        Button save = new Button(I18n.t("action.save"));
        save.getStyleClass().add("btn-primary");
        save.setMinWidth(140);
        save.setOnAction(e -> {
            try {
                form.apply(t);
                tenantDao.update(t);
                new Alert(Alert.AlertType.INFORMATION, I18n.t("msg.saved")).showAndWait();
            } catch (NumberFormatException ex) {
                new Alert(Alert.AlertType.ERROR, "GST % must be a number").showAndWait();
            } catch (RuntimeException ex) {
                new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait();
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(8, spacer, save);
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.setPadding(new Insets(8, 0, 0, 0));

        getChildren().addAll(form, actions);
    }
}
