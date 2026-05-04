package com.ams.ui;

import com.ams.dao.TenantDao;
import com.ams.domain.Tenant;
import com.ams.i18n.I18n;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.math.BigDecimal;

/**
 * First-time company setup wizard: Company → Profile → Ready.
 * Mirrors the three-step layout from the product spec screenshot.
 */
public class CompanySetupView extends StackPane {

    private static final int STEP_COMPANY = 0;
    private static final int STEP_PROFILE = 1;
    private static final int STEP_READY   = 2;

    private final TenantDao tenantDao = new TenantDao();
    private final Tenant tenant;
    private final Runnable onFinish;

    private final HBox stepperBar = new HBox(0);
    private final StackPane bodyHost = new StackPane();
    private final Button skipBtn = new Button(I18n.t("company.skip"));
    private final Button primaryBtn = new Button(I18n.t("action.save"));

    // Step 1
    private final CompanyForm companyForm;

    // Step 2
    private final TextField nameField = new TextField();
    private final TextField phoneField = new TextField();
    private final TextField emailField = new TextField();
    private final TextField currencyField = new TextField();
    private final TextField gstField = new TextField();
    private final ComboBox<String> localeBox = new ComboBox<>();

    private int currentStep = STEP_COMPANY;

    public CompanySetupView(Tenant tenant, Runnable onFinish) {
        this.tenant = tenant;
        this.onFinish = onFinish;
        this.companyForm = new CompanyForm(tenant, true);

        I18n.applyOrientation(this);
        setPadding(new Insets(40));
        setBackground(new Background(new BackgroundFill(
                Color.web("#eef2ff"), CornerRadii.EMPTY, Insets.EMPTY)));

        VBox card = new VBox(24);
        card.getStyleClass().add("setup-card");
        card.setMaxWidth(900);
        card.setMinWidth(720);
        card.setPadding(new Insets(32, 40, 32, 40));

        card.getChildren().addAll(buildStepper(), bodyHost, buildFooter());
        VBox.setVgrow(bodyHost, Priority.ALWAYS);

        getChildren().add(card);
        StackPane.setAlignment(card, Pos.CENTER);

        showStep(STEP_COMPANY);
    }

    // ---------- stepper ----------

    private HBox buildStepper() {
        stepperBar.setSpacing(0);
        stepperBar.getChildren().addAll(
                stepNode(I18n.t("company.step.company")),
                stepNode(I18n.t("company.step.profile")),
                stepNode(I18n.t("company.step.ready")));
        return stepperBar;
    }

    private VBox stepNode(String title) {
        Region track = new Region();
        track.getStyleClass().add("step-track");
        track.setPrefHeight(4);
        track.setMaxWidth(Double.MAX_VALUE);

        Label label = new Label(title);
        label.getStyleClass().add("step-label");

        VBox box = new VBox(8, track, label);
        box.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private void refreshStepper() {
        var steps = stepperBar.getChildren();
        for (int i = 0; i < steps.size(); i++) {
            VBox s = (VBox) steps.get(i);
            Region track = (Region) s.getChildren().get(0);
            Label label = (Label) s.getChildren().get(1);
            track.getStyleClass().removeAll("active", "done");
            label.getStyleClass().removeAll("active", "done");
            if (i < currentStep) { track.getStyleClass().add("done");   label.getStyleClass().add("done"); }
            else if (i == currentStep) { track.getStyleClass().add("active"); label.getStyleClass().add("active"); }
        }
    }

    // ---------- footer ----------

    private BorderPane buildFooter() {
        skipBtn.getStyleClass().add("link-button");
        skipBtn.setOnAction(e -> nextStep());

        primaryBtn.getStyleClass().add("btn-success");
        primaryBtn.setMinWidth(220);
        primaryBtn.setOnAction(e -> onPrimary());

        BorderPane bp = new BorderPane();
        bp.setLeft(skipBtn);
        bp.setRight(primaryBtn);
        BorderPane.setAlignment(skipBtn, Pos.CENTER_LEFT);
        BorderPane.setAlignment(primaryBtn, Pos.CENTER_RIGHT);
        bp.setPadding(new Insets(8, 0, 0, 0));
        return bp;
    }

    // ---------- step bodies ----------

    private void showStep(int step) {
        currentStep = step;
        bodyHost.getChildren().setAll(switch (step) {
            case STEP_COMPANY -> companyForm;
            case STEP_PROFILE -> CompanyForm.profileForm(
                    tenant, nameField, phoneField, emailField,
                    currencyField, gstField, localeBox);
            case STEP_READY   -> readyPanel();
            default -> new Label();
        });
        skipBtn.setVisible(step != STEP_READY);
        primaryBtn.setText(switch (step) {
            case STEP_COMPANY -> I18n.t("action.save");
            case STEP_PROFILE -> I18n.t("company.next");
            default            -> I18n.t("company.finish");
        });
        refreshStepper();
    }

    private VBox readyPanel() {
        Label title = new Label(I18n.t("company.ready.title"));
        title.getStyleClass().add("ready-title");
        Label sub = new Label(I18n.t("company.ready.subtitle"));
        sub.getStyleClass().add("ready-subtitle");
        sub.setWrapText(true);
        VBox v = new VBox(12, title, sub);
        v.setAlignment(Pos.CENTER);
        v.setPadding(new Insets(60, 0, 60, 0));
        return v;
    }

    // ---------- actions ----------

    private void onPrimary() {
        switch (currentStep) {
            case STEP_COMPANY -> {
                if (!applyCompany()) return;
                nextStep();
            }
            case STEP_PROFILE -> {
                if (!applyProfile()) return;
                nextStep();
            }
            case STEP_READY -> finish();
        }
    }

    private void nextStep() {
        if (currentStep < STEP_READY) showStep(currentStep + 1);
    }

    private boolean applyCompany() {
        try {
            companyForm.apply(tenant);
            tenantDao.update(tenant);
            return true;
        } catch (RuntimeException ex) {
            new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait();
            return false;
        }
    }

    private boolean applyProfile() {
        try {
            String n = nameField.getText().trim();
            if (!n.isEmpty()) tenant.name = n;
            tenant.phone = blankToNull(phoneField.getText());
            tenant.email = blankToNull(emailField.getText());
            String cur = currencyField.getText().trim();
            if (!cur.isEmpty()) tenant.currency = cur;
            String gst = gstField.getText().trim();
            if (!gst.isEmpty()) tenant.gstPercent = new BigDecimal(gst);
            String loc = localeBox.getValue();
            if (loc != null) tenant.locale = loc;
            tenantDao.update(tenant);
            return true;
        } catch (NumberFormatException ex) {
            new Alert(Alert.AlertType.ERROR, "GST % must be a number").showAndWait();
            return false;
        } catch (RuntimeException ex) {
            new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait();
            return false;
        }
    }

    private void finish() {
        tenant.setupCompleted = true;
        tenantDao.markSetupCompleted(tenant.id);
        onFinish.run();
    }

    private static String blankToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
