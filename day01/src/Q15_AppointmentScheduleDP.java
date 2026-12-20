import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Day 1 - Set 3, Task 5 (Q15):
 * Uses Dynamic Programming to find the MAXIMUM NUMBER of non-overlapping
 * appointments a doctor can attend in a shift given overlapping slots with
 * different durations, and compares against Greedy strategies.
 *
 * Also includes a clearly labeled BONUS Weighted comparison (maximizing total
 * consultation MINUTES) to illustrate why DP strictly beats earliest-finish-time
 * Greedy when durations/weights are the objective.
 */
public class Q15_AppointmentScheduleDP {

    static class Slot {
        final String id;
        final int startMin; // Minutes since 00:00 (e.g. 540 = 09:00)
        final int endMin;

        Slot(String id, int startMin, int endMin) {
            if (endMin <= startMin) {
                throw new IllegalArgumentException("End time must be after start time for " + id);
            }
            this.id = id;
            this.startMin = startMin;
            this.endMin = endMin;
        }

        int duration() {
            return endMin - startMin;
        }

        String timeRange() {
            return formatTime(startMin) + "-" + formatTime(endMin) + " (" + duration() + "m)";
        }

        @Override
        public String toString() {
            return id + "[" + timeRange() + "]";
        }
    }

    static class ScheduleResult {
        final int count;
        final int totalMinutes;
        final List<Slot> chosen;

        ScheduleResult(List<Slot> chosen) {
            this.chosen = chosen;
            this.count = chosen.size();
            int sum = 0;
            for (Slot s : chosen) {
                sum += s.duration();
            }
            this.totalMinutes = sum;
        }

        @Override
        public String toString() {
            return "count=" + count + ", totalMin=" + totalMinutes + ", slots=" + chosen;
        }
    }

    static class ByEndTime implements Comparator<Slot> {
        @Override
        public int compare(Slot a, Slot b) {
            int cmp = Integer.compare(a.endMin, b.endMin);
            return cmp != 0 ? cmp : Integer.compare(a.startMin, b.startMin);
        }
    }

    static class ByStartTime implements Comparator<Slot> {
        @Override
        public int compare(Slot a, Slot b) {
            int cmp = Integer.compare(a.startMin, b.startMin);
            return cmp != 0 ? cmp : Integer.compare(a.endMin, b.endMin);
        }
    }

    static class ByShortestDuration implements Comparator<Slot> {
        @Override
        public int compare(Slot a, Slot b) {
            int cmp = Integer.compare(a.duration(), b.duration());
            return cmp != 0 ? cmp : Integer.compare(a.endMin, b.endMin);
        }
    }

    private static String formatTime(int minutes) {
        return String.format("%02d:%02d", minutes / 60, minutes % 60);
    }

    // Binary searches sorted-by-end slots for the rightmost index j < i where endMin <= startMin.
    private static int findLastCompatible(Slot[] sorted, int i) {
        int low = 0;
        int high = i - 1;
        int answer = -1;
        while (low <= high) {
            int mid = low + (high - low) / 2;
            if (sorted[mid].endMin <= sorted[i].startMin) {
                answer = mid;
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return answer;
    }

    // Generic Weighted Interval Scheduling DP:
    //   useDurationWeight = false -> each slot has weight 1 (maximizes COUNT of appointments)
    //   useDurationWeight = true  -> each slot has weight = duration (maximizes TOTAL MINUTES)
    public static ScheduleResult solveDP(Slot[] input, boolean useDurationWeight) {
        if (input == null || input.length == 0) {
            return new ScheduleResult(new ArrayList<Slot>());
        }
        Slot[] sorted = Arrays.copyOf(input, input.length);
        Arrays.sort(sorted, new ByEndTime());

        int n = sorted.length;
        int[] dp = new int[n + 1];       // dp[i] = best score using first i sorted slots
        int[] prev = new int[n];         // prev[i] = index of last non-overlapping slot before i
        boolean[] take = new boolean[n]; // records whether taking slot i beat skipping it

        for (int i = 0; i < n; i++) {
            prev[i] = findLastCompatible(sorted, i);
            int weight = useDurationWeight ? sorted[i].duration() : 1;
            int includeVal = weight + dp[prev[i] + 1];
            int skipVal = dp[i];
            if (includeVal > skipVal) {
                dp[i + 1] = includeVal;
                take[i] = true;
            } else {
                dp[i + 1] = skipVal;
                take[i] = false;
            }
        }

        // Reconstruct chosen slots from the end back to the start
        List<Slot> chosenReversed = new ArrayList<>();
        int idx = n - 1;
        while (idx >= 0) {
            if (take[idx]) {
                chosenReversed.add(sorted[idx]);
                idx = prev[idx];
            } else {
                idx--;
            }
        }
        List<Slot> chosen = new ArrayList<>();
        for (int i = chosenReversed.size() - 1; i >= 0; i--) {
            chosen.add(chosenReversed.get(i));
        }
        return new ScheduleResult(chosen);
    }

    // Runs Greedy with any ordering rule: take each slot if it starts >= last chosen slot's end.
    public static ScheduleResult solveGreedy(Slot[] input, Comparator<Slot> order) {
        if (input == null || input.length == 0) {
            return new ScheduleResult(new ArrayList<Slot>());
        }
        Slot[] sorted = Arrays.copyOf(input, input.length);
        Arrays.sort(sorted, order);

        List<Slot> chosen = new ArrayList<>();
        // Note: Earliest-start and shortest-duration must check overlap against ALL chosen slots,
        // because sorting by duration can insert a short slot in the middle of two earlier picks.
        for (Slot candidate : sorted) {
            boolean overlaps = false;
            for (Slot existing : chosen) {
                if (candidate.startMin < existing.endMin && existing.startMin < candidate.endMin) {
                    overlaps = true;
                    break;
                }
            }
            if (!overlaps) {
                chosen.add(candidate);
            }
        }
        chosen.sort(new ByStartTime());
        return new ScheduleResult(chosen);
    }

    public static void main(String[] args) {
        System.out.println("=== Q15: Doctor Appointment Scheduling - DP vs Greedy ===");

        // Carefully designed shift with overlapping slots of different durations:
        //   - A1 (09:00-12:00, 180m) blocks 3 shorter slots -> traps Greedy-Earliest-Start
        //   - A5 (10:15-10:45, 30m) sits across A2 & A3 -> traps Greedy-Shortest-Duration
        //   - A7 (11:30-14:00, 150m) has long duration -> shows BONUS Weighted DP > Earliest-Finish
        Slot[] shift = {
            new Slot("A1", 540, 720), // 09:00-12:00 (180m)
            new Slot("A2", 570, 630), // 09:30-10:30 (60m)
            new Slot("A3", 630, 690), // 10:30-11:30 (60m)
            new Slot("A4", 690, 750), // 11:30-12:30 (60m)
            new Slot("A5", 615, 645), // 10:15-10:45 (30m)
            new Slot("A6", 750, 810), // 12:30-13:30 (60m)
            new Slot("A7", 690, 840), // 11:30-14:00 (150m)
            new Slot("A8", 810, 870)  // 13:30-14:30 (60m)
        };

        System.out.println();
        System.out.println("Available Appointment Slots:");
        for (Slot s : shift) {
            System.out.println("  " + s);
        }

        System.out.println();
        System.out.println("Part A - Objective: MAXIMUM NUMBER OF APPOINTMENTS (unweighted count)");
        System.out.println("  DP (optimal)               : " + solveDP(shift, false));
        System.out.println("  Greedy (earliest finish)   : " + solveGreedy(shift, new ByEndTime()));
        System.out.println("  Greedy (earliest start)    : " + solveGreedy(shift, new ByStartTime()));
        System.out.println("  Greedy (shortest duration) : " + solveGreedy(shift, new ByShortestDuration()));

        System.out.println();
        System.out.println("Part B - BONUS Objective: MAXIMUM TOTAL CONSULTATION MINUTES (weighted)");
        Slot[] weightedShift = {
            new Slot("W1", 540, 570), // 09:00-09:30 (30m)
            new Slot("W2", 555, 690), // 09:15-11:30 (135m)
            new Slot("W3", 570, 600)  // 09:30-10:00 (30m)
        };
        System.out.println("  Slots: " + Arrays.toString(weightedShift));
        System.out.println("  Greedy (earliest finish)   : " + solveGreedy(weightedShift, new ByEndTime()));
        System.out.println("  DP (weighted optimal)      : " + solveDP(weightedShift, true));

        System.out.println();
        System.out.println("Key Insight:");
        System.out.println("  1. When maximizing COUNT (literal question), DP and Greedy-Earliest-Finish BOTH find");
        System.out.println("     the optimum (5 slots), while Earliest-Start (3) and Shortest-Duration (4) fail.");
        System.out.println("  2. When maximizing TOTAL DURATION (weighted slots), even Earliest-Finish Greedy fails");
        System.out.println("     (60m vs DP's 135m above) because it ignores how much time each slot yields.");
        System.out.println("  Complexity: DP with binary search is O(n log n) time, O(n) space.");

        // Edge-case validation
        System.out.println();
        System.out.println("Edge-Case Validation:");
        System.out.println("  Empty shift -> " + solveDP(new Slot[0], false));
        try {
            new Slot("BAD", 600, 540);
        } catch (IllegalArgumentException ex) {
            System.out.println("  Invalid slot (end<=start) -> caught " + ex.getClass().getSimpleName()
                    + ": " + ex.getMessage());
        }
    }
}
