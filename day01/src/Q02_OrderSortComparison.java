import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Day 1 - Set 1, Task 2 (Q2):
 * Ranks orders by amount (descending) using:
 *   1. Bubble Sort - O(n^2) (with first 3 passes printed for tracing)
 *   2. Merge Sort  - O(n log n) (stable)
 *   3. Built-in Arrays.sort (TimSort for objects in JDK 25)
 * Compares all three on 10,000 records loaded from orders.csv.
 */
public class Q02_OrderSortComparison {

    static class Order {
        final String orderId;
        final long amountCents;

        Order(String orderId, long amountCents) {
            this.orderId = orderId;
            this.amountCents = amountCents;
        }

        String formattedAmount() {
            return String.format("%d.%02d", amountCents / 100, amountCents % 100);
        }

        @Override
        public String toString() {
            return orderId + "(" + formattedAmount() + ")";
        }
    }

    static class SortStats {
        long comparisons;
        long swapsOrCopies;
        long elapsedNs;
    }

    // Explicit Comparator class keeps Day 1 code beginner-friendly (no lambdas required).
    static class AmountDescendingComparator implements Comparator<Order> {
        @Override
        public int compare(Order a, Order b) {
            return Long.compare(b.amountCents, a.amountCents);
        }
    }

    // O(n^2) Bubble Sort in descending order.
    // Early-exit stops immediately if a full pass makes zero swaps (best case O(n)).
    public static SortStats bubbleSortDesc(Order[] arr, boolean printFirstThreePasses) {
        SortStats stats = new SortStats();
        if (arr == null || arr.length <= 1) {
            return stats;
        }
        long start = System.nanoTime();
        int n = arr.length;

        for (int pass = 0; pass < n - 1; pass++) {
            boolean swapped = false;
            for (int j = 0; j < n - 1 - pass; j++) {
                stats.comparisons++;
                // Strict '<' keeps equal amounts in original order, preserving stability
                if (arr[j].amountCents < arr[j + 1].amountCents) {
                    Order temp = arr[j];
                    arr[j] = arr[j + 1];
                    arr[j + 1] = temp;
                    stats.swapsOrCopies++;
                    swapped = true;
                }
            }
            if (printFirstThreePasses && pass < 3) {
                System.out.println("  After Pass " + (pass + 1) + ": " + formatOrderAmounts(arr));
            }
            if (!swapped) {
                break;
            }
        }
        stats.elapsedNs = System.nanoTime() - start;
        return stats;
    }

    // O(n log n) Merge Sort in descending order.
    // One reusable auxiliary buffer avoids allocating a new array on every merge call.
    public static SortStats mergeSortDesc(Order[] arr) {
        SortStats stats = new SortStats();
        if (arr == null || arr.length <= 1) {
            return stats;
        }
        long start = System.nanoTime();
        Order[] buffer = new Order[arr.length];
        mergeSortHelper(arr, buffer, 0, arr.length - 1, stats);
        stats.elapsedNs = System.nanoTime() - start;
        return stats;
    }

    private static void mergeSortHelper(Order[] arr, Order[] buffer, int left, int right, SortStats stats) {
        if (left >= right) {
            return;
        }
        int mid = left + (right - left) / 2;
        mergeSortHelper(arr, buffer, left, mid, stats);
        mergeSortHelper(arr, buffer, mid + 1, right, stats);
        mergeDesc(arr, buffer, left, mid, right, stats);
    }

    private static void mergeDesc(Order[] arr, Order[] buffer, int left, int mid, int right, SortStats stats) {
        int i = left;
        int j = mid + 1;
        int k = left;

        while (i <= mid && j <= right) {
            stats.comparisons++;
            // '>=' ensures left-side ties stay ahead of right-side ties (stability)
            if (arr[i].amountCents >= arr[j].amountCents) {
                buffer[k++] = arr[i++];
            } else {
                buffer[k++] = arr[j++];
            }
            stats.swapsOrCopies++;
        }
        while (i <= mid) {
            buffer[k++] = arr[i++];
            stats.swapsOrCopies++;
        }
        while (j <= right) {
            buffer[k++] = arr[j++];
            stats.swapsOrCopies++;
        }
        for (int idx = left; idx <= right; idx++) {
            arr[idx] = buffer[idx];
        }
    }

    private static boolean isSortedDescending(Order[] arr) {
        for (int i = 1; i < arr.length; i++) {
            if (arr[i - 1].amountCents < arr[i].amountCents) {
                return false;
            }
        }
        return true;
    }

    private static boolean sameOrderSequence(Order[] a, Order[] b) {
        if (a.length != b.length) {
            return false;
        }
        for (int i = 0; i < a.length; i++) {
            if (!a[i].orderId.equals(b[i].orderId)) {
                return false;
            }
        }
        return true;
    }

    private static String formatOrderAmounts(Order[] arr) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < arr.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(arr[i].orderId).append("=").append(arr[i].formattedAmount());
        }
        return sb.append("]").toString();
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
        return whole * 100L + Long.parseLong(frac);
    }

    private static Order[] loadFirstNOrders(Path path, int limit) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("orders.csv not found at: " + path.toAbsolutePath());
        }
        List<Order> list = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(path.toFile()))) {
            br.readLine(); // skip header
            String line;
            while ((line = br.readLine()) != null && list.size() < limit) {
                String[] parts = line.split(",");
                if (parts.length != 4) {
                    continue;
                }
                try {
                    long cents = parseAmountToCents(parts[2]);
                    if (cents >= 0) {
                        list.add(new Order(parts[0].trim(), cents));
                    }
                } catch (NumberFormatException ignored) {
                    // Skip bad row safely
                }
            }
        }
        return list.toArray(new Order[0]);
    }

    public static void main(String[] args) {
        System.out.println("=== Q02: Order Sort Comparison (Descending by Amount) ===");

        // Part 1: Small 8-order trace of Bubble Sort (first 3 passes)
        Order[] traceSample = {
            new Order("O1", 45000),
            new Order("O2", 12000),
            new Order("O3", 89000),
            new Order("O4", 31000),
            new Order("O5", 64000),
            new Order("O6", 12000),
            new Order("O7", 95000),
            new Order("O8", 50000)
        };
        System.out.println();
        System.out.println("Part A - Bubble Sort First 3 Passes Trace (Descending):");
        System.out.println("  Initial     : " + formatOrderAmounts(traceSample));
        bubbleSortDesc(traceSample, true);
        System.out.println("  Final Sorted: " + formatOrderAmounts(traceSample));

        // Part 2: Benchmark on 10,000 real records from orders.csv
        Path csvPath = resolveOrdersPath(args);
        Order[] original;
        try {
            original = loadFirstNOrders(csvPath, 10_000);
        } catch (IOException e) {
            System.out.println("Error loading file: " + e.getMessage());
            return;
        }
        if (original.length == 0) {
            System.out.println("No valid orders found.");
            return;
        }

        // Warm-up on a small slice so built-in TimSort classes are loaded before timing
        Order[] warmup = Arrays.copyOf(original, Math.min(500, original.length));
        mergeSortDesc(warmup);
        Arrays.sort(Arrays.copyOf(warmup, warmup.length), new AmountDescendingComparator());

        Order[] forBubble = Arrays.copyOf(original, original.length);
        Order[] forMerge = Arrays.copyOf(original, original.length);
        Order[] forBuiltIn = Arrays.copyOf(original, original.length);

        SortStats bubbleStats = bubbleSortDesc(forBubble, false);
        SortStats mergeStats = mergeSortDesc(forMerge);

        long builtInStart = System.nanoTime();
        Arrays.sort(forBuiltIn, new AmountDescendingComparator());
        long builtInElapsedNs = System.nanoTime() - builtInStart;

        System.out.println();
        System.out.println("Part B - Benchmark on " + original.length + " records from orders.csv:");
        System.out.printf("%-22s %-12s %-15s %-18s %-8s%n",
                "Algorithm", "Time (ms)", "Comparisons", "Swaps / Copies", "Sorted?");
        System.out.println("----------------------------------------------------------------------------");
        System.out.printf("%-22s %-12.3f %-15d %-18d %-8s%n",
                "Bubble Sort O(n^2)", bubbleStats.elapsedNs / 1_000_000.0,
                bubbleStats.comparisons, bubbleStats.swapsOrCopies, isSortedDescending(forBubble));
        System.out.printf("%-22s %-12.3f %-15d %-18d %-8s%n",
                "Merge Sort O(n log n)", mergeStats.elapsedNs / 1_000_000.0,
                mergeStats.comparisons, mergeStats.swapsOrCopies, isSortedDescending(forMerge));
        System.out.printf("%-22s %-12.3f %-15s %-18s %-8s%n",
                "Arrays.sort (TimSort)", builtInElapsedNs / 1_000_000.0,
                "N/A (JDK)", "N/A (JDK)", isSortedDescending(forBuiltIn));

        System.out.println();
        System.out.println("Stability/Identity Check (all three identical order sequences?):");
        System.out.println("  Bubble == Merge   : " + sameOrderSequence(forBubble, forMerge));
        System.out.println("  Merge  == BuiltIn : " + sameOrderSequence(forMerge, forBuiltIn));

        System.out.println();
        System.out.println("Top 5 Orders by Amount:");
        for (int i = 0; i < Math.min(5, forMerge.length); i++) {
            System.out.println("  #" + (i + 1) + " " + forMerge[i]);
        }

        // Edge-case validation
        Order[] empty = new Order[0];
        mergeSortDesc(empty);
        bubbleSortDesc(empty, false);
        System.out.println();
        System.out.println("Edge-Case Validation: empty array length after sorting = " + empty.length);
    }
}
