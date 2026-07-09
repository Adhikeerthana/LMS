package com.library.service;

import com.library.model.Book;
import com.library.model.Transaction;
import com.library.model.User;
import com.library.util.FileStorage;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Central service class that owns the in-memory catalogue of books,
 * users and transactions, and implements every library operation.
 *
 * Design notes (OOP concepts used):
 *  - Encapsulation: fields are private; callers only interact through methods.
 *  - Single Responsibility: this class handles library "business logic" only;
 *    persistence is delegated to FileStorage, and the model classes only
 *    hold data + simple state transitions.
 *  - Composition: LibraryService is composed of Lists of Book/User/Transaction
 *    rather than inheriting from them.
 */
public class LibraryService {

    private static final int LOAN_PERIOD_DAYS = 14;
    private static final double FINE_PER_DAY = 5.0; // currency units per day late

    private static final String BOOKS_FILE = "data/books.txt";
    private static final String USERS_FILE = "data/users.txt";
    private static final String TXNS_FILE = "data/transactions.txt";

    private final List<Book> books = new ArrayList<>();
    private final List<User> users = new ArrayList<>();
    private final List<Transaction> transactions = new ArrayList<>();

    private int nextBookId;
    private int nextUserId;
    private int nextTxnId;

    public LibraryService() {
        loadAll();
        nextBookId = books.stream().mapToInt(Book::getId).max().orElse(0) + 1;
        nextUserId = users.stream().mapToInt(User::getId).max().orElse(0) + 1;
        nextTxnId = transactions.stream().mapToInt(Transaction::getId).max().orElse(0) + 1;
    }

    // ---------------------------------------------------------- persistence

    private void loadAll() {
        books.addAll(FileStorage.load(BOOKS_FILE, Book::fromFileLine));
        users.addAll(FileStorage.load(USERS_FILE, User::fromFileLine));
        transactions.addAll(FileStorage.load(TXNS_FILE, Transaction::fromFileLine));
    }

    public void saveAll() {
        FileStorage.save(BOOKS_FILE, books, Book::toFileLine);
        FileStorage.save(USERS_FILE, users, User::toFileLine);
        FileStorage.save(TXNS_FILE, transactions, Transaction::toFileLine);
    }

    // ---------------------------------------------------------------- books

    public Book addBook(String title, String author, String isbn, int copies) {
        Book book = new Book(nextBookId++, title, author, isbn, copies);
        books.add(book);
        return book;
    }

    public boolean removeBook(int bookId) {
        boolean hasActiveLoan = transactions.stream()
                .anyMatch(t -> t.getBookId() == bookId && "ISSUED".equals(t.getStatus()));
        if (hasActiveLoan) return false; // can't remove a book that's currently out
        return books.removeIf(b -> b.getId() == bookId);
    }

    public boolean updateBook(int bookId, String title, String author, String isbn, Integer totalCopies) {
        Optional<Book> match = findBookById(bookId);
        if (match.isEmpty()) return false;
        Book b = match.get();
        if (title != null && !title.isBlank()) b.setTitle(title);
        if (author != null && !author.isBlank()) b.setAuthor(author);
        if (isbn != null && !isbn.isBlank()) b.setIsbn(isbn);
        if (totalCopies != null) b.setTotalCopies(totalCopies);
        return true;
    }

    public Optional<Book> findBookById(int id) {
        return books.stream().filter(b -> b.getId() == id).findFirst();
    }

    public List<Book> searchByTitle(String keyword) {
        String k = keyword.toLowerCase();
        return books.stream()
                .filter(b -> b.getTitle().toLowerCase().contains(k))
                .collect(Collectors.toList());
    }

    public List<Book> searchByAuthor(String keyword) {
        String k = keyword.toLowerCase();
        return books.stream()
                .filter(b -> b.getAuthor().toLowerCase().contains(k))
                .collect(Collectors.toList());
    }

    public List<Book> getAllBooks() {
        return Collections.unmodifiableList(books);
    }

    // ---------------------------------------------------------------- users

    public User registerUser(String name, String email, String phone) {
        User user = new User(nextUserId++, name, email, phone);
        users.add(user);
        return user;
    }

    public Optional<User> findUserById(int id) {
        return users.stream().filter(u -> u.getId() == id).findFirst();
    }

    public List<User> getAllUsers() {
        return Collections.unmodifiableList(users);
    }

    // --------------------------------------------------- issue / return flow

    /**
     * Issues a book to a user. Returns the created Transaction, or throws
     * IllegalStateException if the book is unavailable / ids are invalid.
     */
    public Transaction issueBook(int bookId, int userId) {
        Book book = findBookById(bookId)
                .orElseThrow(() -> new IllegalStateException("No book with id " + bookId));
        findUserById(userId)
                .orElseThrow(() -> new IllegalStateException("No user with id " + userId));

        if (!book.isAvailable()) {
            throw new IllegalStateException("\"" + book.getTitle() + "\" has no available copies right now");
        }

        LocalDate issueDate = LocalDate.now();
        LocalDate dueDate = issueDate.plusDays(LOAN_PERIOD_DAYS);
        Transaction txn = new Transaction(nextTxnId++, bookId, userId, issueDate, dueDate);
        transactions.add(txn);
        book.decrementAvailable();
        return txn;
    }

    /**
     * Returns a book for the given active transaction id, calculates the fine
     * (if any) and frees up a copy. Returns the fine amount charged.
     */
    public double returnBook(int transactionId) {
        Transaction txn = transactions.stream()
                .filter(t -> t.getId() == transactionId)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No transaction with id " + transactionId));

        if (!"ISSUED".equals(txn.getStatus())) {
            throw new IllegalStateException("Transaction " + transactionId + " is already closed");
        }

        LocalDate returnDate = LocalDate.now();
        double fine = calculateFine(txn.getDueDate(), returnDate);
        txn.markReturned(returnDate, fine);

        findBookById(txn.getBookId()).ifPresent(Book::incrementAvailable);
        return fine;
    }

    /** Fine calculation: FINE_PER_DAY for every day past the due date, 0 if on time. */
    public double calculateFine(LocalDate dueDate, LocalDate returnDate) {
        long lateDays = ChronoUnit.DAYS.between(dueDate, returnDate);
        return lateDays > 0 ? lateDays * FINE_PER_DAY : 0.0;
    }

    public List<Transaction> getActiveTransactionsForUser(int userId) {
        return transactions.stream()
                .filter(t -> t.getUserId() == userId && "ISSUED".equals(t.getStatus()))
                .collect(Collectors.toList());
    }

    public List<Transaction> getOverdueTransactions() {
        LocalDate today = LocalDate.now();
        return transactions.stream()
                .filter(t -> "ISSUED".equals(t.getStatus()) && t.getDueDate().isBefore(today))
                .collect(Collectors.toList());
    }

    public List<Transaction> getAllTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    public int getLoanPeriodDays() { return LOAN_PERIOD_DAYS; }
    public double getFinePerDay() { return FINE_PER_DAY; }
}
