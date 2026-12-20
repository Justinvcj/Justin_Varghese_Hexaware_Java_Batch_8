import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

/**
 * Generates deterministic synthetic CSV datasets for Day 1 assignments.
 * Using a fixed Random seed ensures benchmarks and duplicate counts are
 * identical every time the generator runs.
 */
public class GenerateData {
    private static final DateTimeFormatter TS_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void main(String[] args) throws IOException {
        Path dataDir = resolveDataDir();
        Files.createDirectories(dataDir);

        generateOrders(dataDir.resolve("orders.csv"), 50_000);
        generateTransactions(dataDir.resolve("transactions.csv"), 100_000);
        generatePatientsAndAppointments(
                dataDir.resolve("patients.csv"),
                dataDir.resolve("appointments.csv"),
                20_000);

        System.out.println("Datasets generated in: " + dataDir.toAbsolutePath());
    }

    private static Path resolveDataDir() {
        Path cwd = Path.of("").toAbsolutePath();
        if (cwd.getFileName().toString().equalsIgnoreCase("data")) {
            return cwd;
        }
        if (cwd.getFileName().toString().equalsIgnoreCase("day01")) {
            return cwd.resolve("data");
        }
        return cwd.resolve("day01").resolve("data");
    }

    // 50,000 retail orders sorted by orderId (ORD000001..ORD050000) with
    // deliberate duplicate submissions (same customerId + amount within 60s),
    // including a cross-minute-boundary duplicate to test rolling windows.
    private static void generateOrders(Path path, int count) throws IOException {
        Random rng = new Random(101L);
        LocalDateTime base = LocalDateTime.of(2026, 12, 14, 9, 0, 0);

        try (BufferedWriter w = new BufferedWriter(new FileWriter(path.toFile()))) {
            w.write("orderId,customerId,amount,createdAt");
            w.newLine();

            for (int i = 1; i <= count; i++) {
                String orderId = String.format("ORD%06d", i);
                String customerId = String.format("CUST%04d", 1 + rng.nextInt(4000));
                int amountCents = 10000 + rng.nextInt(490001); // 100.00 to 5000.00
                String amountStr = formatMoney(amountCents);
                LocalDateTime ts = base.plusSeconds(i * 1L);

                // Inject deliberate duplicates at known IDs
                if (i == 501) {
                    // Exact same minute duplicate of order 500
                    customerId = "CUST9001";
                    amountCents = 149950;
                    amountStr = formatMoney(amountCents);
                    ts = base.plusSeconds(500);
                } else if (i == 500) {
                    customerId = "CUST9001";
                    amountCents = 149950;
                    amountStr = formatMoney(amountCents);
                    ts = base.plusSeconds(480); // 20s before order 501
                } else if (i == 1200) {
                    // Cross-minute boundary: 09:20:50
                    customerId = "CUST9002";
                    amountCents = 259900;
                    amountStr = formatMoney(amountCents);
                    ts = LocalDateTime.of(2026, 12, 14, 9, 20, 50);
                } else if (i == 1201) {
                    // 09:21:15 (only 25s later, different clock minute!)
                    customerId = "CUST9002";
                    amountCents = 259900;
                    amountStr = formatMoney(amountCents);
                    ts = LocalDateTime.of(2026, 12, 14, 9, 21, 15);
                } else if (i == 25000) {
                    customerId = "CUST9003";
                    amountCents = 89900;
                    amountStr = formatMoney(amountCents);
                    ts = LocalDateTime.of(2026, 12, 14, 15, 56, 10);
                } else if (i == 25001) {
                    customerId = "CUST9003";
                    amountCents = 89900;
                    amountStr = formatMoney(amountCents);
                    ts = LocalDateTime.of(2026, 12, 14, 15, 56, 55);
                } else if (i == 40000) {
                    // Legitimate repeat > 60s later (should NOT be flagged)
                    customerId = "CUST9004";
                    amountCents = 50000;
                    amountStr = formatMoney(amountCents);
                    ts = LocalDateTime.of(2026, 12, 14, 18, 0, 0);
                } else if (i == 40001) {
                    customerId = "CUST9004";
                    amountCents = 50000;
                    amountStr = formatMoney(amountCents);
                    ts = LocalDateTime.of(2026, 12, 14, 18, 2, 0);
                } else if (i == 10000) {
                    // Same customer, same time, different amount (should NOT be flagged)
                    customerId = "CUST9005";
                    amountCents = 30000;
                    amountStr = formatMoney(amountCents);
                    ts = LocalDateTime.of(2026, 12, 14, 12, 0, 10);
                } else if (i == 10001) {
                    customerId = "CUST9005";
                    amountCents = 35000;
                    amountStr = formatMoney(amountCents);
                    ts = LocalDateTime.of(2026, 12, 14, 12, 0, 20);
                }

                w.write(orderId + "," + customerId + "," + amountStr + "," + ts.format(TS_FORMAT));
                w.newLine();
            }
        }
        System.out.println("Wrote orders.csv with " + count + " records.");
    }

    // 100,000 retail bank card transactions sorted by txnId (TXN000001..TXN100000)
    // with deliberate duplicate postings within 60s and equal-timestamp pairs.
    private static void generateTransactions(Path path, int count) throws IOException {
        Random rng = new Random(202L);
        String[] merchants = {
            "FreshMart", "MetroFuel", "CloudHost", "CityCafe",
            "TechStore", "SkyTravel", "MediPlus", "BookBarn"
        };
        LocalDateTime base = LocalDateTime.of(2026, 12, 14, 0, 0, 0);

        try (BufferedWriter w = new BufferedWriter(new FileWriter(path.toFile()))) {
            w.write("txnId,accountId,amount,merchant,postedAt");
            w.newLine();

            for (int i = 1; i <= count; i++) {
                String txnId = String.format("TXN%06d", i);
                String accountId = String.format("ACC%05d", 1 + rng.nextInt(15000));
                int amountCents = 500 + rng.nextInt(250000); // 5.00 to 2505.00
                String merchant = merchants[rng.nextInt(merchants.length)];
                // Multiple txns share timestamps because 100,000 fit into 86,400 seconds
                LocalDateTime ts = base.plusSeconds(rng.nextInt(86400));

                if (i == 1000) {
                    accountId = "ACC99001";
                    amountCents = 42500;
                    merchant = "FreshMart";
                    ts = LocalDateTime.of(2026, 12, 14, 10, 15, 40);
                } else if (i == 1001) {
                    // Cross-minute duplicate (30 seconds later)
                    accountId = "ACC99001";
                    amountCents = 42500;
                    merchant = "FreshMart";
                    ts = LocalDateTime.of(2026, 12, 14, 10, 16, 10);
                } else if (i == 50000) {
                    accountId = "ACC99002";
                    amountCents = 129900;
                    merchant = "TechStore";
                    ts = LocalDateTime.of(2026, 12, 14, 14, 30, 0);
                } else if (i == 50001) {
                    // Exact same timestamp duplicate
                    accountId = "ACC99002";
                    amountCents = 129900;
                    merchant = "TechStore";
                    ts = LocalDateTime.of(2026, 12, 14, 14, 30, 0);
                } else if (i == 75000) {
                    // Exactly 60 seconds apart (inclusive boundary: flagged)
                    accountId = "ACC99003";
                    amountCents = 7500;
                    merchant = "CityCafe";
                    ts = LocalDateTime.of(2026, 12, 14, 17, 5, 0);
                } else if (i == 75001) {
                    accountId = "ACC99003";
                    amountCents = 7500;
                    merchant = "CityCafe";
                    ts = LocalDateTime.of(2026, 12, 14, 17, 6, 0);
                } else if (i == 88888) {
                    // 61 seconds apart (NOT duplicate)
                    accountId = "ACC99004";
                    amountCents = 7500;
                    merchant = "CityCafe";
                    ts = LocalDateTime.of(2026, 12, 14, 18, 0, 0);
                } else if (i == 88889) {
                    accountId = "ACC99004";
                    amountCents = 7500;
                    merchant = "CityCafe";
                    ts = LocalDateTime.of(2026, 12, 14, 18, 1, 1);
                } else if (i == 12345) {
                    // Known minimum and maximum for easy verification
                    amountCents = 100; // 1.00
                } else if (i == 98765) {
                    amountCents = 999999; // 9999.99
                }

                w.write(txnId + "," + accountId + "," + formatMoney(amountCents)
                        + "," + merchant + "," + ts.format(TS_FORMAT));
                w.newLine();
            }
        }
        System.out.println("Wrote transactions.csv with " + count + " records.");
    }

    // 20,000 unique sorted hospital patient records (patients.csv) and
    // 20,003 appointments (appointments.csv) including 3 guaranteed double-bookings.
    private static void generatePatientsAndAppointments(
            Path patientsPath, Path appointmentsPath, int count) throws IOException {
        Random rng = new Random(303L);
        String[] firstNames = {
            "Aarav", "Diya", "Rohan", "Meera", "Kabir",
            "Ananya", "Vikram", "Priya", "Siddharth", "Neha"
        };
        String[] lastNames = {
            "Sharma", "Nair", "Patel", "Reddy", "Iyer",
            "Gupta", "Menon", "Verma", "Joshi", "Rao"
        };
        String[] slots = {
            "09:00", "09:30", "10:00", "10:30", "11:00", "11:30",
            "12:00", "14:00", "14:30", "15:00", "15:30", "16:00"
        };

        String[] dupLines = new String[3];
        int dupIdx = 0;

        try (BufferedWriter pw = new BufferedWriter(new FileWriter(patientsPath.toFile()));
             BufferedWriter aw = new BufferedWriter(new FileWriter(appointmentsPath.toFile()))) {
            pw.write("patientId,name,urgency,arrivalMinute,slot");
            pw.newLine();
            aw.write("bookingId,patientId,name,urgency,arrivalMinute,slot");
            aw.newLine();

            for (int i = 1; i <= count; i++) {
                String patientId = String.format("PAT%05d", i);
                String name = firstNames[rng.nextInt(firstNames.length)]
                        + " " + lastNames[rng.nextInt(lastNames.length)];
                int urgency = 1 + rng.nextInt(4); // 1=Critical, 2=High, 3=Medium, 4=Low
                int arrivalMinute = rng.nextInt(480); // minutes since 08:00
                String slot = slots[rng.nextInt(slots.length)];

                pw.write(patientId + "," + name + "," + urgency + "," + arrivalMinute + "," + slot);
                pw.newLine();

                String bookingId = String.format("APT%05d", i);
                aw.write(bookingId + "," + patientId + "," + name + "," + urgency
                        + "," + arrivalMinute + "," + slot);
                aw.newLine();

                // Save exact patient + slot details to create real double-bookings later
                if (i == 105 || i == 5432 || i == 19999) {
                    String extraBookingId = String.format("APT%05d", count + dupIdx + 1);
                    dupLines[dupIdx] = extraBookingId + "," + patientId + "," + name
                            + "," + urgency + "," + (arrivalMinute + 5) + "," + slot;
                    dupIdx++;
                }
            }

            for (String line : dupLines) {
                aw.write(line);
                aw.newLine();
            }
        }
        System.out.println("Wrote patients.csv with " + count + " unique sorted patient records.");
        System.out.println("Wrote appointments.csv with " + (count + 3)
                + " rows (includes 3 guaranteed double-bookings).");
    }

    private static String formatMoney(int cents) {
        return String.format("%d.%02d", cents / 100, cents % 100);
    }
}
