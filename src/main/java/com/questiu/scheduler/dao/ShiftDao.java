package com.questiu.scheduler.dao;

import com.questiu.scheduler.model.Shift;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Reads shift_definition rows (smartshift schema): the recurring weekly
 * shift template. Unlike the earlier week_plan-scoped design, this table
 * is NOT tied to a specific week - the same template is reused by every
 * schedule run, so there is no weekPlanId parameter here any more.
 */
public class ShiftDao {

    /** Saves new "staff needed" numbers (shift id to number); all of them, or none. */
    public void updateRequiredStaff(Map<Integer, Integer> numbers) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE shift_definition SET required_staff = ? WHERE shift_id = ?")) {
                for (Map.Entry<Integer, Integer> entry : numbers.entrySet()) {
                    ps.setInt(1, entry.getValue());
                    ps.setInt(2, entry.getKey());
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    public List<Shift> findAll() throws SQLException {
        String sql = "SELECT shift_id, role_id, day_of_week, start_time, end_time, required_staff " +
                     "FROM shift_definition";
        List<Shift> shifts = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                shifts.add(new Shift(
                        rs.getInt("shift_id"),
                        DayOfWeekMapper.toInt(rs.getString("day_of_week")),
                        rs.getTime("start_time").toLocalTime(),
                        rs.getTime("end_time").toLocalTime(),
                        rs.getInt("role_id"),
                        rs.getInt("required_staff")
                ));
            }
        }
        return shifts;
    }
}
