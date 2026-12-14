package in.sharenest.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import in.sharenest.db.Database;

public class BorrowingService {

    public record ReturnReceipt(
            int bookingId,
            BigDecimal baseAmount,
            BigDecimal advancePaid,
            BigDecimal lateFee,
            BigDecimal finalAmount,
            long lateHours
    ) {}

    public record RequestRow(
            int bookingId,
            int itemId,
            String itemName,
            String borrowerName,
            String borrowerPhone,
            int requestedHours,
            BigDecimal baseAmount,
            BigDecimal advanceAmount,
            String status,
            Timestamp requestedAt
    ) {}

    // CUSTOMER SENDS REQUEST
    public int requestBorrow(int itemId, int borrowerId, int hours)
            throws SQLException {

        if (hours < 1 || hours > 720) {
            throw new IllegalArgumentException(
                    "Duration must be between 1 and 720 hours."
            );
        }

        try (Connection c = Database.getConnection()) {

            c.setAutoCommit(false);

            try {
                int owner;
                BigDecimal price;

                try (PreparedStatement p = c.prepareStatement(
                        "SELECT owner_id,rental_price,is_available " +
                        "FROM items WHERE id=? FOR UPDATE")) {

                    p.setInt(1, itemId);

                    try (ResultSet r = p.executeQuery()) {

                        if (!r.next() || !r.getBoolean("is_available")) {
                            throw new IllegalArgumentException(
                                    "Item is unavailable."
                            );
                        }

                        owner = r.getInt("owner_id");
                        price = r.getBigDecimal("rental_price");
                    }
                }

                if (owner == borrowerId) {
                    throw new IllegalArgumentException(
                            "You cannot request your own item."
                    );
                }

                BigDecimal total = price.add(
                        new BigDecimal("50")
                                .multiply(BigDecimal.valueOf(hours - 1))
                ).setScale(2, RoundingMode.HALF_UP);

                BigDecimal advance = total
                        .multiply(new BigDecimal("0.50"))
                        .setScale(2, RoundingMode.HALF_UP);

                int booking;

                String sql = """
                        INSERT INTO borrowings
                        (item_id, borrower_id, requested_hours,
                         requested_at, borrowed_at, due_at,
                         base_amount, advance_amount, status)
                        VALUES (?, ?, ?, NOW(), NULL, NULL, ?, ?, 'PENDING')
                        """;

                try (PreparedStatement p = c.prepareStatement(
                        sql,
                        Statement.RETURN_GENERATED_KEYS
                )) {

                    p.setInt(1, itemId);
                    p.setInt(2, borrowerId);
                    p.setInt(3, hours);
                    p.setBigDecimal(4, total);
                    p.setBigDecimal(5, advance);

                    p.executeUpdate();

                    try (ResultSet k = p.getGeneratedKeys()) {
                        if (!k.next()) {
                            throw new SQLException(
                                    "Could not create request."
                            );
                        }

                        booking = k.getInt(1);
                    }
                }

                // Item remains available until owner accepts.
                c.commit();

                return booking;

            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;

            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    // OWNER VIEW: INCOMING REQUESTS
    public List<RequestRow> getOwnerRequests(int ownerId)
            throws SQLException {

        List<RequestRow> rows = new ArrayList<>();

        String sql = """
                SELECT b.id, b.item_id, i.item_name,
                       u.full_name, u.phone_number,
                       b.requested_hours, b.base_amount,
                       b.advance_amount, b.status, b.requested_at
                FROM borrowings b
                JOIN items i ON b.item_id=i.id
                JOIN users u ON b.borrower_id=u.id
                WHERE i.owner_id=?
                  AND b.status IN ('PENDING','ACCEPTED')
                ORDER BY b.requested_at DESC
                """;

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setInt(1, ownerId);

            try (ResultSet r = p.executeQuery()) {

                while (r.next()) {
                    rows.add(new RequestRow(
                            r.getInt("id"),
                            r.getInt("item_id"),
                            r.getString("item_name"),
                            r.getString("full_name"),
                            r.getString("phone_number"),
                            r.getInt("requested_hours"),
                            r.getBigDecimal("base_amount"),
                            r.getBigDecimal("advance_amount"),
                            r.getString("status"),
                            r.getTimestamp("requested_at")
                    ));
                }
            }
        }

        return rows;
    }

    // OWNER ACCEPTS REQUEST
    public void acceptRequest(int bookingId, int ownerId)
            throws SQLException {

        try (Connection c = Database.getConnection()) {

            c.setAutoCommit(false);

            try {
                int itemId;

                try (PreparedStatement p = c.prepareStatement(
                        "SELECT item_id FROM borrowings " +
                        "WHERE id=? AND status='PENDING' FOR UPDATE")) {

                    p.setInt(1, bookingId);

                    try (ResultSet r = p.executeQuery()) {
                        if (!r.next()) {
                            throw new IllegalArgumentException(
                                    "Pending request not found."
                            );
                        }

                        itemId = r.getInt("item_id");
                    }
                }

                boolean available;

                try (PreparedStatement p = c.prepareStatement(
                        "SELECT is_available FROM items " +
                        "WHERE id=? AND owner_id=? FOR UPDATE")) {

                    p.setInt(1, itemId);
                    p.setInt(2, ownerId);

                    try (ResultSet r = p.executeQuery()) {
                        if (!r.next()) {
                            throw new IllegalArgumentException(
                                    "This item does not belong to you."
                            );
                        }

                        available = r.getBoolean("is_available");
                    }
                }

                if (!available) {
                    throw new IllegalArgumentException(
                            "Another request has already been accepted."
                    );
                }

                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE borrowings SET status='ACCEPTED' " +
                        "WHERE id=? AND status='PENDING'")) {

                    p.setInt(1, bookingId);

                    if (p.executeUpdate() != 1) {
                        throw new IllegalArgumentException(
                                "Request could not be accepted."
                        );
                    }
                }

                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE items SET is_available=FALSE WHERE id=?")) {

                    p.setInt(1, itemId);
                    p.executeUpdate();
                }

                c.commit();

            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;

            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    // OWNER REJECTS REQUEST
    public void rejectRequest(int bookingId, int ownerId)
            throws SQLException {

        String sql = """
                UPDATE borrowings b
                JOIN items i ON b.item_id=i.id
                SET b.status='REJECTED'
                WHERE b.id=?
                  AND i.owner_id=?
                  AND b.status='PENDING'
                """;

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setInt(1, bookingId);
            p.setInt(2, ownerId);

            if (p.executeUpdate() != 1) {
                throw new IllegalArgumentException(
                        "Pending request not found or not yours."
                );
            }
        }
    }

    // OWNER CONFIRMS PHYSICAL PICKUP
    public void confirmPickup(int bookingId, int ownerId)
            throws SQLException {

        try (Connection c = Database.getConnection()) {

            c.setAutoCommit(false);

            try {
                int borrower;
                int hours;
                BigDecimal advance;

                String sql = """
                        SELECT b.borrower_id, b.requested_hours,
                               b.advance_amount
                        FROM borrowings b
                        JOIN items i ON b.item_id=i.id
                        WHERE b.id=?
                          AND i.owner_id=?
                          AND b.status='ACCEPTED'
                        FOR UPDATE
                        """;

                try (PreparedStatement p = c.prepareStatement(sql)) {

                    p.setInt(1, bookingId);
                    p.setInt(2, ownerId);

                    try (ResultSet r = p.executeQuery()) {

                        if (!r.next()) {
                            throw new IllegalArgumentException(
                                    "Accepted request not found."
                            );
                        }

                        borrower = r.getInt("borrower_id");
                        hours = r.getInt("requested_hours");
                        advance = r.getBigDecimal("advance_amount");
                    }
                }

                LocalDateTime now = LocalDateTime.now();
                LocalDateTime due = now.plusHours(hours);

                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE borrowings SET borrowed_at=?, due_at=?, " +
                        "status='ACTIVE' WHERE id=?")) {

                    p.setTimestamp(1, Timestamp.valueOf(now));
                    p.setTimestamp(2, Timestamp.valueOf(due));
                    p.setInt(3, bookingId);
                    p.executeUpdate();
                }

                // Advance is recorded only at physical pickup.
                payment(c, bookingId, borrower, advance, "ADVANCE");

                c.commit();

            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;

            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    // RETURN ITEM
    public ReturnReceipt returnItem(int bookingId, int borrowerId)
            throws SQLException {

        try (Connection c = Database.getConnection()) {

            c.setAutoCommit(false);

            try {
                int item;
                BigDecimal base;
                BigDecimal advance;
                LocalDateTime due;

                String sql = """
                        SELECT item_id, due_at, base_amount, advance_amount
                        FROM borrowings
                        WHERE id=? AND borrower_id=? AND status='ACTIVE'
                        FOR UPDATE
                        """;

                try (PreparedStatement p = c.prepareStatement(sql)) {

                    p.setInt(1, bookingId);
                    p.setInt(2, borrowerId);

                    try (ResultSet r = p.executeQuery()) {

                        if (!r.next()) {
                            throw new IllegalArgumentException(
                                    "No active booking found with that ID."
                            );
                        }

                        item = r.getInt("item_id");
                        due = r.getTimestamp("due_at").toLocalDateTime();
                        base = r.getBigDecimal("base_amount");
                        advance = r.getBigDecimal("advance_amount");
                    }
                }

                LocalDateTime returned = LocalDateTime.now();

                long minutes = Math.max(
                        0,
                        Duration.between(due, returned).toMinutes()
                );

                long lateHours = minutes == 0
                        ? 0
                        : (minutes + 59) / 60;

                BigDecimal fee = lateHours == 0
                        ? BigDecimal.ZERO
                        : new BigDecimal("50").add(
                                new BigDecimal("50").multiply(
                                        BigDecimal.valueOf(lateHours)
                                )
                        );

                BigDecimal finalAmount = base
                        .subtract(advance)
                        .add(fee)
                        .setScale(2, RoundingMode.HALF_UP);

                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE borrowings SET returned_at=?, " +
                        "late_fee=?, final_amount=?, status='RETURNED' " +
                        "WHERE id=?")) {

                    p.setTimestamp(1, Timestamp.valueOf(returned));
                    p.setBigDecimal(2, fee);
                    p.setBigDecimal(3, finalAmount);
                    p.setInt(4, bookingId);
                    p.executeUpdate();
                }

                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE items SET is_available=TRUE WHERE id=?")) {

                    p.setInt(1, item);
                    p.executeUpdate();
                }

                payment(c, bookingId, borrowerId, finalAmount, "FINAL");

                c.commit();

                return new ReturnReceipt(
                        bookingId,
                        base,
                        advance,
                        fee,
                        finalAmount,
                        lateHours
                );

            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;

            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    private void payment(
            Connection c,
            int booking,
            int user,
            BigDecimal amount,
            String type
    ) throws SQLException {

        try (PreparedStatement p = c.prepareStatement(
                "INSERT INTO payments " +
                "(borrowing_id,user_id,amount,payment_type) " +
                "VALUES (?,?,?,?)")) {

            p.setInt(1, booking);
            p.setInt(2, user);
            p.setBigDecimal(3, amount);
            p.setString(4, type);
            p.executeUpdate();
        }
    }
}