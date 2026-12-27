package com.questiu.scheduler.dao;

import com.questiu.scheduler.model.PayrollRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Persists computed payroll (Section 3.5, extended for item #4 holiday pay
 * and item #5 EPF/SOCSO/EIS) into payroll_record, for a given schedule_id
 * from ScheduleDao.create(). total_pay is NOT inserted - it's a MySQL
 * GENERATED ALWAYS column (regular_pay + overtime_pay + holiday_pay),
 * computed by the database itself.
 */
public class PayrollRecordDao {

    /** One saved pay line, as shown on the HR Payroll screen. */
    public record Line(String employee, double hours, double overtimeHours, double holidayPay, double gross,
                       double epf, double socso, double eis, double net, double employerCost) {}

    public List<Line> findBySchedule(int scheduleId) throws SQLException {
        String sql = "SELECT e.full_name, p.regular_hours + p.overtime_hours + p.holiday_hours AS hours, " +
                "p.overtime_hours, p.holiday_pay, p.total_pay, p.employee_epf, p.employee_socso, " +
                "p.employee_eis, p.net_pay, p.employer_total_cost " +
                "FROM payroll_record p JOIN employee e ON e.employee_id = p.employee_id " +
                "WHERE p.schedule_id = ? ORDER BY e.employee_id";
        List<Line> lines = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, scheduleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lines.add(new Line(rs.getString(1), rs.getDouble(2), rs.getDouble(3), rs.getDouble(4),
                            rs.getDouble(5), rs.getDouble(6), rs.getDouble(7), rs.getDouble(8),
                            rs.getDouble(9), rs.getDouble(10)));
                }
            }
        }
        return lines;
    }

    public void saveAll(int scheduleId, List<PayrollRecord> payroll) throws SQLException {
        String sql = "INSERT INTO payroll_record (" +
                "schedule_id, employee_id, regular_hours, overtime_hours, holiday_hours, " +
                "regular_pay, overtime_pay, holiday_pay, " +
                "employee_epf, employer_epf, employee_socso, employer_socso, " +
                "employee_eis, employer_eis, net_pay, employer_total_cost" +
                ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (PayrollRecord p : payroll) {
                PayrollRecord.StatutoryBreakdown st = p.getStatutory();
                ps.setInt(1, scheduleId);
                ps.setInt(2, p.getEmployeeId());
                ps.setBigDecimal(3, java.math.BigDecimal.valueOf(p.getRegularHours()).setScale(2, java.math.RoundingMode.HALF_UP));
                ps.setBigDecimal(4, java.math.BigDecimal.valueOf(p.getOvertimeHours()).setScale(2, java.math.RoundingMode.HALF_UP));
                ps.setBigDecimal(5, java.math.BigDecimal.valueOf(p.getHolidayHours()).setScale(2, java.math.RoundingMode.HALF_UP));
                ps.setBigDecimal(6, p.getRegularPay());
                ps.setBigDecimal(7, p.getOvertimePay());
                ps.setBigDecimal(8, p.getHolidayPay());
                ps.setBigDecimal(9, st.getEmployeeEpf());
                ps.setBigDecimal(10, st.getEmployerEpf());
                ps.setBigDecimal(11, st.getEmployeeSocso());
                ps.setBigDecimal(12, st.getEmployerSocso());
                ps.setBigDecimal(13, st.getEmployeeEis());
                ps.setBigDecimal(14, st.getEmployerEis());
                ps.setBigDecimal(15, st.getNetPay());
                ps.setBigDecimal(16, st.getEmployerTotalCost());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
