package com.library.model;

/**
 * Represents a single book title in the library catalogue.
 * A book can have multiple physical copies, tracked via
 * totalCopies / availableCopies.
 */
public class Book {
    private int id;
    private String title;
    private String author;
    private String isbn;
    private int totalCopies;
    private int availableCopies;

    public Book(int id, String title, String author, String isbn, int totalCopies) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.totalCopies = totalCopies;
        this.availableCopies = totalCopies;
    }

    // Used when reloading from storage where availableCopies is already known
    public Book(int id, String title, String author, String isbn, int totalCopies, int availableCopies) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getIsbn() { return isbn; }
    public int getTotalCopies() { return totalCopies; }
    public int getAvailableCopies() { return availableCopies; }

    public void setTitle(String title) { this.title = title; }
    public void setAuthor(String author) { this.author = author; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public void setTotalCopies(int totalCopies) {
        int diff = totalCopies - this.totalCopies;
        this.totalCopies = totalCopies;
        this.availableCopies = Math.max(0, this.availableCopies + diff);
    }

    public boolean isAvailable() {
        return availableCopies > 0;
    }

    public void decrementAvailable() {
        if (availableCopies > 0) availableCopies--;
    }

    public void incrementAvailable() {
        if (availableCopies < totalCopies) availableCopies++;
    }

    /** Serialize to a pipe-delimited line for file storage. */
    public String toFileLine() {
        return id + "|" + title + "|" + author + "|" + isbn + "|" + totalCopies + "|" + availableCopies;
    }

    public static Book fromFileLine(String line) {
        String[] p = line.split("\\|", -1);
        return new Book(
                Integer.parseInt(p[0]), p[1], p[2], p[3],
                Integer.parseInt(p[4]), Integer.parseInt(p[5])
        );
    }

    @Override
    public String toString() {
        return String.format("[%d] \"%s\" by %s (ISBN: %s) - %d/%d available",
                id, title, author, isbn, availableCopies, totalCopies);
    }
}
