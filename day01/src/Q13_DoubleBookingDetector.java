import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Day 1 - Set 3, Task 3 (Q13):
 * Detects double-booked hospital slots (same patientId and slot) using a HashMap
 * keyed by "patientId|slot", and compares its cost against a brute-force list scan.
 */
public class Q13_DoubleBookingDetector {

    static class Appointment {
        final String bookingId;
        final String patientId;
        final String name;
        final String slot;

        Appointment(String bookingId, String patientId, String name, String slot) {
            this.bookingId = bookingId;
            this.patientId = patientId;
            this.name = name;
            this.slot = slot;
        }
    }

    static class Conflict {
        final Appointment existing;
        final Appointment duplicate;

        Conflict(Appointment existing, Appointment duplicate) {
            this.existing = existing;
            this.duplicate = duplicate;
        }
    }

    // O(n) average time, O(n) space: each booking checks its composite key in O(1) average time.
    public static List<Conflict> detectWithHashMap(List<Appointment> appointments) {
        List<Conflict> conflicts = new ArrayList<>();
        if (appointments == null || appointments.isEmpty()) {
            return conflicts;
        }
        Map<String, Appointment> bookedSlots = new HashMap<>();

        for (Appointment appt : appointments) {
            String key = appt.patientId + "|" + appt.slot;
            Appointment first = bookedSlots.get(key);
            if (first != null) {
                conflicts.add(new Conflict(first, appt));
            } else {
                bookedSlots.put(key, appt);
            }
        }
        return conflicts;
    }

    // Brute-force list scan shown only to measure its O(n^2) comparison count empirically.
    public static long countListScanComparisons(List<Appointment> appointments) {
        long comparisons = 0;
        for (int i = 0; i < appointments.size(); i++) {
            Appointment cur = appointments.get(i);
            for (int j = 0; j < i; j++) {
                comparisons++;
                Appointment prev = appointments.get(j);
                if (prev.patientId.equals(cur.patientId) && prev.slot.equals(cur.slot)) {
                    break;
                }
            }
        }
        return comparisons;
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

    private static List<Appointment> loadAppointments(Path path) throws IOException {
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
                list.add(new Appointment(
                        parts[0].trim(),
                        parts[1].trim(),
                        parts[2].trim(),
                        parts[5].trim()));
            }
        }
        return list;
    }

    public static void main(String[] args) {
        Path csvPath = resolveAppointmentsPath(args);
        List<Appointment> appointments;
        try {
            appointments = loadAppointments(csvPath);
        } catch (IOException e) {
            System.out.println("Error loading file: " + e.getMessage());
            return;
        }

        System.out.println("=== Q13: Hospital Double-Booking Detector ===");
        System.out.println("Loaded bookings: " + appointments.size());

        long hStart = System.nanoTime();
        List<Conflict> conflicts = detectWithHashMap(appointments);
        long hNs = System.nanoTime() - hStart;

        System.out.println();
        System.out.printf("HashMap found %d double-booking(s) in %.3f ms:%n",
                conflicts.size(), hNs / 1_000_000.0);
        for (Conflict c : conflicts) {
            System.out.printf("  %s & %s | %s (%s) | slot=%s%n",
                    c.existing.bookingId, c.duplicate.bookingId,
                    c.existing.patientId, c.existing.name, c.existing.slot);
        }

        // Compare against brute-force list scan (run on first 5,000 rows and extrapolate cleanly)
        int sampleSize = Math.min(5000, appointments.size());
        List<Appointment> sample = appointments.subList(0, sampleSize);
        long scanStart = System.nanoTime();
        long sampleCmp = countListScanComparisons(sample);
        long scanNs = System.nanoTime() - scanStart;

        long n = appointments.size();
        long fullTheoreticalComparisons = n * (n - 1) / 2;
        System.out.println();
        System.out.println("Why a List Scan Is Unacceptable at This Volume:");
        System.out.printf("  On just %d rows, list scan took %.3f ms and %d comparisons.%n",
                sampleSize, scanNs / 1_000_000.0, sampleCmp);
        System.out.printf("  On all %d rows, worst-case list scan needs %,d comparisons - O(n^2).%n",
                n, fullTheoreticalComparisons);
        System.out.printf("  HashMap needs ~%,d key lookups - O(n) average time, O(n) space.%n", n);
        System.out.println("  At live booking desks (checking every new booking), HashMap checks conflicts in O(1)");
        System.out.println("  instead of re-scanning the entire roster.");

        // Edge-case validation
        System.out.println();
        System.out.println("Edge-Case Validation: null input -> " + detectWithHashMap(null).size() + " conflicts");
    }
}
