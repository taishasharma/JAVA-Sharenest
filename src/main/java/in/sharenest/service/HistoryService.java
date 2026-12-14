package in.sharenest.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import in.sharenest.db.Database;

public class HistoryService {

    public record HistoryRow(
            int bookingId,
            String itemName,
            Timestamp requestedAt,
            int requestedHours,
            Timestamp borrowedAt,
            Timestamp dueAt,
            Timestamp returnedAt,
            String status,
            BigDecimal baseAmount,
            BigDecimal lateFee,
            String ownerPhone
    ) {}

    public List<HistoryRow> getBorrowingHistory(int userId)
            throws SQLException {

        List<HistoryRow> rows = new ArrayList<>();

        String sql = """
                SELECT b.id, i.item_name, b.requested_at,
                       b.requested_hours, b.borrowed_at, b.due_at,
                       b.returned_at, b.status, b.base_amount,
                       b.late_fee, u.phone_number AS owner_phone
                FROM borrowings b
                JOIN items i ON b.item_id=i.id
                JOIN users u ON i.owner_id=u.id
                WHERE b.borrower_id=?
                ORDER BY b.requested_at DESC
                """;

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setInt(1, userId);

            try (ResultSet r = p.executeQuery()) {

                while (r.next()) {

                    rows.add(new HistoryRow(
                            r.getInt("id"),
                            r.getString("item_name"),
                            r.getTimestamp("requested_at"),
                            r.getInt("requested_hours"),
                            r.getTimestamp("borrowed_at"),
                            r.getTimestamp("due_at"),
                            r.getTimestamp("returned_at"),
                            r.getString("status"),
                            r.getBigDecimal("base_amount"),
                            r.getBigDecimal("late_fee"),
                            r.getString("owner_phone")
                    ));
                }
            }
        }

        return rows;
    }
}