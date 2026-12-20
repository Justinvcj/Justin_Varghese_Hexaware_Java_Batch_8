import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Day 1 - Set 2, Task 1 (Q6):
 * Searches a sorted list of 100,000 transaction IDs with Binary Search and
 * measures EXACT comparison counts for best, average, worst (and not-found)
 * cases, comparing directly against Linear Search.
 */
public class Q06_TransactionSearchComparisons {

    static class SearchResult {
        final int index;
        final int comparisons;

        SearchResult(int index, int comparisons) {
            this.index = index;
            this.comparisons = comparisons;
        }
    }

    // One comparison here means inspecting one array element (ids[i]) against target.
    public static SearchResult linearSearch(String[] ids, String target) {
        if (ids == null || target == null || target.trim().isEmpty()) {
            return new SearchResult(-1, 0);
        }
        int comparisons = 0;
        for (int i = 0; i < ids.length; i++) {
            comparisons++;
            if (ids[i].equals(target)) {
                return new SearchResult(i, comparisons);
            }
        }
        return new SearchResult(-1, comparisons);
    }

    // One comparison here means one compareTo() probe against ids[mid].
    public static SearchResult binarySearch(String[] ids, String target) {
        if (ids == null || target == null || target.trim().isEmpty()) {
            return new SearchResult(-1, 0);
        }
        int low = 0;
        int high = ids.length - 1;
        int comparisons = 0;

        while (low <= high) {
            int mid = low + (high - low) / 2;
            comparisons++;
            int cmp = ids[mid].compareTo(target);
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

    private static boolean isSorted(String[] ids) {
        for (int i = 1; i < ids.length; i++) {
            if (ids[i - 1].compareTo(ids[i]) > 0) {
                return false;
            }
        }
        return true;
    }

    private static Path resolveTransactionsPath(String[] args) {
        if (args.length > 0) {
            return Path.of(args[0]);
        }
        Path p1 = Path.of("data", "transactions.csv");
        if (Files.exists(p1)) {
            return p1;
        }
        return Path.of("day01", "data", "transactions.csv");
    }

    private static String[] loadTransactionIds(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("transactions.csv not found at: " + path.toAbsolutePath());
        }
        List<String> ids = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(path.toFile()))) {
            br.readLine(); // skip header
            String line;
            while ((line = br.readLine()) != null) {
                int comma = line.indexOf(',');
                if (comma > 0) {
                    ids.add(line.substring(0, comma).trim());
                }
            }
        }
        return ids.toArray(new String[0]);
    }

    public static void main(String[] args) {
        Path csvPath = resolveTransactionsPath(args);
        String[] ids;
        try {
            ids = loadTransactionIds(csvPath);
        } catch (IOException e) {
            System.out.println("Error loading file: " + e.getMessage());
            return;
        }

        System.out.println("=== Q06: Transaction ID Search Comparison Counts ===");
        System.out.println("Loaded file  : " + csvPath.normalize());
        System.out.println("Record count : " + ids.length);

        if (ids.length == 0 || !isSorted(ids)) {
            System.out.println("Input must be non-empty and sorted ascending by txnId.");
            return;
        }

        // Exact binary search stats across EVERY single one of the 100,000 IDs
        int binBest = Integer.MAX_VALUE;
        int binWorst = Integer.MIN_VALUE;
        long binTotalCmp = 0;
        String binBestId = "";
        String binWorstId = "";

        long binStart = System.nanoTime();
        for (int i = 0; i < ids.length; i++) {
            SearchResult res = binarySearch(ids, ids[i]);
            binTotalCmp += res.comparisons;
            if (res.comparisons < binBest) {
                binBest = res.comparisons;
                binBestId = ids[i];
            }
            if (res.comparisons > binWorst) {
                binWorst = res.comparisons;
                binWorstId = ids[i];
            }
        }
        long binElapsedNs = System.nanoTime() - binStart;

        SearchResult binNotFound = binarySearch(ids, "TXN999999");

        // Exact linear search comparison counts:
        // Best = 1 (ids[0]), Worst = n (ids[n-1] or absent), Average = (n + 1) / 2.
        // We also run 3 real probes + a 1,000-query timed sample to confirm empirically.
        int linBest = linearSearch(ids, ids[0]).comparisons;
        int linWorst = linearSearch(ids, ids[ids.length - 1]).comparisons;
        int linNotFound = linearSearch(ids, "TXN999999").comparisons;
        double linExactAvg = (ids.length + 1.0) / 2.0;

        long sampleLinTotalCmp = 0;
        int sampleCount = 1000;
        int step = ids.length / sampleCount;
        long linSampleStart = System.nanoTime();
        for (int i = 0; i < sampleCount; i++) {
            sampleLinTotalCmp += linearSearch(ids, ids[i * step]).comparisons;
        }
        long linSampleElapsedNs = System.nanoTime() - linSampleStart;

        System.out.println();
        System.out.printf("%-22s %-18s %-18s%n", "Case", "Binary Search", "Linear Search");
        System.out.println("------------------------------------------------------------");
        System.out.printf("%-22s %-18s %-18s%n",
                "Best case (found)", binBest + " (" + binBestId + ")", linBest + " (" + ids[0] + ")");
        System.out.printf("%-22s %-18.2f %-18.2f%n",
                "Average case (found)", (double) binTotalCmp / ids.length, linExactAvg);
        System.out.printf("%-22s %-18s %-18s%n",
                "Worst case (found)", binWorst + " (" + binWorstId + ")", linWorst + " (" + ids[ids.length - 1] + ")");
        System.out.printf("%-22s %-18d %-18d%n",
                "Not found (TXN999999)", binNotFound.comparisons, linNotFound);

        System.out.println();
        System.out.printf("Theoretical binary max floor(log2(%d)) + 1 = %d%n",
                ids.length, (int) (Math.log(ids.length) / Math.log(2)) + 1);
        System.out.printf("Full 100,000 binary lookups : %.3f ms total (%.3f us/lookup)%n",
                binElapsedNs / 1_000_000.0, binElapsedNs / 1_000.0 / ids.length);
        System.out.printf("1,000 sampled linear lookups: %.3f ms total (%.3f us/lookup, avg %.1f cmp)%n",
                linSampleElapsedNs / 1_000_000.0,
                linSampleElapsedNs / 1_000.0 / sampleCount,
                (double) sampleLinTotalCmp / sampleCount);
        System.out.printf("Average comparison reduction: %.1fx fewer comparisons with Binary Search%n",
                linExactAvg / ((double) binTotalCmp / ids.length));

        // Edge-case validation
        System.out.println();
        System.out.println("Edge-Case Validation:");
        System.out.println("  Null target  -> index=" + binarySearch(ids, null).index);
        System.out.println("  Empty array  -> index=" + binarySearch(new String[0], "TXN000001").index);
    }
}
