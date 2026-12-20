import java.util.NoSuchElementException;

/**
 * Day 1 - Set 2, Task 4 (Q9):
 * Models a retail bank's manual-review backlog with a custom FIFO Queue (circular array)
 * and "reverse last adjustment" with a custom LIFO Stack (linked list),
 * implemented completely from scratch with NO library collections.
 */
public class Q09_BankQueueAndStack {

    // Custom circular-array FIFO Queue (zero java.util collections used).
    static class ReviewBacklogQueue {
        private String[] items;
        private int head;
        private int tail;
        private int size;

        ReviewBacklogQueue(int initialCapacity) {
            if (initialCapacity <= 0) {
                throw new IllegalArgumentException("Capacity must be positive");
            }
            this.items = new String[initialCapacity];
            this.head = 0;
            this.tail = 0;
            this.size = 0;
        }

        public void enqueue(String txnCase) {
            if (txnCase == null || txnCase.trim().isEmpty()) {
                throw new IllegalArgumentException("Transaction case cannot be null or blank");
            }
            if (size == items.length) {
                resize(items.length * 2);
            }
            items[tail] = txnCase;
            tail = (tail + 1) % items.length;
            size++;
        }

        public String dequeue() {
            if (isEmpty()) {
                throw new NoSuchElementException("Manual-review queue is empty");
            }
            String front = items[head];
            items[head] = null;
            head = (head + 1) % items.length;
            size--;
            return front;
        }

        public String peek() {
            if (isEmpty()) {
                throw new NoSuchElementException("Manual-review queue is empty");
            }
            return items[head];
        }

        public boolean isEmpty() {
            return size == 0;
        }

        public int size() {
            return size;
        }

        private void resize(int newCapacity) {
            String[] bigger = new String[newCapacity];
            for (int i = 0; i < size; i++) {
                bigger[i] = items[(head + i) % items.length];
            }
            items = bigger;
            head = 0;
            tail = size;
        }
    }

    // Custom singly-linked-list LIFO Stack (zero resizing pauses, O(1) worst-case push/pop).
    static class AdjustmentStack {
        private static class Node {
            final String adjustment;
            final Node next;

            Node(String adjustment, Node next) {
                this.adjustment = adjustment;
                this.next = next;
            }
        }

        private Node top;
        private int size;

        public void push(String adjustment) {
            if (adjustment == null || adjustment.trim().isEmpty()) {
                throw new IllegalArgumentException("Adjustment description cannot be null or blank");
            }
            top = new Node(adjustment, top);
            size++;
        }

        public String pop() {
            if (isEmpty()) {
                throw new NoSuchElementException("No adjustments left to reverse");
            }
            String value = top.adjustment;
            top = top.next;
            size--;
            return value;
        }

        public String peek() {
            if (isEmpty()) {
                throw new NoSuchElementException("No adjustments on stack");
            }
            return top.adjustment;
        }

        public boolean isEmpty() {
            return top == null;
        }

        public int size() {
            return size;
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Q09: Bank Manual-Review Queue & Adjustment Stack (From Scratch) ===");

        // Part A: FIFO manual-review backlog
        ReviewBacklogQueue backlog = new ReviewBacklogQueue(2);
        System.out.println();
        System.out.println("Part A - Manual-Review Backlog (FIFO Queue - Circular Array):");
        backlog.enqueue("TXN001001 - Possible duplicate FreshMart $425.00");
        backlog.enqueue("TXN050001 - Same-second TechStore $1299.00");
        System.out.println("  Next to review : " + backlog.peek());
        System.out.println("  Reviewed (1st) : " + backlog.dequeue());
        backlog.enqueue("TXN075001 - Boundary 60s CityCafe $75.00");
        backlog.enqueue("TXN091234 - High-value SkyTravel $2499.00"); // triggers wrap + resize
        while (!backlog.isEmpty()) {
            System.out.println("  Reviewed       : " + backlog.dequeue());
        }

        // Part B: LIFO reverse last adjustment
        AdjustmentStack adjustments = new AdjustmentStack();
        System.out.println();
        System.out.println("Part B - Reverse Last Adjustment (LIFO Stack - Singly Linked List):");
        String[] actions = {
            "ACC99001: Waive late fee +15.00",
            "ACC99001: Refund duplicate TXN001001 +425.00",
            "ACC99002: Temporary hold -1299.00"
        };
        for (String act : actions) {
            adjustments.push(act);
            System.out.println("  APPLY   : " + act + " (stack size=" + adjustments.size() + ")");
        }
        System.out.println("  LATEST  : " + adjustments.peek());
        System.out.println("  REVERSE : " + adjustments.pop() + "  <-- last in, first reversed");
        System.out.println("  REVERSE : " + adjustments.pop());
        System.out.println("  REVERSE : " + adjustments.pop());

        // Edge-case validation
        System.out.println();
        System.out.println("Edge-Case Validation:");
        try {
            backlog.dequeue();
        } catch (NoSuchElementException ex) {
            System.out.println("  Empty queue dequeue -> caught " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
        try {
            adjustments.pop();
        } catch (NoSuchElementException ex) {
            System.out.println("  Empty stack pop     -> caught " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
        try {
            adjustments.push(null);
        } catch (IllegalArgumentException ex) {
            System.out.println("  Null stack push     -> caught " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }

        System.out.println();
        System.out.println("Complexity: Queue enqueue/dequeue O(1) amortized; Stack push/pop O(1) worst-case; Space O(n).");
    }
}
