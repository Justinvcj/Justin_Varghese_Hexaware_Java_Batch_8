import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Day 1 - Set 1, Task 1 (Q1):
 * Loads orders.csv (50,000 records) and benchmarks Linear Search vs Binary Search
 * by orderId, counting both comparisons and elapsed time.
 */
public class Q01_OrderSearchBenchmark {

    static class Order {
        final String orderId;
        final String customerId;
        final long amountCents; // Stored in cents so money never suffers float rounding issues
        final String createdAt;

        Order(String orderId, String customerId, long amountCents, String createdAt) {
            this.orderId = orderId;
            this.customerId = customerId;
            this.amountCents = amountCents;
            this.createdAt = createdAt;
        }

        String formattedAmount() {
            return String.format("%d.%02d", amountCents / 100, amountCents % 100);
        }

        @Override
        public String toString() {
            return orderId + " | " + customerId + " | " + formattedAmount() + " | " + createdAt;
        }
    }

    static class SearchResult {
        final int index;
        final int comparisons;

        SearchResult(int index, int comparisons) {
            this.index = index;
            this.comparisons = comparisons;
        }
    }

    // Checks every order from index 0 onward until a match is found or the end is reached.
    // Works on unsorted data, but worst-case cost grows linearly with n.
    public static SearchResult linearSearch(Order[] orders, String targetId) {
        if (orders == null || targetId == null || targetId.trim().isEmpty()) {
            return new SearchResult(-1, 0);
        }
        String key = targetId.trim();
        int comparisons = 0;
        for (int i = 0; i < orders.length; i++) {
            comparisons++;
            if (orders[i].orderId.equals(key)) {
                return new SearchResult(i, comparisons);
            }
        }
        return new SearchResult(-1, comparisons);
    }

    // Repeatedly halves the search range. Requires orders to be sorted ascending by orderId.
    public static SearchResult binarySearch(Order[] orders, String targetId) {
        if (orders == null || targetId == null || targetId.trim().isEmpty()) {
            return new SearchResult(-1, 0);
        }
        String key = targetId.trim();
        int low = 0;
        int high = orders.length - 1;
        int comparisons = 0;

        while (low <= high) {
            // Prevents integer overflow that (low + high) / 2 can cause on huge arrays
            int mid = low + (high - low) / 2;
            comparisons++;
            int cmp = orders[mid].orderId.compareTo(key);
            if (cmp == 0) {
                return new SearchResult(mid, comparisons);
            } else if (cmp < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return new SearchResult(-1, comparisons);
    }

    // Verifies the binary-search precondition so we never return wrong results silently.
    private static boolean isSortedByOrderId(Order[] orders) {
        for (int i = 1; i < orders.length; i++) {
            if (orders[i - 1].orderId.compareTo(orders[i].orderId) > 0) {
                return false;
            }
        }
        return true;
    }

    private static Path resolveOrdersPath(String[] args) {
        if (args.length > 0) {
            return Path.of(args[0]);
        }
        Path p1 = Path.of("data", "orders.csv");
        if (Files.exists(p1)) {
            return p1;
        }
        return Path.of("day01", "data", "orders.csv");
    }

    private static long parseAmountToCents(String raw) {
        String text = raw.trim();
        int dot = text.indexOf('.');
        if (dot == -1) {
            return Long.parseLong(text) * 100L;
        }
        long whole = Long.parseLong(text.substring(0, dot));
        String frac = text.substring(dot + 1);
        if (frac.length() == 1) {
            frac = frac + "0";
        } else if (frac.length() > 2) {
            frac = frac.substring(0, 2);
        }
        long cents = Long.parseLong(frac);
        return whole >= 0 ? whole * 100L + cents : whole * 100L - cents;
    }

    private static Order[] loadOrders(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("orders.csv not found at: " + path.toAbsolutePath());
        }
        List<Order> list = new ArrayList<>();
        int skipped = 0;

        try (BufferedReader br = new BufferedReader(new FileReader(path.toFile()))) {
            String header = br.readLine(); // Skip CSV header row
            if (header == null) {
                return new Order[0];
            }
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length != 4) {
                    skipped++;
                    continue;
                }
                try {
                    long cents = parseAmountToCents(parts[2]);
                    if (cents < 0) {
                        skipped++;
                        continue;
                    }
                    list.add(new Order(parts[0].trim(), parts[1].trim(), cents, parts[3].trim()));
                } catch (NumberFormatException ex) {
                    skipped++;
                }
            }
        }
        if (skipped > 0) {
            System.out.println("Note: Skipped " + skipped + " malformed row(s).");
        }
        return list.toArray(new Order[0]);
    }

    public static void main(String[] args) {
        Path csvPath = resolveOrdersPath(args);
        Order[] orders;
        try {
            orders = loadOrders(csvPath);
        } catch (IOException e) {
            System.out.println("Error loading file: " + e.getMessage());
            return;
        }

        System.out.println("=== Q01: Retail Order Search Benchmark ===");
        System.out.println("Loaded file  : " + csvPath.normalize());
        System.out.println("Record count : " + orders.length);

        if (orders.length == 0) {
            System.out.println("No orders available to search.");
            return;
        }
        if (!isSortedByOrderId(orders)) {
            System.out.println("Input is not sorted by orderId; binary search requires sorted input.");
            return;
        }

        // Targeted single-lookup cases: first, middle, last, and missing
        String[] cases = {
            orders[0].orderId,
            orders[(orders.length - 1) / 2].orderId,
            orders[orders.length - 1].orderId,
            "ORD999999"
        };
        String[] labels = { "First (best for linear)", "Middle (best for binary)", "Last (worst for linear)", "Not Found" };

        System.out.println();
        System.out.println("Single-Lookup Comparison Counts:");
        System.out.printf("%-26s %-11s %-12s %-12s%n", "Case", "Target ID", "Linear Cmp", "Binary Cmp");
        System.out.println("-----------------------------------------------------------------");
        for (int i = 0; i < cases.length; i++) {
            SearchResult lr = linearSearch(orders, cases[i]);
            SearchResult br = binarySearch(orders, cases[i]);
            System.out.printf("%-26s %-11s %-12d %-12d%n",
                    labels[i], cases[i], lr.comparisons, br.comparisons);
        }

        // Sample order detail output
        SearchResult sample = binarySearch(orders, "ORD025000");
        System.out.println();
        System.out.println("Sample Lookup (ORD025000): "
                + (sample.index >= 0 ? orders[sample.index] : "Not found")
                + " [found in " + sample.comparisons + " binary comparisons]");

        // Benchmark 2,000 fixed random lookups after a short JIT warm-up
        int queriesCount = 2000;
        String[] queryIds = new String[queriesCount];
        Random rng = new Random(42L);
        for (int i = 0; i < queriesCount; i++) {
            int idx = rng.nextInt(orders.length);
            queryIds[i] = orders[idx].orderId;
        }

        // Warm-up keeps initial JVM class-loading and JIT compilation out of measured time
        for (int i = 0; i < 200; i++) {
            linearSearch(orders, queryIds[i]);
            binarySearch(orders, queryIds[i]);
        }

        long totalLinearCmp = 0;
        long linStart = System.nanoTime();
        for (int i = 0; i < queriesCount; i++) {
            totalLinearCmp += linearSearch(orders, queryIds[i]).comparisons;
        }
        long linElapsedNs = System.nanoTime() - linStart;

        long totalBinaryCmp = 0;
        long binStart = System.nanoTime();
        for (int i = 0; i < queriesCount; i++) {
            totalBinaryCmp += binarySearch(orders, queryIds[i]).comparisons;
        }
        long binElapsedNs = System.nanoTime() - binStart;

        System.out.println();
        System.out.println("Benchmark: " + queriesCount + " random lookups over " + orders.length + " orders");
        System.out.printf("Linear Search : %.3f ms total | %.2f us/lookup | avg %.1f comparisons%n",
                linElapsedNs / 1_000_000.0,
                linElapsedNs / 1_000.0 / queriesCount,
                (double) totalLinearCmp / queriesCount);
        System.out.printf("Binary Search : %.3f ms total | %.2f us/lookup | avg %.1f comparisons%n",
                binElapsedNs / 1_000_000.0,
                binElapsedNs / 1_000.0 / queriesCount,
                (double) totalBinaryCmp / queriesCount);
        System.out.printf("Speedup       : %.1fx faster (%.1fx fewer comparisons)%n",
                binElapsedNs > 0 ? (double) linElapsedNs / binElapsedNs : 0.0,
                totalBinaryCmp > 0 ? (double) totalLinearCmp / totalBinaryCmp : 0.0);

        // Edge-case checks prove invalid inputs do not crash
        System.out.println();
        System.out.println("Edge-Case Validation:");
        System.out.println("  Null target  -> index=" + binarySearch(orders, null).index);
        System.out.println("  Blank target -> index=" + binarySearch(orders, "   ").index);
        System.out.println("  Empty array  -> index=" + binarySearch(new Order[0], "ORD000001").index);

        System.out.println();
        System.out.println("Explanation: On 50,000 sorted records, linear search checks ~25,000 items on average O(n),");
        System.out.println("while binary search halves the range each step and needs at most 16 comparisons O(log n).");
    }
}
