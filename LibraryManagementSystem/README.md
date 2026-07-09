# Library Management System (Java)

A console-based Library Management System built with **Core Java (OOP)** —
no external frameworks required. It manages books, users, and issue/return
transactions, calculates late fines automatically, and persists data to disk
so nothing is lost between runs.

![Add a book](screenshots/01_menu_add_book.png)
![List & search books, register a user](screenshots/02_list_search_register.png)
![Issue, return, and fine calculation](screenshots/03_issue_return_fine.png)

> Screenshots above are real terminal output from this program, rendered
> into images for the README (see `render_screenshots note` at the bottom
> if you want to regenerate your own from a live run).

---

## Features

| Feature | Description |
|---|---|
| **Add / Remove / Update Books** | Full CRUD on the book catalogue. A book can't be removed while a copy is still on loan. |
| **User Registration** | Register members with name, email, and phone. |
| **Issue Books** | Issues a copy to a user with a 14-day due date, decrements available copies. |
| **Return Books** | Marks a transaction returned, restores the copy, auto-calculates any late fine. |
| **Fine Calculation** | ₹5 per day late (constants are easy to change in `LibraryService`). |
| **Search** | Search the catalogue by title or author (case-insensitive, partial match). |
| **Overdue Tracking** | List every book currently overdue, across all users. |
| **Per-user loan view** | See everything a specific user currently has checked out. |
| **Persistence** | All data is saved to plain text files in `data/` after every action — the app "remembers" state across restarts without needing a database. |

---

## Tech Stack / Tools Used

- **Java 17+ (Core Java only, no external libraries)**
- **OOP concepts applied:**
  - **Encapsulation** — all model fields (`Book`, `User`, `Transaction`) are private with controlled getters/setters; internal state like `availableCopies` can only change through methods (`decrementAvailable()`, `incrementAvailable()`) that keep it consistent with `totalCopies`.
  - **Single Responsibility Principle** — `Main` only handles console I/O, `LibraryService` only handles business rules, `FileStorage` only handles reading/writing files, model classes only hold data + tiny state transitions.
  - **Composition over inheritance** — `LibraryService` is composed of `List<Book>`, `List<User>`, `List<Transaction>` rather than extending any of them.
  - **Java Streams / Lambdas** — used throughout `LibraryService` for search, filtering overdue transactions, and finding max IDs (`java.util.stream`).
  - **Exception handling** — invalid operations (issuing an unavailable book, returning an already-closed transaction, bad input) throw `IllegalStateException` / `NumberFormatException`, which `Main` catches and reports without crashing.
  - **Generics** — `FileStorage.load()` / `save()` are generic (`<T>`) so the same two methods persist `Book`, `User`, and `Transaction` without duplicated code.
- **Persistence layer:** plain pipe-delimited (`|`) text files (`data/books.txt`, `data/users.txt`, `data/transactions.txt`) via `java.nio.file`. This keeps the project runnable with zero setup.

### Optional: extending with JDBC + MySQL

The project deliberately isolates persistence behind `FileStorage`/`LibraryService`
so it's a small step to swap in a real database:

1. Create MySQL tables mirroring `Book`, `User`, `Transaction` (see suggested schema below).
2. Add the MySQL Connector/J JAR to your classpath.
3. Write a `BookDAO`, `UserDAO`, `TransactionDAO` using `java.sql.Connection` / `PreparedStatement`, mirroring the method signatures already in `LibraryService` (`addBook`, `issueBook`, `returnBook`, etc.).
4. Replace the `FileStorage` calls in `LibraryService` with DAO calls.

```sql
CREATE TABLE books (
  id INT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(255), author VARCHAR(255), isbn VARCHAR(50),
  total_copies INT, available_copies INT
);
CREATE TABLE users (
  id INT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(255), email VARCHAR(255), phone VARCHAR(20)
);
CREATE TABLE transactions (
  id INT PRIMARY KEY AUTO_INCREMENT,
  book_id INT, user_id INT,
  issue_date DATE, due_date DATE, return_date DATE,
  fine DECIMAL(10,2), status VARCHAR(20),
  FOREIGN KEY (book_id) REFERENCES books(id),
  FOREIGN KEY (user_id) REFERENCES users(id)
);
```

A useful interview talking point: an overdue report is essentially
`SELECT * FROM transactions WHERE status = 'ISSUED' AND due_date < CURDATE()`,
and "books currently on loan per user" is a **JOIN** across `transactions`,
`books`, and `users` on their id foreign keys — the same logic the Streams
version in `LibraryService.getOverdueTransactions()` performs in memory.

---

## Project Structure

```
LibraryManagementSystem/
├── src/
│   └── com/library/
│       ├── Main.java                  # Console UI / entry point
│       ├── model/
│       │   ├── Book.java
│       │   ├── User.java
│       │   └── Transaction.java
│       ├── service/
│       │   └── LibraryService.java    # All business logic (issue, return, fines, search)
│       └── util/
│           └── FileStorage.java       # Generic file-based persistence
├── data/                              # Auto-created; stores books.txt/users.txt/transactions.txt
├── screenshots/                       # README screenshots
└── README.md
```

---

## How to Run

Requires JDK 17 or newer.

```bash
# From the project root
mkdir -p bin
javac -d bin $(find src -name "*.java")
java -cp bin com.library.Main
```

On first run, `data/` is created automatically and starts empty — add a few
books and users from the menu to get going. Data is saved to disk after
every action, so you can close and reopen the app without losing anything.

---

## Sample Interview Talking Points

- **Why files instead of a database by default?** Keeps the project runnable
  by anyone with just a JDK — no MySQL server to install/configure. The
  persistence layer (`FileStorage`) is generic and isolated behind
  `LibraryService`, so swapping in JDBC later doesn't touch the model or UI
  layers — this is the **Dependency Inversion**-flavored reason the code is
  structured the way it is.
- **How is a late fine calculated?** `LibraryService.calculateFine()` takes
  the due date and the actual return date, computes the difference in days
  with `ChronoUnit.DAYS.between(...)`, and multiplies any late days by a
  fixed rate. If returned on or before the due date, the fine is 0.
- **How do you stop a book with 0 copies available from being issued?**
  `Book.isAvailable()` checks `availableCopies > 0`; `issueBook()` in
  `LibraryService` throws before creating any transaction if that check fails,
  so no inconsistent state is ever persisted.
- **How would you prevent removing a book that's currently on loan?**
  `removeBook()` scans transactions for any with `status == ISSUED` on that
  book id before allowing the delete — this is analogous to a `FOREIGN KEY`
  constraint you'd get for free in a real relational database.

---

## Possible Extensions

- Swing/JavaFX GUI on top of the same `LibraryService` (no business logic changes needed)
- JDBC + MySQL persistence (see above)
- Multiple librarians/roles with login (admin vs member)
- Reservation queue for books that are fully checked out
- Email/SMS reminders before due date
