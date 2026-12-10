package com.questiu.scheduler.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Single point of JDBC connection configuration (Section 3.3 - Data layer).
 * Points at the 'smartshift' database.
 *
 * allowPublicKeyRetrieval=true was added after hitting "Public Key Retrieval
 * is not allowed" on login: MySQL 8's default caching_sha2_password auth
 * plugin needs to fetch the server's RSA public key to hash the password,
 * and the JDBC driver refuses to do that over an unencrypted connection
 * (useSSL=false) unless this flag is explicitly set. This is safe for a
 * local-only prototype talking to localhost; it would NOT be appropriate
 * for a real deployment over an untrusted network without SSL.
 *
 * SECURITY NOTE: the password is read from the SMARTSHIFT_DB_PASSWORD
 * environment variable instead of being hardcoded, since this repo is
 * public on GitHub. Set it before running, e.g.:
 *   Windows (cmd):        set SMARTSHIFT_DB_PASSWORD=your_password
 *   Windows (PowerShell): $env:SMARTSHIFT_DB_PASSWORD="your_password"
 *   macOS/Linux:          export SMARTSHIFT_DB_PASSWORD=your_password
 * Leave it unset if your local MySQL root password is blank.
 *
 * DATABASE NAME: defaults to 'smartshift'. Set SMARTSHIFT_DB_NAME to use
 * another database on the same server (for example a scratch copy such as
 * 'smartshift_verify' for testing the demo data without touching live data).
 * Only letters, digits and underscores are accepted.
 *
 * If a real password was committed to git history before this change,
 * rotate that MySQL password - deleting it from the latest commit does
 * NOT remove it from earlier commits in the repo's history.
 */
public class DatabaseConnection {
    private static final String DB_NAME = resolveDatabaseName(System.getenv("SMARTSHIFT_DB_NAME"));
    private static final String URL =
            "jdbc:mysql://localhost:3306/" + DB_NAME
                    + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = System.getenv().getOrDefault("SMARTSHIFT_DB_PASSWORD", "");

    /** The database this run is connected to (shown in the window title when it is not the default). */
    public static String databaseName() {
        return DB_NAME;
    }

    /** Returns the configured database name, or 'smartshift' when unset or blank. */
    static String resolveDatabaseName(String fromEnvironment) {
        if (fromEnvironment == null || fromEnvironment.isBlank()) return "smartshift";
        String name = fromEnvironment.trim();
        if (!name.matches("[A-Za-z0-9_]+")) {
            throw new IllegalStateException(
                    "SMARTSHIFT_DB_NAME may contain only letters, digits and underscores: " + name);
        }
        return name;
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
