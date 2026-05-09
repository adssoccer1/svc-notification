package com.example.notification;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Component
public class NotificationDispatcher {

    private final DataSource dataSource;

    public NotificationDispatcher() {
        // ANTI-PATTERN (worker variant): same Hikari misconfig as svc-payment,
        // expressed in a worker that fans out per-row to a slow SMS gateway
        // while holding the connection. Different code shape, identical bug.
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl("jdbc:postgresql://localhost:5432/notifications");
        cfg.setUsername("notif");
        cfg.setPassword("notif");
        cfg.setMaximumPoolSize(10);
        this.dataSource = new HikariDataSource(cfg);
    }

    @Scheduled(fixedDelay = 5000)
    public void dispatchPending() {
        List<PendingNotification> pending = loadPending();
        for (PendingNotification n : pending) {
            try (Connection conn = dataSource.getConnection()) {
                String providerId = SmsGateway.sendBlocking(n.phone(), n.body());
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE notifications SET sent_at = now(), provider_id = ? WHERE id = ?")) {
                    ps.setString(1, providerId);
                    ps.setLong(2, n.id());
                    ps.executeUpdate();
                }
            } catch (SQLException e) {
                throw new RuntimeException("dispatch failed", e);
            }
        }
    }

    private List<PendingNotification> loadPending() {
        List<PendingNotification> out = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT id, phone, body FROM notifications WHERE sent_at IS NULL LIMIT 100");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new PendingNotification(rs.getLong(1), rs.getString(2), rs.getString(3)));
            }
        } catch (SQLException e) {
            throw new RuntimeException("loadPending failed", e);
        }
        return out;
    }

    public record PendingNotification(long id, String phone, String body) {}
}

class SmsGateway {
    static String sendBlocking(String phone, String body) {
        try {
            Thread.sleep(1500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return "sms_" + System.nanoTime();
    }
}
