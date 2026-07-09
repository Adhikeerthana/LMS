package com.library.model;

import java.time.LocalDate;

/**
 * Represents a single issue/return event linking a Book to a User.
 * status: ISSUED or RETURNED
 */
public class Transaction {
    private int id;
    private int bookId;
    private int userId;
    private LocalDate issueDate;
    private LocalDate dueDate;
    private LocalDate returnDate; // null while book is still out
    private double fine;
    private String status; // ISSUED / RETURNED

    public Transaction(int id, int bookId, int userId, LocalDate issueDate, LocalDate dueDate) {
        this.id = id;
        this.bookId = bookId;
        this.userId = userId;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
        this.returnDate = null;
        this.fine = 0.0;
        this.status = "ISSUED";
    }

    public Transaction(int id, int bookId, int userId, LocalDate issueDate, LocalDate dueDate,
                        LocalDate returnDate, double fine, String status) {
        this.id = id;
        this.bookId = bookId;
        this.userId = userId;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.fine = fine;
        this.status = status;
    }

    public int getId() { return id; }
    public int getBookId() { return bookId; }
    public int getUserId() { return userId; }
    public LocalDate getIssueDate() { return issueDate; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public double getFine() { return fine; }
    public String getStatus() { return status; }

    public void markReturned(LocalDate returnDate, double fine) {
        this.returnDate = returnDate;
        this.fine = fine;
        this.status = "RETURNED";
    }

    public String toFileLine() {
        return id + "|" + bookId + "|" + userId + "|" + issueDate + "|" + dueDate + "|"
                + (returnDate == null ? "" : returnDate) + "|" + fine + "|" + status;
    }

    public static Transaction fromFileLine(String line) {
        String[] p = line.split("\\|", -1);
        LocalDate ret = p[5].isEmpty() ? null : LocalDate.parse(p[5]);
        return new Transaction(
                Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                LocalDate.parse(p[3]), LocalDate.parse(p[4]), ret,
                Double.parseDouble(p[6]), p[7]
        );
    }

    @Override
    public String toString() {
        String base = String.format("Txn[%d] Book#%d -> User#%d | Issued: %s | Due: %s | Status: %s",
                id, bookId, userId, issueDate, dueDate, status);
        if ("RETURNED".equals(status)) {
            base += String.format(" | Returned: %s | Fine: Rs.%.2f", returnDate, fine);
        }
        return base;
    }
}
