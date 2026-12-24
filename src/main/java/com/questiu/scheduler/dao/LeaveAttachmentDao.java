package com.questiu.scheduler.dao;

import com.questiu.scheduler.model.LeaveAttachment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

/** Reads leave_attachment (migration 014). Writing happens in LeaveRequestDao, with the request. */
public class LeaveAttachmentDao {

    /**
     * The ids of the requests that have a file. Empty when the table does not
     * exist yet, so the leave screens still work before migration 014 is run.
     */
    public Set<Integer> findLeaveIds() throws SQLException {
        Set<Integer> ids = new HashSet<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT leave_id FROM leave_attachment");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) ids.add(rs.getInt(1));
        } catch (SQLException ex) {
            if (!"42S02".equals(ex.getSQLState())) throw ex;
        }
        return ids;
    }

    /** The file for one request, or null if it has none. */
    public LeaveAttachment find(int leaveId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT file_name, mime_type, content FROM leave_attachment WHERE leave_id = ?")) {
            ps.setInt(1, leaveId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new LeaveAttachment(rs.getString(1), rs.getString(2), rs.getBytes(3)) : null;
            }
        }
    }
}
