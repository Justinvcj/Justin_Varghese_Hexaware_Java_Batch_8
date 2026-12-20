import java.util.Arrays;

/**
 * Day 1 - Set 2, Task 2 (Q7):
 * Sorts a customer's card statement by posting date/time using:
 *   1. Insertion Sort (stable, O(n^2) worst / O(n) nearly sorted)
 *   2. Merge Sort     (stable, O(n log n) always)
 * Demonstrates stability using tied timestamps and contrasts with unstable Selection Sort.
 */
public class Q07_StatementSortStability {

    static class StatementEntry {
        final int ledgerOrder;    // Original statement sequence before sorting
        final String txnId;
        final String postedAt;    // ISO timestamp sorts lexicographically = chronologically
        final String description;
        final String amount;

        StatementEntry(int ledgerOrder, String txnId, String postedAt, String description, String amount) {
            this.ledgerOrder = ledgerOrder;
            this.txnId = txnId;
            this.postedAt = postedAt;
            this.description = description;
            this.amount = amount;
        }

        @Override
        public String toString() {
            return String.format("#%d %-6s | %s | %-20s | %s",
                    ledgerOrder, txnId, postedAt, description, amount);
        }
    }

    // Insertion Sort is stable because the inner while uses strict '>' (not '>=').
    // Equal timestamps never jump past an earlier equal-timestamp entry.
    public static void insertionSortByDate(StatementEntry[] arr) {
        if (arr == null || arr.length <= 1) {
            return;
        }
        for (int i = 1; i < arr.length; i++) {
            StatementEntry key = arr[i];
            int j = i - 1;
            while (j >= 0 && arr[j].postedAt.compareTo(key.postedAt) > 0) {
                arr[j + 1] = arr[j];
                j--;
            }
            arr[j + 1] = key;
        }
    }

    // Merge Sort is stable because merge picks the LEFT element on ties (<= 0).
    public static void mergeSortByDate(StatementEntry[] arr) {
        if (arr == null || arr.length <= 1) {
            return;
        }
        StatementEntry[] buffer = new StatementEntry[arr.length];
        mergeSortHelper(arr, buffer, 0, arr.length - 1);
    }

    private static void mergeSortHelper(StatementEntry[] arr, StatementEntry[] buffer, int left, int right) {
        if (left >= right) {
            return;
        }
        int mid = left + (right - left) / 2;
        mergeSortHelper(arr, buffer, left, mid);
        mergeSortHelper(arr, buffer, mid + 1, right);
        merge(arr, buffer, left, mid, right);
    }

    private static void merge(StatementEntry[] arr, StatementEntry[] buffer, int left, int mid, int right) {
        int i = left;
        int j = mid + 1;
        int k = left;

        while (i <= mid && j <= right) {
            if (arr[i].postedAt.compareTo(arr[j].postedAt) <= 0) {
                buffer[k++] = arr[i++];
            } else {
                buffer[k++] = arr[j++];
            }
        }
        while (i <= mid) {
            buffer[k++] = arr[i++];
        }
        while (j <= right) {
            buffer[k++] = arr[j++];
        }
        for (int idx = left; idx <= right; idx++) {
            arr[idx] = buffer[idx];
        }
    }

    // Selection Sort shown ONLY for contrast: swapping across long distances breaks stability.
    public static void selectionSortUnstable(StatementEntry[] arr) {
        if (arr == null || arr.length <= 1) {
            return;
        }
        for (int i = 0; i < arr.length - 1; i++) {
            int minIdx = i;
            for (int j = i + 1; j < arr.length; j++) {
                if (arr[j].postedAt.compareTo(arr[minIdx].postedAt) < 0) {
                    minIdx = j;
                }
            }
            if (minIdx != i) {
                StatementEntry temp = arr[i];
                arr[i] = arr[minIdx];
                arr[minIdx] = temp;
            }
        }
    }

    private static boolean preservesRelativeOrderOnTies(StatementEntry[] sorted) {
        for (int i = 1; i < sorted.length; i++) {
            if (sorted[i - 1].postedAt.equals(sorted[i].postedAt)
                    && sorted[i - 1].ledgerOrder > sorted[i].ledgerOrder) {
                return false;
            }
        }
        return true;
    }

    private static void printStatement(String title, StatementEntry[] entries) {
        System.out.println();
        System.out.println(title);
        for (StatementEntry e : entries) {
            System.out.println("  " + e);
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Q07: Statement Sort & Stability Demonstration ===");

        // Notice two transactions share 10:00:00 (#1 Salary Credit and #2 Bank Fee / Overdraft)
        // and two share 09:30:00 (#3 Coffee Shop and #4 Coffee Tip).
        // If an unstable sort puts #2 before #1 or #4 before #3, the running balance or audit order flips!
        StatementEntry[] statement = {
            new StatementEntry(1, "TXN101", "2026-12-14 10:00:00", "ATM Withdrawal A", "-500.00"),
            new StatementEntry(2, "TXN102", "2026-12-14 10:00:00", "ATM Fee Charge", "-20.00"),
            new StatementEntry(3, "TXN103", "2026-12-14 09:30:00", "CityCafe Purchase", "-150.00"),
            new StatementEntry(4, "TXN104", "2026-12-14 09:30:00", "CityCafe Tip", "-25.00"),
            new StatementEntry(5, "TXN105", "2026-12-14 08:15:00", "Salary Credit", "+50000.00"),
            new StatementEntry(6, "TXN106", "2026-12-14 11:45:00", "MetroFuel", "-1200.00")
        };

        StatementEntry[] forInsertion = Arrays.copyOf(statement, statement.length);
        StatementEntry[] forMerge = Arrays.copyOf(statement, statement.length);
        StatementEntry[] forSelection = Arrays.copyOf(statement, statement.length);

        insertionSortByDate(forInsertion);
        mergeSortByDate(forMerge);
        selectionSortUnstable(forSelection);

        printStatement("Original Statement (unordered by date, ledger order #1..#6):", statement);
        printStatement("After Insertion Sort (STABLE):", forInsertion);
        printStatement("After Merge Sort (STABLE):", forMerge);
        printStatement("After Selection Sort (UNSTABLE contrast):", forSelection);

        System.out.println();
        System.out.println("Stability Check (relative order preserved for equal timestamps?):");
        System.out.println("  Insertion Sort : " + preservesRelativeOrderOnTies(forInsertion));
        System.out.println("  Merge Sort     : " + preservesRelativeOrderOnTies(forMerge));
        System.out.println("  Selection Sort : " + preservesRelativeOrderOnTies(forSelection));

        System.out.println();
        System.out.println("Why Stability Matters in Banking:");
        System.out.println("  When two entries share the exact same timestamp (e.g. TXN101 withdrawal #1");
        System.out.println("  and TXN102 fee #2 at 10:00:00), a stable sort guarantees the fee stays AFTER");
        System.out.println("  the withdrawal. An unstable sort (like Selection Sort above) swapped #1 and #2,");
        System.out.println("  which corrupts statement audit order and step-by-step running balances.");

        // Edge-case validation
        StatementEntry[] empty = new StatementEntry[0];
        insertionSortByDate(empty);
        mergeSortByDate(empty);
        System.out.println();
        System.out.println("Edge-Case Validation: empty statement sorted safely (len=" + empty.length + ").");
    }
}
