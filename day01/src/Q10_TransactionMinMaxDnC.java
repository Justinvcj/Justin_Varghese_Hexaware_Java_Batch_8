import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Day 1 - Set 2, Task 5 (Q10):
 * Finds the highest and lowest transaction amount in transactions.csv (100,000 rows)
 * using Divide-and-Conquer vs a Brute-Force scan, comparing exact comparison counts
 * and elapsed runtime.
 */
public class Q10_TransactionMinMaxDnC {

    static class MinMaxResult {
        final long minCents;
        final String minTxnId;
        final long maxCents;
        final String maxTxnId;
        final long comparisons;

        MinMaxResult(long minCents, String minTxnId, long maxCents, String maxTxnId, long comparisons) {
            this.minCents = minCents;
            this.minTxnId = minTxnId;
            this.maxCents = maxCents;
            this.maxTxnId = maxTxnId;
            this.comparisons = comparisons;
        }
    }

    // Brute-force scan checks each element against both min and max: 2 * (n - 1) comparisons.
    public static MinMaxResult bruteForceMinMax(long[] amounts, String[] txnIds) {
        if (amounts == null || txnIds == null || amounts.length == 0 || amounts.length != txnIds.length) {
            throw new IllegalArgumentException("Input arrays must be non-empty and equal length");
        }
        long minVal = amounts[0];
        String minId = txnIds[0];
        long maxVal = amounts[0];
        String maxId = txnIds[0];
        long cmp = 0;

        for (int i = 1; i < amounts.length; i++) {
            cmp++;
            if (amounts[i] < minVal) {
                minVal = amounts[i];
                minId = txnIds[i];
            }
            cmp++;
            if (amounts[i] > maxVal) {
                maxVal = amounts[i];
                maxId = txnIds[i];
            }
        }
        return new MinMaxResult(minVal, minId, maxVal, maxId, cmp);
    }

    // Divide-and-Conquer (tournament style):
    //   - Size 1 -> 0 comparisons
    //   - Size 2 -> 1 comparison
    //   - Combine -> 2 comparisons (min vs min, max vs max)
    // Achieves exactly 3n/2 - 2 comparisons when n is a power of 2 (slightly higher
    // when midpoint splits create odd size-1 leaves, e.g. 165,534 for n=100,000).
    public static MinMaxResult divideAndConquerMinMax(long[] amounts, String[] txnIds) {
        if (amounts == null || txnIds == null || amounts.length == 0 || amounts.length != txnIds.length) {
            throw new IllegalArgumentException("Input arrays must be non-empty and equal length");
        }
        return dncHelper(amounts, txnIds, 0, amounts.length - 1);
    }

    private static MinMaxResult dncHelper(long[] amounts, String[] txnIds, int left, int right) {
        if (left == right) {
            return new MinMaxResult(amounts[left], txnIds[left], amounts[left], txnIds[left], 0);
        }
        if (right == left + 1) {
            if (amounts[left] <= amounts[right]) {
                return new MinMaxResult(amounts[left], txnIds[left], amounts[right], txnIds[right], 1);
            } else {
                return new MinMaxResult(amounts[right], txnIds[right], amounts[left], txnIds[left], 1);
            }
        }
        int mid = left + (right - left) / 2;
        MinMaxResult leftRes = dncHelper(amounts, txnIds, left, mid);
        MinMaxResult rightRes = dncHelper(amounts, txnIds, mid + 1, right);

        long cmp = leftRes.comparisons + rightRes.comparisons + 2;
        long minVal;
        String minId;
        if (leftRes.minCents <= rightRes.minCents) {
            minVal = leftRes.minCents;
            minId = leftRes.minTxnId;
        } else {
            minVal = rightRes.minCents;
            minId = rightRes.minTxnId;
        }

        long maxVal;
        String maxId;
        if (leftRes.maxCents >= rightRes.maxCents) {
            maxVal = leftRes.maxCents;
            maxId = leftRes.maxTxnId;
        } else {
            maxVal = rightRes.maxCents;
            maxId = rightRes.maxTxnId;
        }
        return new MinMaxResult(minVal, minId, maxVal, maxId, cmp);
    }

    private static String formatMoney(long cents) {
        return String.format("%d.%02d", cents / 100, cents % 100);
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

    public static void main(String[] args) {
        Path csvPath = resolveTransactionsPath(args);
        List<Long> amountList = new ArrayList<>();
        List<String> idList = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(csvPath.toFile()))) {
            br.readLine(); // skip header
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length != 5) {
                    continue;
                }
                try {
                    amountList.add(parseAmountToCents(parts[2]));
                    idList.add(parts[0].trim());
                } catch (NumberFormatException ignored) {
                    // Skip malformed row safely
                }
            }
        } catch (IOException e) {
            System.out.println("Error loading file: " + e.getMessage());
            return;
        }

        int n = amountList.size();
        long[] amounts = new long[n];
        String[] txnIds = new String[n];
        for (int i = 0; i < n; i++) {
            amounts[i] = amountList.get(i);
            txnIds[i] = idList.get(i);
        }

        System.out.println("=== Q10: Min & Max Transaction Amount (Divide-and-Conquer vs Brute Force) ===");
        System.out.println("Loaded transactions: " + n);

        // Short warm-up
        for (int i = 0; i < 10; i++) {
            bruteForceMinMax(amounts, txnIds);
            divideAndConquerMinMax(amounts, txnIds);
        }

        long bfStart = System.nanoTime();
        MinMaxResult bf = bruteForceMinMax(amounts, txnIds);
        long bfNs = System.nanoTime() - bfStart;

        long dncStart = System.nanoTime();
        MinMaxResult dnc = divideAndConquerMinMax(amounts, txnIds);
        long dncNs = System.nanoTime() - dncStart;

        System.out.println();
        System.out.printf("%-22s %-18s %-18s %-14s %-12s%n",
                "Approach", "Min (ID)", "Max (ID)", "Comparisons", "Time (ms)");
        System.out.println("---------------------------------------------------------------------------------------");
        System.out.printf("%-22s %-18s %-18s %-14d %-12.3f%n",
                "Brute Force Scan",
                formatMoney(bf.minCents) + " (" + bf.minTxnId + ")",
                formatMoney(bf.maxCents) + " (" + bf.maxTxnId + ")",
                bf.comparisons, bfNs / 1_000_000.0);
        System.out.printf("%-22s %-18s %-18s %-14d %-12.3f%n",
                "Divide and Conquer",
                formatMoney(dnc.minCents) + " (" + dnc.minTxnId + ")",
                formatMoney(dnc.maxCents) + " (" + dnc.maxTxnId + ")",
                dnc.comparisons, dncNs / 1_000_000.0);

        double savedPct = 100.0 * (bf.comparisons - dnc.comparisons) / bf.comparisons;
        System.out.println();
        System.out.printf("Comparison savings : %d fewer comparisons (%.2f%% less than brute-force)%n",
                bf.comparisons - dnc.comparisons, savedPct);
        System.out.println("Exact match check  : " + (bf.minCents == dnc.minCents && bf.maxCents == dnc.maxCents));
        System.out.println("Note on wall-clock : Both are O(n). Brute-force often matches or slightly beats recursive");
        System.out.println("D&C in raw nanoseconds because it avoids call-stack frames and result-object allocation,");
        System.out.println("even though midpoint D&C does significantly fewer element comparisons.");
        System.out.println("Tip: exact 3n/2 - 2 (149,998 for n=100,000) occurs when n is a power of 2 or elements are paired.");

        // Edge-case validation
        System.out.println();
        System.out.println("Edge-Case Validation:");
        MinMaxResult single = divideAndConquerMinMax(new long[] { 5000 }, new String[] { "TXN_ONLY" });
        System.out.println("  Single item -> min=" + formatMoney(single.minCents)
                + ", max=" + formatMoney(single.maxCents) + ", cmp=" + single.comparisons);
        try {
            divideAndConquerMinMax(new long[0], new String[0]);
        } catch (IllegalArgumentException ex) {
            System.out.println("  Empty array -> caught " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }
}
