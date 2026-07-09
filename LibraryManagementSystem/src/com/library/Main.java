package com.library;

import com.library.model.Book;
import com.library.model.Transaction;
import com.library.model.User;
import com.library.service.LibraryService;

import java.util.List;
import java.util.Scanner;

/**
 * Console entry point. Pure presentation / input-handling layer — all
 * real logic lives in LibraryService, keeping concerns separated.
 */
public class Main {

    private static final Scanner scanner = new Scanner(System.in);
    private static final LibraryService library = new LibraryService();

    public static void main(String[] args) {
        System.out.println("=======================================");
        System.out.println(" Library Management System");
        System.out.println("=======================================");

        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1": addBook(); break;
                    case "2": removeBook(); break;
                    case "3": updateBook(); break;
                    case "4": listBooks(); break;
                    case "5": searchBooks(); break;
                    case "6": registerUser(); break;
                    case "7": listUsers(); break;
                    case "8": issueBook(); break;
                    case "9": returnBook(); break;
                    case "10": viewOverdue(); break;
                    case "11": viewUserLoans(); break;
                    case "12": viewAllTransactions(); break;
                    case "0":
                        library.saveAll();
                        System.out.println("Data saved. Goodbye!");
                        running = false;
                        break;
                    default:
                        System.out.println("Invalid option, try again.");
                }
            } catch (IllegalStateException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            } catch (Exception e) {
                System.out.println("Unexpected error: " + e.getMessage());
            }
            // Persist after every mutating action so nothing is lost on crash.
            library.saveAll();
        }
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("---------------- MENU ----------------");
        System.out.println(" 1. Add Book");
        System.out.println(" 2. Remove Book");
        System.out.println(" 3. Update Book");
        System.out.println(" 4. List All Books");
        System.out.println(" 5. Search Books (title/author)");
        System.out.println(" 6. Register User");
        System.out.println(" 7. List All Users");
        System.out.println(" 8. Issue Book");
        System.out.println(" 9. Return Book");
        System.out.println("10. View Overdue Books");
        System.out.println("11. View a User's Current Loans");
        System.out.println("12. View All Transactions");
        System.out.println(" 0. Exit");
        System.out.print("Choose an option: ");
    }

    // ------------------------------------------------------------- books

    private static void addBook() {
        System.out.print("Title: ");
        String title = scanner.nextLine().trim();
        System.out.print("Author: ");
        String author = scanner.nextLine().trim();
        System.out.print("ISBN: ");
        String isbn = scanner.nextLine().trim();
        System.out.print("Number of copies: ");
        int copies = Integer.parseInt(scanner.nextLine().trim());

        Book book = library.addBook(title, author, isbn, copies);
        System.out.println("Added: " + book);
    }

    private static void removeBook() {
        System.out.print("Book ID to remove: ");
        int id = Integer.parseInt(scanner.nextLine().trim());
        boolean ok = library.removeBook(id);
        System.out.println(ok ? "Book removed." : "Could not remove (not found, or a copy is currently issued).");
    }

    private static void updateBook() {
        System.out.print("Book ID to update: ");
        int id = Integer.parseInt(scanner.nextLine().trim());
        System.out.print("New title (blank = keep current): ");
        String title = scanner.nextLine().trim();
        System.out.print("New author (blank = keep current): ");
        String author = scanner.nextLine().trim();
        System.out.print("New ISBN (blank = keep current): ");
        String isbn = scanner.nextLine().trim();
        System.out.print("New total copies (blank = keep current): ");
        String copiesStr = scanner.nextLine().trim();
        Integer copies = copiesStr.isEmpty() ? null : Integer.parseInt(copiesStr);

        boolean ok = library.updateBook(id, title, author, isbn, copies);
        System.out.println(ok ? "Book updated." : "Book not found.");
    }

    private static void listBooks() {
        List<Book> all = library.getAllBooks();
        if (all.isEmpty()) {
            System.out.println("No books in catalogue yet.");
            return;
        }
        all.forEach(System.out::println);
    }

    private static void searchBooks() {
        System.out.print("Search by (1) Title or (2) Author: ");
        String mode = scanner.nextLine().trim();
        System.out.print("Keyword: ");
        String keyword = scanner.nextLine().trim();

        List<Book> results = "2".equals(mode)
                ? library.searchByAuthor(keyword)
                : library.searchByTitle(keyword);

        if (results.isEmpty()) {
            System.out.println("No matches found.");
        } else {
            results.forEach(System.out::println);
        }
    }

    // ------------------------------------------------------------- users

    private static void registerUser() {
        System.out.print("Name: ");
        String name = scanner.nextLine().trim();
        System.out.print("Email: ");
        String email = scanner.nextLine().trim();
        System.out.print("Phone: ");
        String phone = scanner.nextLine().trim();

        User user = library.registerUser(name, email, phone);
        System.out.println("Registered: " + user);
    }

    private static void listUsers() {
        List<User> all = library.getAllUsers();
        if (all.isEmpty()) {
            System.out.println("No users registered yet.");
            return;
        }
        all.forEach(System.out::println);
    }

    // ------------------------------------------------------ issue/return

    private static void issueBook() {
        System.out.print("Book ID: ");
        int bookId = Integer.parseInt(scanner.nextLine().trim());
        System.out.print("User ID: ");
        int userId = Integer.parseInt(scanner.nextLine().trim());

        Transaction txn = library.issueBook(bookId, userId);
        System.out.println("Issued! " + txn);
        System.out.println("Loan period: " + library.getLoanPeriodDays() + " days. Fine: Rs."
                + library.getFinePerDay() + " per day late.");
    }

    private static void returnBook() {
        System.out.print("Transaction ID: ");
        int txnId = Integer.parseInt(scanner.nextLine().trim());

        double fine = library.returnBook(txnId);
        if (fine > 0) {
            System.out.printf("Book returned. Late fine due: Rs.%.2f%n", fine);
        } else {
            System.out.println("Book returned on time. No fine.");
        }
    }

    private static void viewOverdue() {
        List<Transaction> overdue = library.getOverdueTransactions();
        if (overdue.isEmpty()) {
            System.out.println("No overdue books. Nice!");
            return;
        }
        overdue.forEach(System.out::println);
    }

    private static void viewUserLoans() {
        System.out.print("User ID: ");
        int userId = Integer.parseInt(scanner.nextLine().trim());
        List<Transaction> loans = library.getActiveTransactionsForUser(userId);
        if (loans.isEmpty()) {
            System.out.println("This user has no active loans.");
            return;
        }
        loans.forEach(System.out::println);
    }

    private static void viewAllTransactions() {
        List<Transaction> all = library.getAllTransactions();
        if (all.isEmpty()) {
            System.out.println("No transactions yet.");
            return;
        }
        all.forEach(System.out::println);
    }
}
