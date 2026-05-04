package com.ams;

import com.ams.config.Database;
import com.ams.domain.Session;
import com.ams.domain.Tenant;
import com.ams.i18n.I18n;
import com.ams.pos.PosImportScheduler;
import com.ams.ui.CompanySetupView;
import com.ams.ui.LoginView;
import com.ams.ui.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    private static Stage primary;
    private static PosImportScheduler posScheduler;

    @Override
    public void start(Stage stage) {
        primary = stage;
        Database.migrate();
        stage.setTitle(I18n.t("app.title"));
        showLogin();
        stage.show();
    }

    public static void showLogin() {
        Scene scene = new Scene(new LoginView(App::onLoginSuccess), 480, 360);
        scene.getStylesheets().add(App.class.getResource("/css/app.css").toExternalForm());
        primary.setScene(scene);
        primary.setTitle(I18n.t("app.title"));
        primary.setResizable(false);
    }

    private static void onLoginSuccess() {
        if (posScheduler == null) {
            posScheduler = new PosImportScheduler();
            posScheduler.start();
        }
        Tenant t = Session.tenant();
        if (t != null && !t.setupCompleted) {
            showSetup(t);
        } else {
            showMain();
        }
    }

    private static void showSetup(Tenant t) {
        Scene scene = new Scene(new CompanySetupView(t, App::showMain), 1280, 800);
        scene.getStylesheets().add(App.class.getResource("/css/app.css").toExternalForm());
        primary.setScene(scene);
        primary.setResizable(true);
        primary.setMaximized(true);
    }

    public static void showMain() {
        Scene scene = new Scene(new MainView(), 1280, 800);
        scene.getStylesheets().add(App.class.getResource("/css/app.css").toExternalForm());
        primary.setScene(scene);
        primary.setResizable(true);
        primary.setMaximized(true);
    }

    @Override
    public void stop() {
        if (posScheduler != null) posScheduler.stop();
        Database.shutdown();
    }

    public static void main(String[] args) { launch(args); }
}
