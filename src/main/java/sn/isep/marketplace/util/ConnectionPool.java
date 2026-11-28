package sn.isep.marketplace.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class ConnectionPool {
    private static ConnectionPool instance;

    private final String url;
    private final String user;
    private final String password;
    private final int maxSize;
    private final BlockingQueue<Connection> pool;

    public ConnectionPool(String url, String user, String password, int maxSize) {
        this.url = url;
        this.user = user;
        this.password = password;
        this.maxSize = Math.max(1, maxSize);
        this.pool = new ArrayBlockingQueue<>(this.maxSize);
        initialiser();
    }

    public static synchronized ConnectionPool getInstance() {
        if (instance == null) {
            instance = new ConnectionPool(
                    ConfigManager.get("db.url", "jdbc:mysql://localhost:3306/place_marche?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"),
                    ConfigManager.get("db.user", "root"),
                    ConfigManager.get("db.password", ""),
                    ConfigManager.getInt("db.pool.size", 15)
            );
        }
        return instance;
    }

    private void initialiser() {
        for (int i = 0; i < maxSize; i++) {
            try {
                pool.offer(creerNouvelleConnexion());
            } catch (SQLException e) {
                throw new IllegalStateException("Erreur initialisation pool JDBC : " + e.getMessage(), e);
            }
        }
    }

    private Connection creerNouvelleConnexion() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public Connection getConnection() throws SQLException {
        try {
            Connection conn = pool.poll(5, TimeUnit.SECONDS);
            if (conn == null) {
                return creerNouvelleConnexion();
            }
            if (conn.isClosed() || !conn.isValid(2)) {
                return creerNouvelleConnexion();
            }
            return conn;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Attente de connexion interrompue", e);
        }
    }

    public void releaseConnection(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            if (!conn.getAutoCommit()) {
                conn.setAutoCommit(true);
            }
            if (conn.isClosed() || !pool.offer(conn)) {
                conn.close();
            }
        } catch (SQLException ignored) {
        }
    }

    public Connection openDirectConnection() throws SQLException {
        return creerNouvelleConnexion();
    }

    public void closeAll() {
        Connection c;
        while ((c = pool.poll()) != null) {
            try {
                c.close();
            } catch (SQLException ignored) {
            }
        }
    }
}
