import java.util.NoSuchElementException;

/**
 * Day 1 - Set 3, Task 4 (Q14):
 * Models the hospital walk-in token line with a FIFO Queue and the
 * "recent patients viewed" history with a LIFO Stack, both implemented
 * completely from scratch using singly linked nodes (no java.util collections).
 */
public class Q14_HospitalQueueAndStack {

    static class Node {
        final String data;
        Node next;

        Node(String data) {
            this.data = data;
        }
    }

    // Singly-linked FIFO Queue: head serves the next patient, tail appends new walk-ins.
    // O(1) worst-case enqueue and dequeue with no fixed capacity limit or array shifting.
    static class WalkInTokenQueue {
        private Node head;
        private Node tail;
        private int size;

        public void issueToken(String tokenEntry) {
            if (tokenEntry == null || tokenEntry.trim().isEmpty()) {
                throw new IllegalArgumentException("Token entry cannot be null or blank");
            }
            Node node = new Node(tokenEntry);
            if (tail == null) {
                head = node;
                tail = node;
            } else {
                tail.next = node;
                tail = node;
            }
            size++;
        }

        public String callNext() {
            if (isEmpty()) {
                throw new NoSuchElementException("No walk-in patients waiting");
            }
            String value = head.data;
            head = head.next;
            if (head == null) {
                // Keep tail in sync when the last patient leaves the queue
                tail = null;
            }
            size--;
            return value;
        }

        public String peekNext() {
            if (isEmpty()) {
                throw new NoSuchElementException("No walk-in patients waiting");
            }
            return head.data;
        }

        public boolean isEmpty() {
            return head == null;
        }

        public int size() {
            return size;
        }
    }

    // Singly-linked LIFO Stack: top always holds the most recently viewed patient chart.
    static class RecentPatientsStack {
        private Node top;
        private int size;

        public void recordView(String patientChart) {
            if (patientChart == null || patientChart.trim().isEmpty()) {
                throw new IllegalArgumentException("Patient chart cannot be null or blank");
            }
            Node node = new Node(patientChart);
            node.next = top;
            top = node;
            size++;
        }

        public String reopenMostRecent() {
            if (isEmpty()) {
                throw new NoSuchElementException("No recently viewed patients");
            }
            String value = top.data;
            top = top.next;
            size--;
            return value;
        }

        public String peekMostRecent() {
            if (isEmpty()) {
                throw new NoSuchElementException("No recently viewed patients");
            }
            return top.data;
        }

        public boolean isEmpty() {
            return top == null;
        }

        public int size() {
            return size;
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Q14: Hospital Walk-In Queue & Recent-Patients Stack (From Scratch) ===");

        // Part A: Walk-in token line (FIFO Queue)
        WalkInTokenQueue walkInLine = new WalkInTokenQueue();
        System.out.println();
        System.out.println("Part A - Walk-In Token Line (FIFO Linked Queue):");
        walkInLine.issueToken("Token #101 - PAT00012 (Aarav Sharma)");
        walkInLine.issueToken("Token #102 - PAT00480 (Diya Patel)");
        walkInLine.issueToken("Token #103 - PAT01025 (Rohan Nair)");
        System.out.println("  Waiting count : " + walkInLine.size());
        System.out.println("  Peek next     : " + walkInLine.peekNext());
        System.out.println("  Called        : " + walkInLine.callNext());
        walkInLine.issueToken("Token #104 - PAT01599 (Meera Iyer)");
        while (!walkInLine.isEmpty()) {
            System.out.println("  Called        : " + walkInLine.callNext());
        }

        // Part B: Recent patients viewed (LIFO Stack)
        RecentPatientsStack recentViewed = new RecentPatientsStack();
        System.out.println();
        System.out.println("Part B - Recent Patients Viewed (LIFO Linked Stack):");
        recentViewed.recordView("PAT00012 - Aarav Sharma (09:05)");
        recentViewed.recordView("PAT00480 - Diya Patel (09:18)");
        recentViewed.recordView("PAT01025 - Rohan Nair (09:32)");
        System.out.println("  Most recent   : " + recentViewed.peekMostRecent());
        while (!recentViewed.isEmpty()) {
            System.out.println("  Back / Reopen : " + recentViewed.reopenMostRecent());
        }

        // Edge-case validation
        System.out.println();
        System.out.println("Edge-Case Validation:");
        try {
            walkInLine.callNext();
        } catch (NoSuchElementException ex) {
            System.out.println("  Empty queue callNext -> caught " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
        try {
            recentViewed.reopenMostRecent();
        } catch (NoSuchElementException ex) {
            System.out.println("  Empty stack reopen   -> caught " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
        try {
            walkInLine.issueToken("");
        } catch (IllegalArgumentException ex) {
            System.out.println("  Blank token issue    -> caught " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }

        System.out.println();
        System.out.println("Complexity: All queue & stack operations run in O(1) worst-case time; space O(n).");
    }
}
