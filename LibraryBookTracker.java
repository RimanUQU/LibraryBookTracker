import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class LibraryBookTracker {

    private static final List<Book> catalog = new ArrayList<>();
    private static int validRecords = 0;
    private static int errorCount = 0;
    private static int addedCount = 0;
    private static int searchResults = 0;
    

    public static void main(String[] args) {
        if (args.length < 2) {
            System.out.println("Usage: java LibraryBookTracker <file.txt> <operation/search_query>");
            return;
        }

        File file = new File(args[0]);
        String inputParam = args[1];

        
        Thread fileThread = new Thread(new FileReaderTask(file));
        
        Thread opThread = new Thread(new OperationAnalyzerTask(file, inputParam));

        try {
            fileThread.start();
            
            fileThread.join();

    
            opThread.start();
            
            opThread.join();

        } catch (InterruptedException e) {
            System.err.println("Thread Error: " + e.getMessage());
        }

        printSummary();
    }

    static class FileReaderTask implements Runnable {
        private final File file;
        public FileReaderTask(File file) { this.file = file; }

        @Override
        public void run() {
            System.out.println("\n[Thread 1: FileReader] - Status: Started");
            loadCatalog(file);
            System.out.println("[Thread 1: FileReader] - Status: Finished loading " + validRecords + " records.");
        }
    }

    static class OperationAnalyzerTask implements Runnable {
        private final File file;
        private final String input;
        public OperationAnalyzerTask(File file, String input) {
            this.file = file;
            this.input = input;
        }

        @Override
        public void run() {
            System.out.println("[Thread 2: OperationAnalyzer] - Status: Started");
            processOperation(file, input);
            System.out.println("[Thread 2: OperationAnalyzer] - Status: Finished processing.");
        }
    }


    private static void loadCatalog(File file) {
        if (!file.exists()) return;
        try (Scanner sc = new Scanner(file, "UTF-8")) {
            while (sc.hasNextLine()) {
                String line = sc.nextLine();
                if (line.trim().isEmpty()) continue;
                try {
                    catalog.add(parseLine(line));
                    validRecords++;
                } catch (Exception e) {
                    logError("catalog.txt", e.getMessage(), line);
                }
            }
        } catch (IOException e) {
            System.err.println("Read error: " + e.getMessage());
        }
    }

    private static void processOperation(File file, String input) {
        if (input.contains(":")) {
            try {
                Book newBook = parseLine(input);
                catalog.add(newBook);
                addedCount++;
                saveToFile(file);
                System.out.println("Result: Successfully added [" + newBook.title + "]");
            } catch (Exception e) {
                logError(file.getName(), e.getMessage(), input);
            }
        } else {
            System.out.println("\n--- Search Results for: '" + input + "' ---");
            System.out.printf("%-20s | %-15s | %-13s | %-5s\n", "Title", "Author", "ISBN", "Copies");
            for (Book b : catalog) {
                if (b.title.toLowerCase().contains(input.toLowerCase()) || b.isbn.equals(input)) {
                    System.out.printf("%-20s | %-15s | %-13s | %-5d\n", b.title, b.author, b.isbn, b.copies);
                    searchResults++;
                }
            }
        }
    }

    private static Book parseLine(String line) throws Exception {
        String[] parts = line.split(":");
        if (parts.length != 4) throw new Exception("Invalid Data Format");
        String title = parts[0], author = parts[1], isbn = parts[2];
        int copies = Integer.parseInt(parts[3]);
        if (isbn.length() != 13) throw new Exception("ISBN must be 13 digits");
        return new Book(title, author, isbn, copies);
    }

    private static void saveToFile(File file) {
        Collections.sort(catalog, (b1, b2) -> b1.title.compareToIgnoreCase(b2.title));
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), "UTF-8"))) {
            for (Book b : catalog) {
                pw.println(b.title + ":" + b.author + ":" + b.isbn + ":" + b.copies);
            }
        } catch (IOException e) {
            System.err.println("Save error: " + e.getMessage());
        }
    }

    private static void logError(String src, String msg, String text) {
        errorCount++;
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream("errors.log", true), "UTF-8"))) {
            String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            pw.printf("[%s] Error in %s: %s (Text: %s)\n", time, src, msg, text);
        } catch (IOException e) { }
    }

    private static void printSummary() {
        System.out.println("\n================ STATISTICS ================");
        System.out.println("Records Loaded: " + validRecords);
        System.out.println("Items Added:    " + addedCount);
        System.out.println("Search Matches: " + searchResults);
        System.out.println("Errors Logged:  " + errorCount);
        System.out.println("============================================\n");
    }
}