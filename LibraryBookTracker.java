import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class LibraryBookTracker {
    private static int validRecords = 0, searchResults = 0, booksAdded = 0, errorCount = 0;

    public static void main(String[] args) {
        try {
            if (args.length < 2) throw new InsufficientArgumentsException("Fewer than two arguments provided.");
            if (!args[0].endsWith(".txt")) throw new InvalidFileNameException("File must end with .txt");

            File catalogFile = new File(args[0]);
            ensureFileExists(catalogFile); 

            List<Book> books = loadCatalog(catalogFile);
            String operation = args[1];

            
            if (operation.matches("\\d{13}")) {
                searchByISBN(books, operation);
            } else if (operation.contains(":")) {
                addNewBook(catalogFile, books, operation);
            } else {
                searchByTitle(books, operation);
            }

        } catch (BookCatalogException e) {
            logError("System", e.getClass().getSimpleName() + ": " + e.getMessage(), args.length > 1 ? args[1] : "N/A");
            System.err.println("Exception: " + e.getMessage());
        } catch (IOException e) {
            System.err.println("File Error: " + e.getMessage());
        } finally {
            printStatistics();
            System.out.println("Thank you for using the Library Book Tracker.");
        }
    }

    private static void ensureFileExists(File file) throws IOException {
        if (file.getParentFile() != null) file.getParentFile().mkdirs();
        if (!file.exists()) file.createNewFile();
    }

    private static List<Book> loadCatalog(File file) {
        List<Book> list = new ArrayList<>();
        try (Scanner sc = new Scanner(file)) {
            while (sc.hasNextLine()) {
                String line = sc.nextLine();
                if (line.trim().isEmpty()) continue;
                try {
                    list.add(parseAndValidateLine(line));
                    validRecords++;
                } catch (BookCatalogException e) {
                    logError(file.getName(), e.getClass().getSimpleName() + ": " + e.getMessage(), line);
                }
            }
        } catch (FileNotFoundException e) {
            
            System.err.println("Catalog file not found.");
        }
        return list;
    }

    private static Book parseAndValidateLine(String line) throws MalformedBookEntryException, InvalidISBNException {
        String[] parts = line.split(":");
        if (parts.length != 4) throw new MalformedBookEntryException("Line must have 4 fields.");

        String title = parts[0].trim();
        String author = parts[1].trim();
        String isbn = parts[2].trim();
        String copiesStr = parts[3].trim();

        if (title.isEmpty() || author.isEmpty()) throw new MalformedBookEntryException("Title/Author empty.");
        
        if (!isbn.matches("\\d{13}")) {
            throw new InvalidISBNException("ISBN must be 13 digits: " + isbn);
        }

        try {
            int copies = Integer.parseInt(copiesStr);
            if (copies <= 0) throw new MalformedBookEntryException("Copies must be > 0.");
            return new Book(title, author, isbn, copies);
        } catch (NumberFormatException e) {
            throw new MalformedBookEntryException("Copies not an integer.");
        }
    }

    private static void searchByTitle(List<Book> books, String keyword) {
        printHeader();
        for (Book b : books) {
            if (b.title.toLowerCase().contains(keyword.toLowerCase())) {
                printRow(b);
                searchResults++;
            }
        }
    }

    private static void searchByISBN(List<Book> books, String isbn) throws DuplicateISBNException {
        Book found = null;
        for (Book b : books) {
            if (b.isbn.equals(isbn)) {
                if (found != null) throw new DuplicateISBNException("Duplicate ISBN found.");
                found = b;
            }
        }
        if (found != null) {
            printHeader();
            printRow(found);
            searchResults = 1;
        }
    }

    private static void addNewBook(File file, List<Book> books, String data) throws BookCatalogException {
        Book b = parseAndValidateLine(data);
        books.add(b);
        Collections.sort(books);
        
        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            for (Book book : books) {
                pw.println(book.title + ":" + book.author + ":" + book.isbn + ":" + book.copies);
            }
            booksAdded = 1;
            printHeader();
            printRow(b);
        } catch (IOException e) {
            System.err.println("Could not save to file.");
        }
    }

    private static void logError(String src, String msg, String text) {
        errorCount++;
        try (PrintWriter pw = new PrintWriter(new FileWriter("errors.log", true))) {
            String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            pw.printf("[%s] INVALID: \"%s\" - %s\n", time, text, msg);
        } catch (IOException e) {
            System.err.println("Could not write to errors.log");
        }
    }

    private static void printHeader() {
        
        System.out.printf("%-30s %-20s %-15s %5s\n", "Title", "Author", "ISBN", "Copies");
        System.out.println("---------------------------------------------------------------------------");
    }

    private static void printRow(Book b) {
        System.out.printf("%-30s %-20s %-15s %5d\n", b.title, b.author, b.isbn, b.copies);
    }

    private static void printStatistics() {
        System.out.println("\n--- Statistics ---");
        System.out.println("Valid records: " + validRecords);
        System.out.println("Search results: " + searchResults);
        System.out.println("Books added: " + booksAdded);
        System.out.println("Errors: " + errorCount);
    }
}