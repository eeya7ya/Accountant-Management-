package com.ams.ui;

import com.ams.domain.Tenant;
import com.ams.i18n.I18n;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.util.List;

/**
 * Two-column form that edits a {@link Tenant}. Reused by the first-time
 * setup wizard and by the editable Company tab.
 */
public class CompanyForm extends GridPane {

    private static final List<String> COUNTRIES = List.of(
            "Jordan", "Saudi Arabia", "United Arab Emirates", "Kuwait",
            "Qatar", "Bahrain", "Oman", "Egypt", "Lebanon", "Iraq",
            "Syria", "Palestine", "Yemen", "Morocco", "Tunisia", "Algeria");

    private static final String[] MONTHS = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"};

    private final TextField nameField    = new TextField();
    private final TextField trnField     = new TextField();
    private final TextField phoneField   = new TextField();
    private final TextField emailField   = new TextField();
    private final TextArea  addressField = new TextArea();
    private final ComboBox<String>  countryBox  = new ComboBox<>();
    private final ComboBox<String>  fyStartBox  = new ComboBox<>();
    private final TextField currencyField = new TextField();
    private final TextField gstField      = new TextField();
    private final ComboBox<String>  localeBox   = new ComboBox<>();
    private final TextField logoPathField = new TextField();

    private final boolean coreOnly;

    /**
     * @param coreOnly if true, only the fields shown on the wizard's first
     *                 step (tax / address / country / FY-start / logo) are added.
     */
    public CompanyForm(Tenant t, boolean coreOnly) {
        this.coreOnly = coreOnly;

        setHgap(16);
        setVgap(10);
        setPadding(new Insets(8));

        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(110);
        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setHgrow(Priority.ALWAYS);
        fieldCol.setFillWidth(true);
        getColumnConstraints().addAll(labelCol, fieldCol, labelCol, fieldCol);

        countryBox.getItems().addAll(COUNTRIES);
        countryBox.setMaxWidth(Double.MAX_VALUE);

        fyStartBox.getItems().addAll(MONTHS);
        fyStartBox.setMaxWidth(Double.MAX_VALUE);

        localeBox.getItems().addAll("en", "ar");
        localeBox.setMaxWidth(Double.MAX_VALUE);

        addressField.setPrefRowCount(3);
        addressField.setWrapText(true);

        Button browseLogo = new Button("Browse...");
        browseLogo.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Choose company logo");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    "Images", "*.png", "*.jpg", "*.jpeg", "*.gif"));
            File f = fc.showOpenDialog(getScene() == null ? null : getScene().getWindow());
            if (f != null) logoPathField.setText(f.getAbsolutePath());
        });
        HBox logoRow = new HBox(8, logoPathField, browseLogo);
        HBox.setHgrow(logoPathField, Priority.ALWAYS);

        int r = 0;
        if (coreOnly) {
            // Step 1 layout (mirrors the screenshot).
            add(new Label(I18n.t("company.tax_number")), 0, r);
            add(trnField,                                1, r);
            add(new Label(I18n.t("company.fy_start")),   2, r);
            add(fyStartBox,                              3, r);
            r++;
            Label addrLbl = new Label(I18n.t("company.address"));
            add(addrLbl,       0, r);
            add(addressField,  1, r);
            add(new Label(I18n.t("company.logo")), 2, r);
            add(logoRow,                            3, r);
            r++;
            add(new Label(I18n.t("company.country")), 0, r);
            add(countryBox,                            1, r);
        } else {
            // Full Company tab.
            add(new Label(I18n.t("company.name")),       0, r);
            add(nameField,                                1, r);
            add(new Label(I18n.t("company.tax_number")),  2, r);
            add(trnField,                                  3, r);
            r++;
            add(new Label(I18n.t("company.phone")),  0, r);
            add(phoneField,                           1, r);
            add(new Label(I18n.t("company.email")),  2, r);
            add(emailField,                           3, r);
            r++;
            add(new Label(I18n.t("company.address")), 0, r);
            add(addressField,                          1, r);
            add(new Label(I18n.t("company.logo")),    2, r);
            add(logoRow,                               3, r);
            r++;
            add(new Label(I18n.t("company.country")),  0, r);
            add(countryBox,                             1, r);
            add(new Label(I18n.t("company.fy_start")), 2, r);
            add(fyStartBox,                             3, r);
            r++;
            add(new Label(I18n.t("company.currency")), 0, r);
            add(currencyField,                          1, r);
            add(new Label(I18n.t("company.gst")),      2, r);
            add(gstField,                               3, r);
            r++;
            add(new Label(I18n.t("company.locale")),   0, r);
            add(localeBox,                              1, r);
        }

        load(t);
    }

    /** Profile-step form for the wizard. */
    public static GridPane profileForm(Tenant t,
                                       TextField name, TextField phone, TextField email,
                                       TextField currency, TextField gst,
                                       ComboBox<String> locale) {
        GridPane g = new GridPane();
        g.setHgap(16);
        g.setVgap(10);
        g.setPadding(new Insets(8));
        ColumnConstraints lc = new ColumnConstraints(); lc.setMinWidth(110);
        ColumnConstraints fc = new ColumnConstraints(); fc.setHgrow(Priority.ALWAYS); fc.setFillWidth(true);
        g.getColumnConstraints().addAll(lc, fc, lc, fc);

        locale.getItems().addAll("en", "ar");
        locale.setMaxWidth(Double.MAX_VALUE);

        if (t != null) {
            name.setText(nullSafe(t.name));
            phone.setText(nullSafe(t.phone));
            email.setText(nullSafe(t.email));
            currency.setText(nullSafe(t.currency));
            gst.setText(t.gstPercent == null ? "" : t.gstPercent.toPlainString());
            locale.getSelectionModel().select(t.locale == null ? "en" : t.locale);
        }

        int r = 0;
        g.add(new Label(I18n.t("company.name")),  0, r); g.add(name,  1, r);
        g.add(new Label(I18n.t("company.phone")), 2, r); g.add(phone, 3, r); r++;
        g.add(new Label(I18n.t("company.email")), 0, r); g.add(email, 1, r);
        g.add(new Label(I18n.t("company.locale")),2, r); g.add(locale,3, r); r++;
        g.add(new Label(I18n.t("company.currency")), 0, r); g.add(currency, 1, r);
        g.add(new Label(I18n.t("company.gst")),      2, r); g.add(gst,      3, r);
        return g;
    }

    private void load(Tenant t) {
        if (t == null) return;
        nameField.setText(nullSafe(t.name));
        trnField.setText(nullSafe(t.trn));
        phoneField.setText(nullSafe(t.phone));
        emailField.setText(nullSafe(t.email));
        addressField.setText(nullSafe(t.address));
        countryBox.getSelectionModel().select(countryDisplay(t.country));
        fyStartBox.getSelectionModel().select(monthFromMmDd(t.financialYearStart));
        currencyField.setText(nullSafe(t.currency));
        gstField.setText(t.gstPercent == null ? "" : t.gstPercent.toPlainString());
        localeBox.getSelectionModel().select(t.locale == null ? "en" : t.locale);
        logoPathField.setText(nullSafe(t.logoPath));
    }

    /** Push current field values onto the given tenant. */
    public void apply(Tenant t) {
        if (!coreOnly) {
            String n = nameField.getText().trim();
            if (!n.isEmpty()) t.name = n;
            t.phone = blankToNull(phoneField.getText());
            t.email = blankToNull(emailField.getText());
            String cur = currencyField.getText().trim();
            if (!cur.isEmpty()) t.currency = cur;
            String gst = gstField.getText().trim();
            if (!gst.isEmpty()) t.gstPercent = new BigDecimal(gst);
            String loc = localeBox.getValue();
            if (loc != null) t.locale = loc;
        }
        t.trn = blankToNull(trnField.getText());
        t.address = blankToNull(addressField.getText());
        String country = countryBox.getValue();
        if (country != null) t.country = countryCode(country);
        String month = fyStartBox.getValue();
        if (month != null) t.financialYearStart = mmDdFromMonth(month);
        t.logoPath = blankToNull(logoPathField.getText());
    }

    private static String nullSafe(String s) { return s == null ? "" : s; }
    private static String blankToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static String monthFromMmDd(String mmdd) {
        if (mmdd == null || mmdd.length() < 2) return MONTHS[0];
        try {
            int m = Integer.parseInt(mmdd.substring(0, 2));
            if (m >= 1 && m <= 12) return MONTHS[m - 1];
        } catch (NumberFormatException ignored) { }
        return MONTHS[0];
    }

    private static String mmDdFromMonth(String month) {
        for (int i = 0; i < MONTHS.length; i++) {
            if (MONTHS[i].equals(month)) return String.format("%02d-01", i + 1);
        }
        return "01-01";
    }

    /** Maps ISO country code (e.g. "JO") to display name; falls back to the code. */
    private static String countryDisplay(String code) {
        if (code == null) return "Jordan";
        return switch (code) {
            case "JO" -> "Jordan";
            case "SA" -> "Saudi Arabia";
            case "AE" -> "United Arab Emirates";
            case "KW" -> "Kuwait";
            case "QA" -> "Qatar";
            case "BH" -> "Bahrain";
            case "OM" -> "Oman";
            case "EG" -> "Egypt";
            case "LB" -> "Lebanon";
            case "IQ" -> "Iraq";
            case "SY" -> "Syria";
            case "PS" -> "Palestine";
            case "YE" -> "Yemen";
            case "MA" -> "Morocco";
            case "TN" -> "Tunisia";
            case "DZ" -> "Algeria";
            default -> "Jordan";
        };
    }

    private static String countryCode(String name) {
        return switch (name) {
            case "Jordan" -> "JO";
            case "Saudi Arabia" -> "SA";
            case "United Arab Emirates" -> "AE";
            case "Kuwait" -> "KW";
            case "Qatar" -> "QA";
            case "Bahrain" -> "BH";
            case "Oman" -> "OM";
            case "Egypt" -> "EG";
            case "Lebanon" -> "LB";
            case "Iraq" -> "IQ";
            case "Syria" -> "SY";
            case "Palestine" -> "PS";
            case "Yemen" -> "YE";
            case "Morocco" -> "MA";
            case "Tunisia" -> "TN";
            case "Algeria" -> "DZ";
            default -> "JO";
        };
    }
}
