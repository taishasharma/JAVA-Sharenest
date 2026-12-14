# ShareNest — CLI-Based Peer-to-Peer Borrowing & Lending System

**ShareNest** is a Java 17 terminal application that connects people who want to lend useful items with people who need to borrow them. MySQL stores the data permanently and JDBC connects the Java application to the database.

> Borrow • Lend • Share • Reuse

## Features
- User registration and login with salted PBKDF2 password hashing.
- List, update and remove your own eligible item listings; browse and search available items.
- Sort item results by rental price.
- Borrow an item for a selected duration.
- Record a 50% advance payment (simulated).
- Return an item and calculate remaining amount and late fee.
- Late fee: ₹50 fixed + ₹50 for every started hour late.
- View borrowing history and export it to CSV.
- Admin dashboard with counts and overdue borrowing records.
- MySQL persistence across application restarts.

## Technology
Java 17, MySQL 8+, JDBC, Maven, Collections (`ArrayList`), Lambda/Streams, `Comparator`, exception handling and CSV file handling.

## Structure
```text
Java Project - ShareNest/
├── database/schema.sql
├── docs/ARCHITECTURE.md
├── docs/TEST-CASES.md
├── exports/.gitkeep
├── src/main/java/in/sharenest/
│   ├── Main.java
│   ├── db/Database.java
│   ├── model/User.java
│   ├── model/Item.java
│   ├── service/AuthService.java
│   ├── service/ItemService.java
│   ├── service/BorrowingService.java
│   ├── service/HistoryService.java
│   └── util/PasswordUtil.java
│   └── util/CsvExporter.java
├── src/main/resources/db.properties.example
├── .gitignore
└── pom.xml
```

## Requirements
Install JDK 17, MySQL Server 8+ and Maven. Check:
```bash
java -version
mvn -version
```

## Setup
1. Open this folder in VS Code.
2. Execute `database/schema.sql` in MySQL Workbench, or run:
```bash
mysql -u root -p < database/schema.sql
```
3. Copy `src/main/resources/db.properties.example` to `src/main/resources/db.properties`.
4. Edit `db.properties` with your local MySQL username and password.
5. In the VS Code terminal, run:
```bash
mvn clean compile
mvn exec:java
```
Maven downloads the JDBC driver automatically on the first build.

## First admin account
Register your account in the CLI. Then run this query in MySQL, replacing the email:
```sql
USE sharenest;
UPDATE users SET role='ADMIN' WHERE email='your-email@example.com';
```
Log out and log in again to see the Admin Dashboard.

## Business rules
- Rental price is the base amount for one booking; duration determines the due time.
- Borrower pays 50% advance at booking and remaining 50% at return.
- Late fee is ₹50 fixed plus ₹50 per started hour after the due time.
- An item is unavailable during an active borrowing and available again after return.
- Users cannot borrow their own items.
- Payment records are simulated; no real payment gateway or money transfer is connected.

## Syllabus concepts used
| Java concept | Where it appears |
|---|---|
| Classes, objects, records | User, Item and service classes |
| Encapsulation / abstraction | Separate model, service and database layers |
| Collections | ArrayList stores query results |
| Lambda / Streams | Stream pipeline sorts items |
| Comparator | Sort by rental price, then item name |
| Exception handling | SQL errors, invalid inputs and business-rule exceptions |
| JDBC | Connection, PreparedStatement, Statement and ResultSet |
| CRUD / SQL | Create/read/update/delete item operations and borrowing persistence |
| File handling | CSV borrowing-history export |
| Transactions | Commit/rollback for borrow and return operations |

Multithreading and unrelated collections are intentionally not forced into this version because the current use cases do not require background concurrency or queue-based processing.

## Documentation
- `docs/ARCHITECTURE.md` explains layers, data flow and database design.
- `docs/TEST-CASES.md` contains manual test cases and a demonstration sequence.

**Academic reminder:** Understand, test and meaningfully customise the project yourself. Be ready to explain each class and design decision during your evaluation.
