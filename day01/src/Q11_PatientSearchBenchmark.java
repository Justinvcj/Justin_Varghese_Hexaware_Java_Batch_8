import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Day 1 - Set 3, Task 1 (Q11):
 * Loads 20,000 hospital patient records keyed by patientId from patients.csv,
 * implements Linear Search and Binary Search, measures total and per-lookup
 * time for 1,000 look-ups, and explains the observed difference.
 */
public class Q11_PatientSearchBenchmark {

    static class Patient {
        final String patientId;
        final String name;
        final int urgency;
        final int arrivalMinute;
        final String slot;

        Patient(String patientId, String name, int urgency, int arrivalMinute, String slot) {
            this.patientId = patientId;
            this.name = name;
            this.urgency = urgency;
            this.arrivalMinute = arrivalMinute;
            this.slot = slot;
        }

        @Override
        public String toString() {
            return patientId + " | " + name + " | urgency=" + urgency + " | slot=" + slot;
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

    public static SearchResult linearSearch(Patient[] patients, String targetId) {
        if (patients == null || targetId == null || targetId.trim().isEmpty()) {
            return new SearchResult(-1, 0);
        }
        String key = targetId.trim();
        int cmp = 0;
        for (int i = 0; i < patients.length; i++) {
            cmp++;
            if (patients[i].patientId.equals(key)) {
                return new SearchResult(i, cmp);
            }
        }
        return new SearchResult(-1, cmp);
    }

    public static SearchResult binarySearch(Patient[] patients, String targetId) {
        if (patients == null || targetId == null || targetId.trim().isEmpty()) {
            return new SearchResult(-1, 0);
        }
        String key = targetId.trim();
        int low = 0;
        int high = patients.length - 1;
        int cmp = 0;

        while (low <= high) {
            int mid = low + (high - low) / 2;
            cmp++;
            int diff = patients[mid].patientId.compareTo(key);
            if (diff == 0) {
                return new SearchResult(mid, cmp);
            } else if (diff < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return new SearchResult(-1, cmp);
    }

    private static boolean isSortedById(Patient[] patients) {
        for (int i = 1; i < patients.length; i++) {
            if (patients[i - 1].patientId.compareTo(patients[i].patientId) > 0) {
                return false;
            }
        }
        return true;
    }

    private static Path resolvePatientsPath(String[] args) {
        if (args.length > 0) {
            return Path.of(args[0]);
        }
        Path p1 = Path.of("data", "patients.csv");
        if (Files.exists(p1)) {
            return p1;
        }
        return Path.of("day01", "data", "patients.csv");
    }

    private static Patient[] loadPatients(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("patients.csv not found at: " + path.toAbsolutePath());
        }
        List<Patient> list = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(path.toFile()))) {
            br.readLine(); // skip header
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length != 5) {
                    continue;
                }
                try {
                    list.add(new Patient(
                            parts[0].trim(),
                            parts[1].trim(),
                            Integer.parseInt(parts[2].trim()),
                            Integer.parseInt(parts[3].trim()),
                            parts[4].trim()));
                } catch (NumberFormatException ignored) {
                    // Skip malformed row safely
                }
            }
        }
        return list.toArray(new Patient[0]);
    }

    public static void main(String[] args) {
        Path csvPath = resolvePatientsPath(args);
        Patient[] patients;
        try {
            patients = loadPatients(csvPath);
        } catch (IOException e) {
            System.out.println("Error loading file: " + e.getMessage());
            return;
        }

        System.out.println("=== Q11: Hospital Patient Search Benchmark ===");
        System.out.println("Loaded file  : " + csvPath.normalize());
        System.out.println("Record count : " + patients.length);

        if (patients.length == 0 || !isSortedById(patients)) {
            System.out.println("Patient roster must be non-empty and sorted by patientId.");
            return;
        }

        // Fixed 1,000 queries: 900 existing random IDs + 100 missing IDs
        int lookupCount = 1000;
        String[] queries = new String[lookupCount];
        Random rng = new Random(77L);
        for (int i = 0; i < 900; i++) {
            queries[i] = patients[rng.nextInt(patients.length)].patientId;
        }
        for (int i = 900; i < lookupCount; i++) {
            queries[i] = String.format("PAT9%04d", i);
        }

        // Short JIT warm-up
        for (int i = 0; i < 150; i++) {
            linearSearch(patients, queries[i]);
            binarySearch(patients, queries[i]);
        }

        long linCmp = 0;
        int linHits = 0;
        long linStart = System.nanoTime();
        for (String q : queries) {
            SearchResult res = linearSearch(patients, q);
            linCmp += res.comparisons;
            if (res.index >= 0) {
                linHits++;
            }
        }
        long linNs = System.nanoTime() - linStart;

        long binCmp = 0;
        int binHits = 0;
        long binStart = System.nanoTime();
        for (String q : queries) {
            SearchResult res = binarySearch(patients, q);
            binCmp += res.comparisons;
            if (res.index >= 0) {
                binHits++;
            }
        }
        long binNs = System.nanoTime() - binStart;

        System.out.println();
        System.out.println("1,000 Look-ups (900 found + 100 missing) on " + patients.length + " patients:");
        System.out.printf("  Linear Search : %.3f ms total | %.2f us/lookup | avg %.1f cmp | hits=%d%n",
                linNs / 1_000_000.0, linNs / 1_000.0 / lookupCount, (double) linCmp / lookupCount, linHits);
        System.out.printf("  Binary Search : %.3f ms total | %.2f us/lookup | avg %.1f cmp | hits=%d%n",
                binNs / 1_000_000.0, binNs / 1_000.0 / lookupCount, (double) binCmp / lookupCount, binHits);
        System.out.printf("  Speedup       : %.1fx faster (%.1fx fewer comparisons)%n",
                binNs > 0 ? (double) linNs / binNs : 0.0,
                binCmp > 0 ? (double) linCmp / binCmp : 0.0);

        SearchResult sample = binarySearch(patients, "PAT12345");
        System.out.println();
        System.out.println("Sample Lookup (PAT12345): "
                + (sample.index >= 0 ? patients[sample.index] : "Not found")
                + " [" + sample.comparisons + " binary comparisons]");

        System.out.println();
        System.out.println("Explanation: Linear search takes O(n) per lookup (~11,000 checks average with 10% misses),");
        System.out.println("so 1,000 lookups do ~11 million comparisons. Binary search takes O(log n) (<= 15 checks),");
        System.out.println("so 1,000 lookups do ~14,000 comparisons total. Trade-off: data must stay sorted by patientId.");

        // Edge-case validation
        System.out.println();
        System.out.println("Edge-Case Validation: blank ID -> index=" + binarySearch(patients, "  ").index);
    }
}
