package com.questiu.scheduler.dao;

import com.questiu.scheduler.model.Availability;
import com.questiu.scheduler.model.Employee;
import com.questiu.scheduler.model.LeaveRequest;
import com.questiu.scheduler.model.PublicHoliday;
import com.questiu.scheduler.model.Role;
import com.questiu.scheduler.model.Shift;
import com.questiu.scheduler.ui.DashboardData;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Collects what the Dashboard shows for one week. READ-ONLY: it never writes
 * to the database. It reuses the existing DAOs for staff, availability, shifts,
 * leave and holidays, and adds two small queries for the saved roster's
 * compliance report and payroll totals (those tables had save methods only).
 */
public class DashboardDao {

    /** Loads the Dashboard for the week starting on 'weekStart' (a Monday). */
    public DashboardData load(LocalDate weekStart, LocalDate today) throws SQLException {
        DashboardData data = new DashboardData();
        data.weekStart = weekStart;
        data.today = today;

        // Positions to fill in a week = sum of required staff over the weekly shift template.
        int totalPositions = 0;
        for (Shift s : new ShiftDao().findAll()) totalPositions += s.getStaffNeeded();
        data.positionsTotal = totalPositions;

        // The saved roster for this week: prefer the published one, otherwise the newest.
        ScheduleViewDao scheduleDao = new ScheduleViewDao();
        ScheduleViewDao.ScheduleSummary chosen = null;
        for (ScheduleViewDao.ScheduleSummary s : scheduleDao.findSchedules()) {
            if (!s.getWeekStart().equals(weekStart)) continue;
            if (chosen == null || ("APPROVED".equals(s.getStatus()) && !"APPROVED".equals(chosen.getStatus()))) {
                chosen = s;
            }
        }

        Map<String, Double> hoursByName = new HashMap<>();
        if (chosen != null) {
            data.scheduleId = chosen.getScheduleId();
            data.scheduleStatus = chosen.getStatus();
            List<ScheduleViewDao.ShiftRow> rows = scheduleDao.findAssignments(chosen.getScheduleId());
            // Judge a saved week by the coverage saved with it, not by today's staffing numbers.
            data.positionsTotal = DashboardData.savedPositionsTotal(
                    rows.size(), readCoverage(chosen.getScheduleId()), totalPositions);
            data.positionsFilled = Math.min(rows.size(), data.positionsTotal);
            for (ScheduleViewDao.ShiftRow r : rows) hoursByName.merge(r.getEmployeeName(), r.getHours(), Double::sum);
            data.hardViolations = readHardViolations(chosen.getScheduleId());
            data.costs = readCosts(chosen.getScheduleId());
        }

        // Active staff, with the hours they have in the chosen roster (0 when none).
        Map<Integer, String> departments = new HashMap<>();
        for (Role r : new RoleDao().findAll()) departments.put(r.getRoleId(), r.getRoleName());
        Set<Integer> withAvailability = new HashSet<>();
        for (Availability a : new AvailabilityDao().findAll()) withAvailability.add(a.getEmployeeId());
        List<Employee> employees = new ArrayList<>(new EmployeeDao().findAllActive());
        employees.sort((a, b) -> Integer.compare(a.getEmployeeId(), b.getEmployeeId()));
        for (Employee e : employees) {
            data.staff.add(new DashboardData.StaffMember(
                    e.getFullName(),
                    departments.getOrDefault(e.getRoleId(), "Role #" + e.getRoleId()),
                    e.getMaxWeeklyHours().doubleValue(),
                    hoursByName.getOrDefault(e.getFullName(), 0.0),
                    withAvailability.contains(e.getEmployeeId())));
        }

        for (LeaveRequest l : new LeaveRequestDao().findAll(true)) {
            data.pendingLeave.add(new DashboardData.PendingLeave(
                    l.getEmployeeName(), l.getLeaveType().label(), l.getStartDate(), l.getEndDate(), l.getDays()));
        }

        List<DashboardData.Holiday> holidays = new ArrayList<>();
        for (PublicHoliday h : new PublicHolidayDao().findAll()) {
            holidays.add(new DashboardData.Holiday(h.getDate(), h.getDescription()));
        }
        data.nextHoliday = DashboardData.nextHoliday(holidays, today);
        return data;
    }

    /** Hard-rule violations from the saved compliance report; null if the roster has no report. */
    private Integer readHardViolations(int scheduleId) throws SQLException {
        String sql = "SELECT hard_violations FROM compliance_report WHERE schedule_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, scheduleId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("hard_violations") : null;
            }
        }
    }

    /** The coverage percentage saved with the roster; null for a roster without a report. */
    private Double readCoverage(int scheduleId) throws SQLException {
        String sql = "SELECT coverage_percent FROM compliance_report WHERE schedule_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, scheduleId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : null;
            }
        }
    }

    /** Sums of the saved payroll rows; null if the roster has none. */
    private DashboardData.Costs readCosts(int scheduleId) throws SQLException {
        String sql = "SELECT COUNT(*) AS n, COALESCE(SUM(total_pay),0) AS gross, " +
                     "COALESCE(SUM(holiday_pay),0) AS holiday_pay, COALESCE(SUM(employer_epf),0) AS epf, " +
                     "COALESCE(SUM(employer_socso),0) AS socso, COALESCE(SUM(employer_eis),0) AS eis, " +
                     "COALESCE(SUM(net_pay),0) AS net, COALESCE(SUM(employer_total_cost),0) AS employer_total " +
                     "FROM payroll_record WHERE schedule_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, scheduleId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || rs.getInt("n") == 0) return null;
                return new DashboardData.Costs(
                        rs.getDouble("gross"), rs.getDouble("holiday_pay"), rs.getDouble("epf"),
                        rs.getDouble("socso"), rs.getDouble("eis"), rs.getDouble("net"),
                        rs.getDouble("employer_total"));
            }
        }
    }
}
