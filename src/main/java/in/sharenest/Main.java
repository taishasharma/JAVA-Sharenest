
package in.sharenest;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;

import in.sharenest.db.Database;
import in.sharenest.model.Item;
import in.sharenest.model.User;
import in.sharenest.service.AuthService;
import in.sharenest.service.BorrowingService;
import in.sharenest.service.HistoryService;
import in.sharenest.service.ItemService;
import in.sharenest.util.CsvExporter;

public class Main {

    private static final Scanner IN = new Scanner(System.in);

    private static final AuthService AUTH = new AuthService();
    private static final ItemService ITEMS = new ItemService();
    private static final BorrowingService BORROW = new BorrowingService();
    private static final HistoryService HISTORY = new HistoryService();
    private static final CsvExporter CSV = new CsvExporter();

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private static User user;

    public static void main(String[] args) {

        System.setOut(new PrintStream(
                new FileOutputStream(FileDescriptor.out),
                true,
                StandardCharsets.UTF_8
        ));

        System.out.println(
                C.YELLOW + "\n============================================"
        );
        System.out.println("                 SHARENEST");
        System.out.println("        COMMUNITY SHARING PLATFORM");
        System.out.println("============================================" + C.RESET);

        try (Connection ignored = Database.getConnection()) {

            ok("Connected to the ShareNest database.");

            while (true) {
                if (user == null) {
                    guestMenu();
                } else {
                    userMenu();
                }
            }

        } catch (SQLException e) {

            bad("Database connection failed: " + e.getMessage());

            System.out.println(
                    "Check MySQL, database/schema.sql and src/main/resources/db.properties."
            );

        } finally {
            IN.close();
        }
    }

    // MAIN MENU
    private static void guestMenu() {

        System.out.println("\n" + C.BOLD + "  MAIN MENU" + C.RESET);

        System.out.println(
                "  [1] Create account\n" +
                "  [2] Login\n" +
                "  [0] Exit"
        );

        switch (number("  Select an option: ")) {
            case 1 -> register();
            case 2 -> login();
            case 0 -> exit();
            default -> warn("Invalid option.");
        }
    }

    // USER DASHBOARD
    private static void userMenu() {

        System.out.println(
                "\n" + C.BOLD + "  DASHBOARD  " +
                C.CYAN + user.fullName() + C.RESET
        );

        System.out.println(
                "  [1] List an item for rent\n" +
                "  [2] Browse available items\n" +
                "  [3] Search items\n" +
                "  [4] Request to rent an item\n" +
                "  [5] Return an item\n" +
                "  [6] My requests and borrowing history\n" +
                "  [7] My listed items\n" +
                "  [8] Update my item listing\n" +
                "  [9] Remove my item listing\n" +
                "  [10] Export history to CSV\n" +
                "  [11] Incoming rental requests\n" +
                "  [12] Update my phone number"
        );

        if (user.isAdmin()) {
            System.out.println("  [13] Admin dashboard");
        }

        System.out.println("  [0] Logout");

        int choice = number("  Select an option: ");

        try {

            switch (choice) {

                case 1 -> addItem();
                case 2 -> showItems(ITEMS.getAvailableItems(""));
                case 3 -> searchItems();
                case 4 -> requestItem();
                case 5 -> returnItem();
                case 6 -> showHistory();
                case 7 -> showItems(ITEMS.getMyItems(user.id()));
                case 8 -> updateItem();
                case 9 -> deleteItem();
                case 10 -> exportHistory();
                case 11 -> incomingRequests();
                case 12 -> updatePhoneNumber();

                case 13 -> {
                    if (user.isAdmin()) {
                        adminDashboard();
                    } else {
                        warn("Invalid option.");
                    }
                }

                case 0 -> {
                    user = null;
                    ok("Logged out successfully.");
                }

                default -> warn("Invalid option.");
            }

        } catch (SQLException e) {
            bad("Database operation failed: " + e.getMessage());

        } catch (IllegalArgumentException e) {
            warn(e.getMessage());

        } catch (Exception e) {
            bad("Operation failed: " + e.getMessage());
        }
    }

    // REGISTER
    private static void register() {

        System.out.println("\n" + C.BOLD + "  CREATE ACCOUNT" + C.RESET);

        String name = line("  Full name: ");
        String email = line("  Email: ");
        String phone = line("  Phone number: ");
        String password = line("  Password (8+ characters): ");

        if (name.isBlank() ||
                !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            warn("Enter a name and valid email.");
            return;
        }

        if (!phone.matches("^[0-9]{10,15}$")) {
            warn("Enter a valid phone number (10 to 15 digits).");
            return;
        }

        if (password.length() < 8) {
            warn("Password must have at least 8 characters.");
            return;
        }

        try {

            AUTH.register(name, email, phone, password);

            ok("Account created successfully. You can now log in.");

        } catch (SQLIntegrityConstraintViolationException e) {
            warn("This email is already registered.");

        } catch (SQLException e) {
            bad("Registration failed: " + e.getMessage());
        }
    }

    // LOGIN
    private static void login() {

        String email = line("  Email: ");
        String password = line("  Password: ");

        try {

            user = AUTH.login(email, password);

            if (user == null) {
                warn("Incorrect email or password.");
            } else {
                ok("Welcome back, " + user.fullName() + "!");

                if (user.phoneNumber() == null ||
                        user.phoneNumber().isBlank()) {
                    warn("Your account has no phone number saved. Please update it before using rental contact features.");
                }
            }

        } catch (SQLException e) {
            bad("Login failed: " + e.getMessage());
        }
    }

    // UPDATE PHONE NUMBER
    private static void updatePhoneNumber() throws SQLException {

        System.out.println("\n" + C.BOLD + "  UPDATE PHONE NUMBER" + C.RESET);

        System.out.println(
                "  Current phone: " +
                (user.phoneNumber() == null ||
                        user.phoneNumber().isBlank()
                        ? "Not added"
                        : user.phoneNumber())
        );

        String phone = line("  Enter new phone number: ");

        if (!phone.matches("^[0-9]{10,15}$")) {
            warn("Enter a valid phone number (10 to 15 digits).");
            return;
        }

        if (AUTH.updatePhoneNumber(user.id(), phone)) {

            user = new User(
                    user.id(),
                    user.fullName(),
                    user.email(),
                    phone,
                    user.role()
            );

            ok("Phone number updated successfully!");

        } else {
            warn("Unable to update phone number.");
        }
    }

    // ADD ITEM
    private static void addItem() throws SQLException {

        System.out.println("\n" + C.BOLD + "  LIST AN ITEM" + C.RESET);

        String name = line("  Item name: ");
        String category = line("  Category: ");
        String description = line("  Description: ");

        BigDecimal price = money(
                "  Rental price for first hour (INR): "
        );

        if (name.isBlank() || category.isBlank()
                || price.compareTo(BigDecimal.ZERO) <= 0) {
            warn("Name, category and positive price are required.");
            return;
        }

        ITEMS.addItem(
                user.id(),
                name,
                category,
                description,
                price
        );

        ok("Your item is now listed on ShareNest.");
    }

    // SEARCH ITEMS
    private static void searchItems() throws SQLException {

        showItems(ITEMS.getAvailableItems(
                line("  Search by item name/category: ")
        ));
    }

    // DISPLAY ITEMS
    private static void showItems(List<Item> items) {

        if (items.isEmpty()) {
            warn("No items found.");
            return;
        }

        List<Item> sorted = items.stream()
                .sorted(Comparator.comparing(Item::rentalPrice)
                        .thenComparing(Item::name))
                .toList();

        System.out.println("\n  " + C.BOLD
                + "ITEMS | SORTED BY RENTAL PRICE" + C.RESET);

        System.out.println(
                "  -----------------------------------------------------------------------------"
        );

        System.out.printf(
                "  %-5s %-20s %-14s %-12s %-18s%n",
                "ID", "ITEM", "CATEGORY", "PRICE (INR)", "OWNER"
        );

        System.out.println(
                "  -----------------------------------------------------------------------------"
        );

        for (Item i : sorted) {

            System.out.printf(
                    "  %-5d %-20s %-14s %-12s %-18s%n",
                    i.id(),
                    clip(i.name(), 19),
                    clip(i.category(), 13),
                    "INR " + i.rentalPrice(),
                    clip(i.ownerName(), 17)
            );
        }

        System.out.println(
                "  -----------------------------------------------------------------------------"
        );
    }

    // UPDATE ITEM
    private static void updateItem() throws SQLException {

        showItems(ITEMS.getMyItems(user.id()));

        int id = number(
                "  Your available item ID to update (0 to cancel): "
        );

        if (id == 0) return;

        String name = line("  New item name: ");
        String category = line("  New category: ");
        String description = line("  New description: ");

        BigDecimal price = money(
                "  New rental price for first hour (INR): "
        );

        if (name.isBlank() || category.isBlank()
                || price.compareTo(BigDecimal.ZERO) <= 0) {
            warn("Name, category and positive price are required.");
            return;
        }

        if (ITEMS.updateItem(
                user.id(), id, name, category, description, price
        )) {
            ok("Listing updated.");
        } else {
            warn("Item not found, not yours, or currently borrowed.");
        }
    }

    // DELETE ITEM
    private static void deleteItem() throws SQLException {

        showItems(ITEMS.getMyItems(user.id()));

        int id = number(
                "  Your item ID to remove (0 to cancel): "
        );

        if (id == 0) return;

        if (ITEMS.deleteItem(user.id(), id)) {
            ok("Listing removed.");
        } else {
            warn("Item cannot be removed. It may be borrowed or have borrowing history.");
        }
    }

    // REQUEST TO RENT AN ITEM
    private static void requestItem() throws SQLException {

        System.out.println("\n" + C.BOLD + "  RENTAL REQUEST" + C.RESET);

        System.out.println("\n  IMPORTANT NOTICE");
        System.out.println("  -----------------------------------------------");
        System.out.println("  1. Original government-issued ID proof is mandatory.");
        System.out.println("  2. Carry your original ID at physical pickup.");
        System.out.println("  3. 50% advance is collected at physical pickup.");
        System.out.println("  4. First hour uses the listed rental price.");
        System.out.println("  5. Every additional hour costs INR 50.");
        System.out.println("  6. Rental time starts only after physical pickup.");
        System.out.println("  7. The owner must accept your request first.");
        System.out.println("  -----------------------------------------------");

        showItems(ITEMS.getAvailableItems(""));

        int id = number("\n  Item ID to request (0 to cancel): ");

        if (id == 0) return;

        int hours = number(
                "  How many hours do you want to rent it? "
        );

        if (hours < 1 || hours > 720) {
            warn("Enter a duration between 1 and 720 hours.");
            return;
        }

        int bookingId = BORROW.requestBorrow(
                id,
                user.id(),
                hours
        );

        ok("Rental request sent successfully!");

        System.out.println("\n  REQUEST DETAILS");
        System.out.println("  -----------------------------------------------");
        System.out.println("  Request ID: #" + bookingId);
        System.out.println("  Requested duration: " + hours + " hour(s)");
        System.out.println("  Status: REQUEST SENT");
        System.out.println("  Waiting for owner's approval.");
        System.out.println("  Rental timer has NOT started.");
        System.out.println("  No payment has been processed.");
        System.out.println("  -----------------------------------------------");

        warn("Check My Requests and Borrowing History for updates.");
    }

    // OWNER: INCOMING REQUESTS
    private static void incomingRequests() throws SQLException {

        System.out.println("\n" + C.BOLD
                + "  INCOMING RENTAL REQUESTS" + C.RESET);

        List<BorrowingService.RequestRow> requests =
                BORROW.getOwnerRequests(user.id());

        if (requests.isEmpty()) {
            warn("You have no pending or accepted rental requests.");
            return;
        }

        for (var r : requests) {

            System.out.println("\n  Request ID: #" + r.bookingId());
            System.out.println("  Item: " + r.itemName());
            System.out.println("  Customer: " + r.borrowerName());
            System.out.println("  Customer phone: " + r.borrowerPhone());
            System.out.println("  Requested duration: "
                    + r.requestedHours() + " hour(s)");
            System.out.println("  Total rental amount: INR "
                    + r.baseAmount());
            System.out.println("  50% advance: INR "
                    + r.advanceAmount());
            System.out.println("  Status: " + displayStatus(r.status()));
            System.out.println("  Requested at: "
                    + formatDate(r.requestedAt()));

            System.out.println(
                    "  -----------------------------------------------"
            );
        }

        System.out.println("\n  REQUEST ACTIONS");
        System.out.println("  [1] Accept a pending request");
        System.out.println("  [2] Reject a pending request");
        System.out.println("  [3] Confirm physical pickup");
        System.out.println("  [0] Back");

        int choice = number("  Select an option: ");

        if (choice == 0) return;

        int bookingId = number("  Enter request ID: ");

        if (bookingId <= 0) {
            warn("Invalid request ID.");
            return;
        }

        switch (choice) {

            case 1 -> {

                BORROW.acceptRequest(bookingId, user.id());

                ok("Request accepted successfully.");

                System.out.println(
                        "  The item is now reserved for this customer."
                );

                System.out.println(
                        "  The customer's phone number is available in the request details."
                );

                System.out.println(
                        "  Confirm pickup only when the customer physically collects the item."
                );
            }

            case 2 -> {

                BORROW.rejectRequest(bookingId, user.id());

                ok("Rental request rejected.");

                System.out.println(
                        "  The item remains available for other customers."
                );
            }

            case 3 -> {

                System.out.println("\n  PHYSICAL PICKUP CONFIRMATION");
                System.out.println("  -----------------------------------------------");
                System.out.println("  Verify the customer's original government-issued ID.");
                System.out.println("  Collect the 50% advance payment physically.");
                System.out.println("  Confirm only after the item has been handed over.");
                System.out.println("  -----------------------------------------------");

                String confirm = line(
                        "  Has the item been handed over and advance collected? (YES/NO): "
                );

                if (!confirm.equalsIgnoreCase("YES")) {
                    warn("Pickup confirmation cancelled.");
                    return;
                }

                BORROW.confirmPickup(bookingId, user.id());

                ok("Physical pickup confirmed.");

                System.out.println(
                        "  Rental timer has started from this moment."
                );
            }

            default -> warn("Invalid action.");
        }
    }

    // RETURN ITEM
    private static void returnItem() throws SQLException {

        int id = number("  Your active booking ID: ");

        BorrowingService.ReturnReceipt r =
                BORROW.returnItem(id, user.id());

        ok("Item returned successfully.");

        System.out.println("\n  RETURN PAYMENT SUMMARY");
        System.out.println(
                "  -----------------------------------------------"
        );

        System.out.printf(
                "  Total rental amount       : INR %s%n",
                r.baseAmount()
        );

        System.out.printf(
                "  Advance amount (pickup)   : INR %s%n",
                r.advancePaid()
        );

        System.out.printf(
                "  Late fee                  : INR %s%n",
                r.lateFee()
        );

        System.out.printf(
                "  Remaining amount due      : INR %s%n",
                r.finalAmount()
        );

        System.out.printf(
                "  Late hours counted        : %d%n",
                r.lateHours()
        );

        System.out.println(
                "  -----------------------------------------------"
        );

        System.out.println(
                "  Final payment is simulated and recorded."
        );
    }

    // HISTORY
    private static List<HistoryService.HistoryRow> history()
            throws SQLException {

        return HISTORY.getBorrowingHistory(user.id());
    }

    // DISPLAY HISTORY
    private static void showHistory() throws SQLException {

        List<HistoryService.HistoryRow> rows = history();

        if (rows.isEmpty()) {
            warn("No rental requests or borrowing history yet.");
            return;
        }

        System.out.println("\n" + C.BOLD
                + "  MY REQUESTS AND BORROWING HISTORY" + C.RESET);

        for (var r : rows) {

            System.out.printf(
                    "\n  Request ID: #%d%n",
                    r.bookingId()
            );

            System.out.println("  Item: " + r.itemName());

            System.out.println(
                    "  Requested at: " + formatDate(r.requestedAt())
            );

            System.out.println(
                    "  Requested duration: "
                            + r.requestedHours() + " hour(s)"
            );

            System.out.println(
                    "  Status: " + displayStatus(r.status())
            );

            if (r.ownerPhone() != null
                    && !r.ownerPhone().isBlank()) {

                System.out.println(
                        "  Owner phone: " + r.ownerPhone()
                );
            }

            if (r.borrowedAt() != null) {

                System.out.println(
                        "  Rental started: "
                                + formatDate(r.borrowedAt())
                );
            }

            if (r.dueAt() != null) {

                System.out.println(
                        "  Due: " + formatDate(r.dueAt())
                );
            }

            if (r.returnedAt() != null) {

                System.out.println(
                        "  Returned: " + formatDate(r.returnedAt())
                );
            }

            System.out.println(
                    "  Total rental amount: INR " + r.baseAmount()
            );

            System.out.println(
                    "  Late fee: INR " + r.lateFee()
            );

            System.out.println(
                    "  -----------------------------------------------"
            );
        }
    }

    // DISPLAY FRIENDLY STATUS
    private static String displayStatus(String status) {

        return switch (status.toUpperCase()) {

            case "PENDING" -> "REQUEST SENT - Waiting for owner";

            case "ACCEPTED" -> "OWNER ACCEPTED - Awaiting physical pickup";

            case "REJECTED" -> "OWNER REJECTED";

            case "ACTIVE" -> "RENTAL ACTIVE";

            case "RETURNED" -> "RETURNED";

            default -> status;
        };
    }

    // FORMAT DATE SAFELY
    private static String formatDate(Timestamp timestamp) {

        if (timestamp == null) {
            return "Not started yet";
        }

        return timestamp.toLocalDateTime().format(DATE);
    }

    // CSV EXPORT
    private static void exportHistory() throws Exception {

        Path file = CSV.exportHistory(history(), user.id());

        ok("CSV exported: " + file.toAbsolutePath());
    }

    // ADMIN DASHBOARD
    private static void adminDashboard() throws SQLException {

        System.out.println("\n" + C.BOLD
                + "  ADMIN DASHBOARD" + C.RESET);

        try (Connection c = Database.getConnection();
             Statement s = c.createStatement()) {

            count(s,
                    "SELECT COUNT(*) FROM users",
                    "Registered users");

            count(s,
                    "SELECT COUNT(*) FROM items",
                    "Total listed items");

            count(s,
                    "SELECT COUNT(*) FROM borrowings WHERE status='PENDING'",
                    "Pending rental requests");

            count(s,
                    "SELECT COUNT(*) FROM borrowings WHERE status='ACTIVE'",
                    "Active borrowings");

            System.out.println("\n  " + C.BOLD
                    + "OVERDUE BORROWINGS" + C.RESET);

            try (ResultSet r = s.executeQuery(
                    "SELECT u.full_name,i.item_name,b.due_at " +
                    "FROM borrowings b " +
                    "JOIN users u ON b.borrower_id=u.id " +
                    "JOIN items i ON b.item_id=i.id " +
                    "WHERE b.status='ACTIVE' AND b.due_at<NOW() " +
                    "ORDER BY b.due_at")) {

                boolean found = false;

                while (r.next()) {

                    found = true;

                    System.out.printf(
                            "  %-18s | %-20s | Due: %s%n",
                            clip(r.getString(1), 18),
                            clip(r.getString(2), 20),
                            formatDate(r.getTimestamp(3))
                    );
                }

                if (!found) {
                    System.out.println("  No overdue items.");
                }
            }
        }
    }

    // DATABASE COUNTS
    private static void count(
            Statement s,
            String sql,
            String label
    ) throws SQLException {

        try (ResultSet r = s.executeQuery(sql)) {

            r.next();

            System.out.println(
                    "  " + label + ": " + r.getInt(1)
            );
        }
    }

    // NUMBER INPUT
    private static int number(String prompt) {

        while (true) {

            System.out.print(prompt);

            try {
                return Integer.parseInt(IN.nextLine().trim());

            } catch (NumberFormatException e) {
                warn("Enter a whole number.");
            }
        }
    }

    // MONEY INPUT
    private static BigDecimal money(String prompt) {

        while (true) {

            System.out.print(prompt);

            try {
                return new BigDecimal(IN.nextLine().trim());

            } catch (NumberFormatException e) {
                warn("Enter a valid amount, e.g. 250.00.");
            }
        }
    }

    // TEXT INPUT
    private static String line(String prompt) {

        System.out.print(prompt);

        return IN.nextLine().trim();
    }

    // LIMIT TEXT LENGTH
    private static String clip(String s, int n) {

        if (s == null) return "";

        return s.length() <= n
                ? s
                : s.substring(0, n - 3) + "...";
    }

    // SUCCESS MESSAGE
    private static void ok(String s) {

        System.out.println(
                C.GREEN + "  [SUCCESS] " + s + C.RESET
        );
    }

    // WARNING MESSAGE
    private static void warn(String s) {

        System.out.println(
                C.YELLOW + "  [WARNING] " + s + C.RESET
        );
    }

    // ERROR MESSAGE
    private static void bad(String s) {

        System.out.println(
                C.RED + "  [ERROR] " + s + C.RESET
        );
    }

    // EXIT
    private static void exit() {

        System.out.println(
                "\n  Thanks for sharing with ShareNest. See you soon!"
        );

        System.exit(0);
    }

    // TERMINAL COLORS
    private static final class C {

        static final String RESET = "\u001B[0m";
        static final String RED = "\u001B[31m";
        static final String GREEN = "\u001B[32m";
        static final String YELLOW = "\u001B[33m";
        static final String CYAN = "\u001B[36m";
        static final String BOLD = "\u001B[1m";
    }
}
