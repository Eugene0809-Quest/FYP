package com.questiu.scheduler.dao;

import com.questiu.scheduler.model.UserRole;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Messages from the admin to the manager or HR (table feedback, migration 016). */
public class FeedbackDao {

    public static final int MAX_LENGTH = 500;

    /** One message. reply and doneAt are null while it is still open. */
    public record Item(int id, UserRole recipient, String message, String sentAt, String reply, String doneAt) {
        public boolean done() { return doneAt != null; }
    }

    public void send(int senderId, List<UserRole> recipients, String message) throws SQLException {
        String sql = "INSERT INTO feedback (sender_id, recipient, message) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (UserRole role : recipients) {
                ps.setInt(1, senderId);
                ps.setString(2, role.name());
                ps.setString(3, message);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Newest first. The admin sees every message, the manager and HR only their own. */
    public List<Item> findFor(UserRole viewer) throws SQLException {
        boolean all = viewer == UserRole.ADMIN;
        String sql = "SELECT feedback_id, recipient, message, DATE_FORMAT(created_at, '%d/%m/%Y %H:%i'), reply, " +
                "DATE_FORMAT(done_at, '%d/%m/%Y %H:%i') FROM feedback " +
                (all ? "" : "WHERE recipient = ? ") + "ORDER BY feedback_id DESC";
        List<Item> items = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (!all) ps.setString(1, viewer.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(new Item(rs.getInt(1), UserRole.valueOf(rs.getString(2)), rs.getString(3),
                            rs.getString(4), rs.getString(5), rs.getString(6)));
                }
            }
        }
        return items;
    }

    public void markDone(int feedbackId, UserRole recipient, String reply) throws SQLException {
        String sql = "UPDATE feedback SET reply = ?, done_at = NOW() " +
                "WHERE feedback_id = ? AND recipient = ? AND done_at IS NULL";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, reply.isEmpty() ? null : reply);
            ps.setInt(2, feedbackId);
            ps.setString(3, recipient.name());
            ps.executeUpdate();
        }
    }

    public int countOpen(UserRole recipient) {
        String sql = "SELECT COUNT(*) FROM feedback WHERE recipient = ? AND done_at IS NULL";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, recipient.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ex) {
            return 0; // the screen itself reports database problems
        }
    }
}
