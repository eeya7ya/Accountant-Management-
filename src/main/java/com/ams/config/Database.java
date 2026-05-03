package com.ams.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

public final class Database {

    private static volatile HikariDataSource dataSource;

    private Database() {}

    public static synchronized DataSource ds() {
        if (dataSource == null) {
            AppConfig cfg = AppConfig.get();
            HikariConfig h = new HikariConfig();
            h.setJdbcUrl(cfg.s("db.url"));
            h.setUsername(cfg.s("db.user"));
            h.setPassword(cfg.s("db.password"));
            h.setMaximumPoolSize(cfg.i("db.poolSize", 10));
            h.setPoolName("ams-pool");
            h.addDataSourceProperty("ApplicationName", "AccountingManagement");
            dataSource = new HikariDataSource(h);
        }
        return dataSource;
    }

    public static Connection conn() throws SQLException {
        return ds().getConnection();
    }

    public static void migrate() {
        Flyway flyway = Flyway.configure()
                .dataSource(ds())
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .load();
        flyway.migrate();
    }

    public static void shutdown() {
        if (dataSource != null) dataSource.close();
    }
}
