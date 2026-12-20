import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Day 1 - Set 1, Task 3 (Q3):
 * Detects duplicate retail orders (same customerId and amount within the same minute)
 * using hash-based structures. Demonstrates BOTH:
 *   1. Same clock-minute bucket (O(1) HashSet key: customerId|amountCents|yyyy-MM-dd HH:mm)
 *   2. Rolling 60-second window (HashMap<customerId|amountCents, List<epochSec>>)
 *      which also catches cross-minute boundary duplicates such as 09:20:50 and 09:21:15.
 */
public class Q03_DuplicateOrderDetector {

    private static final DateTimeFormatter TS_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    static class Order {
        final String orderId;
        final String customerId;
        final long amountCents;
        final String createdAt;
        final long epochSeconds;

        Order(String orderId, String customerId, long amountCents, String createdAt, long epochSeconds) {
            this.orderId = orderId;
            this.customerId = customerId;
            this.amountCents = amountCents;
            this.createdAt = createdAt;
            this.epochSeconds = epochSeconds;
        }

        String formattedAmount() {
            return String.format("%d.%02d", amountCents / 100, amountCents % 100);
        }
    }

    static class DuplicatePair {
        final Order original;
        final Order duplicate;
        final long gapSeconds;

        DuplicatePair(Order original, Order duplicate, long gapSeconds) {
            this.original = original;
            this.duplicate = duplicate;
            this.gapSeconds = gapSeconds;
        }
    }

    // Approach A: Fixed clock-minute bucket.
    // Fast O(1) lookup, but misses duplicates straddling a minute mark (09:20:50 vs 09:21:15).
    public static List<DuplicatePair> detectByClockMinuteBucket(List<Order> orders) {
        List<DuplicatePair> duplicates = new ArrayList<>();
        if (orders == null || orders.isEmpty()) {
            return duplicates;
        }
        Map<String, Order> seenByMinute = new HashMap<>();
        for (Order order : orders) {
            // yyyy-MM-dd HH:mm is the first 16 characters of yyyy-MM-dd HH:mm:ss
            String minuteBucket = order.createdAt.substring(0, 16);
            String key = order.customerId + "|" + order.amountCents + "|" + minuteBucket;
            Order previous = seenByMinute.get(key);
            if (previous != null) {
                long gap = Math.abs(order.epochSeconds - previous.epochSeconds);
                duplicates.add(new DuplicatePair(previous, order, gap));
            } else {
                seenByMinute.put(key, order);
            }
        }
        return duplicates;
    }

    // Approach B: Rolling 60-second window (strictly within <= 60 seconds, handles unsorted input too).
    // Time: O(n) average when each (customerId, amount) occurs rarely. Space: O(n).
    public static List<DuplicatePair> detectByRollingWindow(List<Order> orders, long windowSeconds) {
        List<DuplicatePair> duplicates = new ArrayList<>();
        if (orders == null || orders.isEmpty() || windowSeconds < 0) {
            return duplicates;
        }
        Map<String, List<Order>> historyByCustomerAmount = new HashMap<>();

        for (Order order : orders) {
            String key = order.customerId + "|" + order.amountCents;
            List<Order> previousList = historyByCustomerAmount.get(key);
            if (previousList == null) {
                previousList = new ArrayList<>();
                previousList.add(order);
                historyByCustomerAmount.put(key, previousList);
                continue;
            }
            // Match against the earliest conflicting order still inside the rolling window
            for (Order prev : previousList) {
                long gap = Math.abs(order.epochSeconds - prev.epochSeconds);
                if (gap <= windowSeconds) {
                    duplicates.add(new DuplicatePair(prev, order, gap));
                    break;
                }
            }
            previousList.add(order);
        }
        return duplicates;
    }

    // Minimal HashSet presence-only check (useful when you only need a yes/no flag).
    public static int countClockMinuteDuplicateFlags(List<Order> orders) {
        Set<String> seen = new HashSet<>();
        int count = 0;
        for (Order order : orders) {
            String key = order.customerId + "|" + order.amountCents + "|" + order.createdAt.substring(0, 16);
            if (!seen.add(key)) {
                count++;
            }
        }
        return count;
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

    private static List<Order> loadOrders(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("orders.csv not found at: " + path.toAbsolutePath());
        }
        List<Order> orders = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(path.toFile()))) {
            br.readLine(); // skip header
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length != 4) {
                    continue;
                }
                try {
                    long cents = parseAmountToCents(parts[2]);
                    String tsText = parts[3].trim();
                    LocalDateTime ldt = LocalDateTime.parse(tsText, TS_FORMAT);
                    orders.add(new Order(
                            parts[0].trim(),
                            parts[1].trim(),
                            cents,
                            tsText,
                            ldt.toEpochSecond(ZoneOffset.UTC)));
                } catch (NumberFormatException | DateTimeParseException ignored) {
                    // Skip malformed records safely
                }
            }
        }
        return orders;
    }

    private static void printPairs(String title, List<DuplicatePair> pairs) {
        System.out.println(title + " (" + pairs.size() + " duplicate(s) found):");
        for (DuplicatePair p : pairs) {
            System.out.printf("  %s & %s | %s | %s | %s vs %s | gap=%ds%n",
                    p.original.orderId, p.duplicate.orderId,
                    p.original.customerId, p.original.formattedAmount(),
                    p.original.createdAt, p.duplicate.createdAt, p.gapSeconds);
        }
    }

    public static void main(String[] args) {
        Path csvPath = resolveOrdersPath(args);
        List<Order> orders;
        try {
            orders = loadOrders(csvPath);
        } catch (IOException e) {
            System.out.println("Error loading file: " + e.getMessage());
            return;
        }

        System.out.println("=== Q03: Duplicate Order Detector ===");
        System.out.println("Loaded orders: " + orders.size());

        long t1 = System.nanoTime();
        List<DuplicatePair> bucketDups = detectByClockMinuteBucket(orders);
        long bucketNs = System.nanoTime() - t1;

        long t2 = System.nanoTime();
        List<DuplicatePair> rollingDups = detectByRollingWindow(orders, 60);
        long rollingNs = System.nanoTime() - t2;

        System.out.println();
        printPairs("Approach A - Same Clock-Minute Bucket (HashMap)", bucketDups);
        System.out.printf("  HashSet flag count: %d | Time: %.3f ms%n",
                countClockMinuteDuplicateFlags(orders), bucketNs / 1_000_000.0);

        System.out.println();
        printPairs("Approach B - Rolling 60-Second Window (HashMap)", rollingDups);
        System.out.printf("  Time: %.3f ms%n", rollingNs / 1_000_000.0);

        System.out.println();
        System.out.println("Notice: CUST9002 (ORD001200 at 09:20:50 vs ORD001201 at 09:21:15, gap=25s)");
        System.out.println("is MISSED by clock-minute bucketing but CAUGHT by the rolling 60-second window.");
        System.out.println("CUST9004 (gap=120s) and CUST9005 (different amount) are properly NOT flagged.");

        System.out.println();
        System.out.println("Complexity (n = number of orders):");
        System.out.println("  Time  : O(n) average (vs O(n^2) brute-force pairwise comparison)");
        System.out.println("  Space : O(n) to store seen keys/orders in the hash table");

        // Edge-case validation
        System.out.println();
        System.out.println("Edge-Case Validation: empty list duplicates = "
                + detectByRollingWindow(new ArrayList<Order>(), 60).size());
    }
}
