package com.ams.ui;

import com.ams.i18n.I18n;
import com.ams.service.AuthService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.Locale;

public class LoginView extends StackPane {

    private final AuthService auth = new AuthService();

    public LoginView(Runnable onSuccess) {
        I18n.applyOrientation(this);

        VBox card = new VBox(12);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(360);
        card.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label(I18n.t("login.title"));
        title.getStyleClass().add("title");

        Label subtitle = new Label(I18n.t("app.title"));
        subtitle.getStyleClass().add("subtitle");

        TextField username = new TextField();
        username.setPromptText(I18n.t("login.username"));

        PasswordField password = new PasswordField();
        password.setPromptText(I18n.t("login.password"));

        ComboBox<Locale> langBox = new ComboBox<>();
        langBox.getItems().addAll(I18n.EN, I18n.AR);
        langBox.getSelectionModel().select(I18n.locale());
        langBox.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Locale l) { return l == null ? "" : l.getDisplayLanguage(l); }
            @Override public Locale fromString(String s) { return null; }
        });
        langBox.setOnAction(e -> {
            I18n.setLocale(langBox.getValue());
            // simplest reload: re-instantiate scene
            getScene().setRoot(new LoginView(onSuccess));
        });

        Label error = new Label();
        error.setStyle("-fx-text-fill: #dc2626;");
        error.setVisible(false);

        Button submit = new Button(I18n.t("login.submit"));
        submit.getStyleClass().add("btn-primary");
        submit.setMaxWidth(Double.MAX_VALUE);
        submit.setOnAction(e -> {
            error.setVisible(false);
            auth.login(username.getText().trim(), password.getText())
                    .ifPresentOrElse(
                            u -> onSuccess.run(),
                            () -> { error.setText(I18n.t("login.error")); error.setVisible(true); });
        });
        password.setOnAction(submit.getOnAction());

        HBox langRow = new HBox(8, new Label(I18n.t("login.language") + ":"), langBox);
        langRow.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(title, subtitle, new Separator(),
                new Label(I18n.t("login.username")), username,
                new Label(I18n.t("login.password")), password,
                error, submit, new Separator(), langRow);

        setPadding(new Insets(40));
        setStyle("-fx-background-color: linear-gradient(to bottom right, #eef2ff, #e0e7ff);");
        getChildren().add(card);
    }
}
