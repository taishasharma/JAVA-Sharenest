# ShareNest — Manual Test Cases

| ID | Test | Expected result |
|---|---|---|
| TC-01 | Register valid details | Account is created |
| TC-02 | Register same email twice | Duplicate-email message |
| TC-03 | Enter invalid email | Validation message |
| TC-04 | Password shorter than 8 characters | Validation message |
| TC-05 | Login with correct credentials | Dashboard opens |
| TC-06 | Login with incorrect password | Login rejected |
| TC-07 | Add item with positive price | Item saved in MySQL |
| TC-08 | Add item with blank required field or non-positive price | Validation message |
| TC-09 | Browse available items | Available items displayed |
| TC-09A | Update your own available item | Listing details updated |
| TC-09B | Remove an unused item listing | Listing deleted; items with borrowing history are protected |
| TC-10 | Search item by name/category | Matching items displayed |
| TC-11 | Borrow another user's item | Booking and 50% advance record created |
| TC-12 | Borrow own item | Operation rejected |
| TC-13 | Borrow unavailable/non-existent item | Operation rejected |
| TC-14 | Return active booking | Booking closed and item available |
| TC-15 | Return same booking again | Second return rejected |
| TC-16 | View borrowing history | User's history displayed |
| TC-17 | Export history | CSV file created under exports/ |
| TC-18 | Login as admin | Admin dashboard available |
| TC-19 | Restart application | Database records remain |
| TC-20 | Start app while MySQL is stopped | Clear connection error |

## Demonstration sequence
1. Register Account A and list an item.
2. Log out; register Account B.
3. Log in as B, browse items and borrow A's item.
4. View history and note the booking ID.
5. Return the item and show the fee summary.
6. Export the history CSV.
7. Log in as A and confirm the item is available again.

## Late fee example
A return 1 hour 10 minutes late counts as 2 started hours:
₹50 fixed penalty + (2 × ₹50) = ₹150.
For a controlled test, temporarily set a test booking's `due_at` to a past time in MySQL, then return it through the CLI.
