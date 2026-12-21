package com.campuslostfound.database;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.sql.DriverManager;
import java.util.Properties;

public class DatabaseConfig {

    private static final Logger LOG = LoggerFactory.getLogger(DatabaseConfig.class);

    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/campus_lost_found?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    /**
     * Seconds to wait for the TCP, TLS and login handshake before giving up.
     *
     * <p>Without a limit, a dead or firewalled database makes every request hang
     * until the host times it out, which on a free hosting instance looks like the
     * site is broken rather than the database being unreachable.
     *
     * <p>Twenty seconds is deliberate. A serverless database that scales to zero
     * when idle, such as TiDB Cloud Starter, has to start an instance before it can
     * complete the handshake, and that can take far longer than a warm server. An
     * earlier version of this used five seconds, which made every request fail
     * during a cold start and, because a failed attempt never establishes the
     * connection that would have warmed the instance, kept failing indefinitely.
     *
     * <p>Override with DB_CONNECT_TIMEOUT_SECONDS when a host needs a different
     * number; the value is read once at startup.
     */
    private static final int DEFAULT_CONNECT_TIMEOUT_SECONDS = 20;
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private static String url;
    private static String user;
    private static String password;
    private static boolean initialized = false;

    private DatabaseConfig() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }

        Properties props = new Properties();
        boolean loadedFromFile = false;

        try (InputStream in = DatabaseConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
                loadedFromFile = true;
            }
        } catch (Exception ignored) {
        }

        if (!loadedFromFile) {
            File localFile = new File("src/main/resources/db.properties");
            if (localFile.exists()) {
                try (InputStream in = new FileInputStream(localFile)) {
                    props.load(in);
                    loadedFromFile = true;
                } catch (Exception ignored) {
                }
            }
        }

        String envUrl = System.getenv("DB_URL");
        String envUser = System.getenv("DB_USER");
        String envPassword = System.getenv("DB_PASSWORD");

        url = (envUrl != null && !envUrl.trim().isEmpty())
                ? envUrl.trim()
                : props.getProperty("db.url", DEFAULT_URL);

        user = (envUser != null && !envUser.trim().isEmpty())
                ? envUser.trim()
                : props.getProperty("db.user", DEFAULT_USER);

        password = (envPassword != null)
                ? envPassword
                : props.getProperty("db.password", DEFAULT_PASSWORD);

        // Applies to every DriverManager.getConnection in the app. Note this is a
        // LOGIN timeout and it takes precedence over connectTimeout in the JDBC URL:
        // the driver uses it for the socket connect, so raising connectTimeout alone
        // has no effect while this is set.
        int timeoutSeconds = connectTimeoutSeconds();
        DriverManager.setLoginTimeout(timeoutSeconds);
        LOG.info("Database connection timeout is {} seconds (set DB_CONNECT_TIMEOUT_SECONDS to change it).", timeoutSeconds);

        initialized = true;
    }

    private static int connectTimeoutSeconds() {
        String override = System.getenv("DB_CONNECT_TIMEOUT_SECONDS");
        if (override != null && !override.trim().isEmpty()) {
            try {
                int seconds = Integer.parseInt(override.trim());
                if (seconds >= 1 && seconds <= 300) {
                    return seconds;
                }
                LOG.warn("DB_CONNECT_TIMEOUT_SECONDS={} is outside 1-300; using {}.", override.trim(), DEFAULT_CONNECT_TIMEOUT_SECONDS);
            } catch (NumberFormatException ex) {
                LOG.warn("DB_CONNECT_TIMEOUT_SECONDS={} is not a number; using {}.", override.trim(), DEFAULT_CONNECT_TIMEOUT_SECONDS);
            }
        }
        return DEFAULT_CONNECT_TIMEOUT_SECONDS;
    }

    public static synchronized String getUrl() {
        init();
        return url;
    }

    public static synchronized String getUser() {
        init();
        return user;
    }

    public static synchronized String getPassword() {
        init();
        return password;
    }

    public static synchronized void setCredentials(String testUrl, String testUser, String testPassword) {
        url = testUrl;
        user = testUser;
        password = testPassword;
        initialized = true;
    }

    public static synchronized void reset() {
        initialized = false;
        url = null;
        user = null;
        password = null;
    }
}
