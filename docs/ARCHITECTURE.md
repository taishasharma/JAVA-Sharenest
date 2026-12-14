# ShareNest — Architecture and Data Flow

## Application layers
- **CLI layer (Main):** banner, menus, input validation, formatted output and user-facing errors.
- **Service layer:** authentication, item listing/search, borrowing/return and history operations.
- **Model layer:** User and Item Java records.
- **Database layer:** JDBC connection configuration.
- **Utility layer:** PBKDF2 password hashing and CSV export.
- **MySQL:** users, items, borrowings and payment records.

## Borrowing flow
1. User selects an available item and borrowing duration.
2. BorrowingService opens a JDBC transaction and locks the selected item row using `FOR UPDATE`.
3. The service verifies availability and prevents self-borrowing.
4. It calculates the 50% advance and inserts the borrowing.
5. It marks the item unavailable and records the simulated advance payment.
6. It commits all changes together; errors trigger rollback.

## Return flow
1. The borrower enters an active booking ID.
2. The service verifies booking ownership.
3. It calculates remaining base amount and late fee.
4. It marks the booking returned, reopens the item and records final simulated payment.
5. It commits all changes together.

## Database relationships
- One user can list multiple items.
- One user can create multiple borrowing records.
- Each borrowing refers to one item and one borrower.
- Each payment belongs to a borrowing and a user.

## Design decisions
- PreparedStatement protects user-supplied SQL values.
- Try-with-resources closes JDBC resources.
- PBKDF2 with a random salt is used for password storage.
- BigDecimal is used for money.
- Transactions protect multi-step borrow/return operations.
- ArrayList stores query results; Stream API and Comparator sort item results.
- Character-based file writing exports history to CSV.

## Business rules
- Rental price is the base price per booking; duration determines the due time.
- 50% advance is recorded at borrowing.
- Remaining 50% is collected at return.
- Late fee = ₹50 fixed + ₹50 for every started hour late.
- Item is unavailable during an active borrowing.
- Users cannot borrow their own items.
- Payments are simulated records, not real transactions.

## Scope
Multithreading and unrelated collection types are not artificially added: the current CLI workflows do not require concurrent background processing or queue-based scheduling.
