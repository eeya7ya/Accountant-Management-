package com.ams.i18n;

import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.NodeOrientation;
import javafx.scene.Node;

import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

public final class I18n {

    public static final Locale EN = Locale.ENGLISH;
    public static final Locale AR = new Locale("ar", "JO");

    private static final SimpleObjectProperty<Locale> LOCALE = new SimpleObjectProperty<>(EN);
    private static volatile ResourceBundle bundle = ResourceBundle.getBundle("i18n.messages", EN);

    private I18n() {}

    public static Locale locale() { return LOCALE.get(); }

    public static void setLocale(Locale locale) {
        LOCALE.set(locale);
        bundle = ResourceBundle.getBundle("i18n.messages", locale);
    }

    public static SimpleObjectProperty<Locale> localeProperty() { return LOCALE; }

    public static String t(String key) {
        try { return bundle.getString(key); }
        catch (MissingResourceException e) { return key; }
    }

    public static String t(String key, Object... args) {
        return String.format(t(key), args);
    }

    public static boolean isRtl() { return "ar".equals(LOCALE.get().getLanguage()); }

    public static void applyOrientation(Node root) {
        root.setNodeOrientation(isRtl() ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT);
    }
}
