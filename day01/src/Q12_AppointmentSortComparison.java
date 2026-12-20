import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Day 1 - Set 3, Task 2 (Q12):
 * Sorts the hospital's day appointments by urgency level (1=Critical .. 4=Low),
 * then by arrivalMinute (ascending), using:
 *   1. Selection Sort - O(n^2) comparisons, at most n - 1 swaps
 *   2. Quick Sort     - O(n log n) average (Hoare partition + median-of-three pivot)
 * Prints a Selection Sort pass-by-pass trace on a small sample and compares
 * swap counts and runtime on the full appointments.csv dataset.
 */
public class Q12_AppointmentSortComparison {

    static class Appointment {
        final String bookingId;
        final String patientId;
        final int urgency;        // 1=Critical, 2=High, 3=Medium, 4=Low
        final int arrivalMinute;  // Minutes since 08:00
        final String slot;

        Appointment(String bookingId, String patientId, int urgency, int arrivalMinute, String slot) {
            this.bookingId = bookingId;
            this.patientId = patientId;
            this.urgency = urgency;
            this.arrivalMinute = arrivalMinute;
            this.slot = slot;
        }

        String shortLabel() {
            return bookingId + "(u" + urgency + ",t" + arrivalMinute + ")";
        }
    }

    static class SortStats {
        long comparisons;
        long swaps;
        long elapsedNs;
    }

    // Primary sort key: urgency ascending; secondary tie-breaker: arrivalMinute ascending.
    private static int compareAppointments(Appointment a, Appointment b) {
        if (a.urgency != b.urgency) {
            return Integer.compare(a.urgency, b.urgency);
        }
        return Integer.compare(a.arrivalMinute, b.arrivalMinute);
    }

    // Selection Sort scans the unsorted tail for the smallest item and swaps ONCE per pass.
    public static SortStats selectionSort(Appointment[] arr, boolean printTrace) {
        SortStats stats = new SortStats();
        if (arr == null || arr.length <= 1) {
            return stats;
        }
        long start = System.nanoTime();
        int n = arr.length;

        for (int i = 0; i < n - 1; i++) {
            int minIdx = i;
            for (int j = i + 1; j < n; j++) {
                stats.comparisons++;
                if (compareAppointments(arr[j], arr[minIdx]) < 0) {
                    minIdx = j;
                }
            }
            if (minIdx != i) {
                Appointment temp = arr[i];
                arr[i] = arr[minIdx];
                arr[minIdx] = temp;
                stats.swaps++;
            }
            if (printTrace) {
                System.out.println("  Pass " + (i + 1) + " (min picked into idx " + i + "): " + formatArray(arr));
            }
        }
        stats.elapsedNs = System.nanoTime() - start;
        return stats;
    }

    // Quick Sort using Hoare partition and median-of-three pivot.
    // Hoare handles many duplicate urgency levels smoothly without degrading to O(n^2).
    public static SortStats quickSort(Appointment[] arr) {
        SortStats stats = new SortStats();
        if (arr == null || arr.length <= 1) {
            return stats;
        }
        long start = System.nanoTime();
        quickSortRange(arr, 0, arr.length - 1, stats);
        stats.elapsedNs = System.nanoTime() - start;
        return stats;
    }

    private static void quickSortRange(Appointment[] arr, int low, int high, SortStats stats) {
        if (low >= high) {
            return;
        }
        int split = hoarePartition(arr, low, high, stats);
        quickSortRange(arr, low, split, stats);
        quickSortRange(arr, split + 1, high, stats);
    }

    private static int hoarePartition(Appointment[] arr, int low, int high, SortStats stats) {
        int mid = low + (high - low) / 2;
        Appointment pivot = medianOfThree(arr[low], arr[mid], arr[high]);

        int i = low - 1;
        int j = high + 1;
        while (true) {
            do {
                i++;
                stats.comparisons++;
            } while (compareAppointments(arr[i], pivot) < 0);

            do {
                j--;
                stats.comparisons++;
            } while (compareAppointments(arr[j], pivot) > 0);

            if (i >= j) {
                return j;
            }
            Appointment temp = arr[i];
            arr[i] = arr[j];
            arr[j] = temp;
            stats.swaps++;
        }
    }

    private static Appointment medianOfThree(Appointment a, Appointment b, Appointment c) {
        if (compareAppointments(a, b) < 0) {
            if (compareAppointments(b, c) < 0) {
                return b;
            }
            return compareAppointments(a, c) < 0 ? c : a;
        } else {
            if (compareAppointments(a, c) < 0) {
                return a;
            }
            return compareAppointments(b, c) < 0 ? c : b;
        }
    }

    private static boolean isSortedCorrectly(Appointment[] arr) {
        for (int i = 1; i < arr.length; i++) {
            if (compareAppointments(arr[i - 1], arr[i]) > 0) {
                return false;
            }
        }
        return true;
    }

    private static String formatArray(Appointment[] arr) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < arr.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(arr[i].shortLabel());
        }
        return sb.append("]").toString();
    }

    private static Path resolveAppointmentsPath(String[] args) {
        if (args.length > 0) {
            return Path.of(args[0]);
        }
        Path p1 = Path.of("data", "appointments.csv");
        if (Files.exists(p1)) {
            return p1;
        }
        return Path.of("day01", "data", "appointments.csv");
    }

    private static Appointment[] loadAppointments(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("appointments.csv not found at: " + path.toAbsolutePath());
        }
        List<Appointment> list = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(path.toFile()))) {
            br.readLine(); // skip header
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length != 6) {
                    continue;
                }
                try {
                    list.add(new Appointment(
                            parts[0].trim(),
                            parts[1].trim(),
                            Integer.parseInt(parts[3].trim()),
                            Integer.parseInt(parts[4].trim()),
                            parts[5].trim()));
                } catch (NumberFormatException ignored) {
                    // Skip malformed row safely
                }
            }
        }
        return list.toArray(new Appointment[0]);
    }

    public static void main(String[] args) {
        System.out.println("=== Q12: Hospital Appointment Sort (Selection Sort vs Quick Sort) ===");

        // Part A: Small 6-appointment trace of Selection Sort (typed deliverable)
        Appointment[] trace = {
            new Appointment("A1", "P1", 3, 40, "10:00"),
            new Appointment("A2", "P2", 1, 55, "09:30"),
            new Appointment("A3", "P3", 2, 15, "09:00"),
            new Appointment("A4", "P4", 1, 20, "09:00"),
            new Appointment("A5", "P5", 4, 10, "11:00"),
            new Appointment("A6", "P6", 2, 5, "09:00")
        };
        System.out.println();
        System.out.println("Part A - Selection Sort Pass-by-Pass Trace (sort key: urgency, arrivalMinute):");
        System.out.println("  Initial: " + formatArray(trace));
        selectionSort(trace, true);

        // Part B: Benchmark on full appointments.csv (20,003 rows)
        Path csvPath = resolveAppointmentsPath(args);
        Appointment[] loaded;
        try {
            loaded = loadAppointments(csvPath);
        } catch (IOException e) {
            System.out.println("Error loading file: " + e.getMessage());
            return;
        }
        if (loaded.length == 0) {
            System.out.println("No appointments loaded.");
            return;
        }

        Appointment[] forSelection = Arrays.copyOf(loaded, loaded.length);
        Appointment[] forQuick = Arrays.copyOf(loaded, loaded.length);

        SortStats selStats = selectionSort(forSelection, false);
        SortStats quickStats = quickSort(forQuick);

        System.out.println();
        System.out.println("Part B - Benchmark on " + loaded.length + " appointments:");
        System.out.printf("%-18s %-12s %-16s %-12s %-8s%n",
                "Algorithm", "Time (ms)", "Comparisons", "Swaps", "Sorted?");
        System.out.println("--------------------------------------------------------------------");
        System.out.printf("%-18s %-12.3f %-16d %-12d %-8s%n",
                "Selection Sort", selStats.elapsedNs / 1_000_000.0,
                selStats.comparisons, selStats.swaps, isSortedCorrectly(forSelection));
        System.out.printf("%-18s %-12.3f %-16d %-12d %-8s%n",
                "Quick Sort", quickStats.elapsedNs / 1_000_000.0,
                quickStats.comparisons, quickStats.swaps, isSortedCorrectly(forQuick));

        System.out.println();
        System.out.println("First 5 Appointments After Quick Sort:");
        for (int i = 0; i < Math.min(5, forQuick.length); i++) {
            System.out.println("  #" + (i + 1) + " " + forQuick[i].shortLabel()
                    + " patient=" + forQuick[i].patientId + " slot=" + forQuick[i].slot);
        }

        System.out.println();
        System.out.println("Key Takeaway (Swaps vs Time):");
        System.out.println("  Selection Sort performs FAR fewer swaps (at most n - 1 = " + (loaded.length - 1)
                + "), useful only when");
        System.out.println("  writing/moving records is very expensive (e.g. flash memory). However, its O(n^2)");
        System.out.println("  comparisons (~" + (loaded.length * (long) (loaded.length - 1) / 2)
                + ") make it dramatically slower than Quick Sort's O(n log n).");
        System.out.println("  Note: Neither standard Selection Sort nor Quick Sort is stable.");

        // Edge-case validation
        Appointment[] single = { new Appointment("A0", "P0", 1, 0, "09:00") };
        quickSort(single);
        System.out.println();
        System.out.println("Edge-Case Validation: single-item quick sort safe (sorted="
                + isSortedCorrectly(single) + ").");
    }
}
