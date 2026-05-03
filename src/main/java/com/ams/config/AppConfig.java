package com.ams.config;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class AppConfig {

    private static final AppConfig INSTANCE = new AppConfig();
    private final Properties props = new Properties();

    private AppConfig() {
        try (InputStream in = AppConfig.class.getResourceAsStream("/application.properties")) {
            if (in != null) props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load application.properties", e);
        }
        Path override = Path.of("application.properties");
        if (Files.exists(override)) {
            try (InputStream in = Files.newInputStream(override)) {
                props.load(in);
            } catch (IOException ignored) { }
        }
    }

    public static AppConfig get() { return INSTANCE; }

    public String s(String key) { return props.getProperty(key); }
    public String s(String key, String def) { return props.getProperty(key, def); }
    public int i(String key, int def) {
        String v = props.getProperty(key);
        return v == null ? def : Integer.parseInt(v.trim());
    }
    public boolean b(String key, boolean def) {
        String v = props.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }
    public BigDecimal bd(String key, BigDecimal def) {
        String v = props.getProperty(key);
        return v == null ? def : new BigDecimal(v.trim());
    }
}
