package io.github.gummiangler.smpcore.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.util.*;

public class DatabaseManager {
    private HikariDataSource dataSource;

    /**
     * Initialisiert die Datenbankverbindung mit HikariCP.
     * Konfiguriert die Verbindungseinstellungen und erstellt den DataSource-Pool.
     */
    public void setupDatabase() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("");
        config.setUsername("");
        config.setPassword("");
        config.setMaximumPoolSize(10);
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");

        dataSource = new HikariDataSource(config);
    }

    /**
     * Schliesst die Datenbankverbindung, sofern sie offen ist.
     */
    public void closeConnection(){
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    public HikariDataSource getDataSource() {
        return dataSource;
    }

}
