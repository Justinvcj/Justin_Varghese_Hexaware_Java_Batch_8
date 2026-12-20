import java.util.ArrayDeque;
import java.util.Deque;
import java.util.NoSuchElementException;

/**
 * Day 1 - Set 1, Task 4 (Q4):
 * Custom Stack (resizing array) for "undo last order edit" and
 * custom Queue (circular array) for the warehouse dispatch line,
 * followed by the built-in ArrayDeque equivalents and a comparison.
 */
public class Q04_OrderStackAndQueue {

    // Custom dynamic-array LIFO Stack: pushes/pops at the end in O(1) amortized time.
    static class CustomOrderStack {
        private String[] items;
        private int topIndex; // -1 means empty

        CustomOrderStack(int initialCapacity) {
            if (initialCapacity <= 0) {
                throw new IllegalArgumentException("Capacity must be positive");
            }
            this.items = new String[initialCapacity];
            this.topIndex = -1;
        }

        public void push(String editAction) {
            if (editAction == null || editAction.trim().isEmpty()) {
                throw new IllegalArgumentException("Edit action cannot be null or blank");
            }
            // Doubling capacity keeps repeated pushes O(1) amortized instead of O(n)
            if (topIndex + 1 == items.length) {
                resize(items.length * 2);
            }
            items[++topIndex] = editAction;
        }

        public String pop() {
            if (isEmpty()) {
                throw new NoSuchElementException("Undo stack is empty");
            }
            String value = items[topIndex];
            items[topIndex] = null; // Help garbage collection release popped Strings
            topIndex--;
            return value;
        }

        public String peek() {
            if (isEmpty()) {
                throw new NoSuchElementException("Undo stack is empty");
            }
            return items[topIndex];
        }

        public boolean isEmpty() {
            return topIndex == -1;
        }

        public int size() {
            return topIndex + 1;
        }

        public int capacity() {
            return items.length;
        }

        private void resize(int newCapacity) {
            String[] bigger = new String[newCapacity];
            for (int i = 0; i <= topIndex; i++) {
                bigger[i] = items[i];
            }
            items = bigger;
        }
    }

    // Custom circular-array FIFO Queue: wraps head and tail modulo capacity
    // so dequeue is O(1) with no shifting of remaining orders.
    static class CustomDispatchQueue {
        private String[] items;
        private int head;
        private int tail;
        private int count;

        CustomDispatchQueue(int initialCapacity) {
            if (initialCapacity <= 0) {
                throw new IllegalArgumentException("Capacity must be positive");
            }
            this.items = new String[initialCapacity];
            this.head = 0;
            this.tail = 0;
            this.count = 0;
        }

        public void enqueue(String orderId) {
            if (orderId == null || orderId.trim().isEmpty()) {
                throw new IllegalArgumentException("Order ID cannot be null or blank");
            }
            if (count == items.length) {
                resize(items.length * 2);
            }
            items[tail] = orderId;
            tail = (tail + 1) % items.length;
            count++;
        }

        public String dequeue() {
            if (isEmpty()) {
                throw new NoSuchElementException("Dispatch queue is empty");
            }
            String value = items[head];
            items[head] = null; // Release reference for garbage collection
            head = (head + 1) % items.length;
            count--;
            return value;
        }

        public String peek() {
            if (isEmpty()) {
                throw new NoSuchElementException("Dispatch queue is empty");
            }
            return items[head];
        }

        public boolean isEmpty() {
            return count == 0;
        }

        public int size() {
            return count;
        }

        public int capacity() {
            return items.length;
        }

        private void resize(int newCapacity) {
            String[] bigger = new String[newCapacity];
            // Unwrap circular buffer into linear indices 0..count-1
            for (int i = 0; i < count; i++) {
                bigger[i] = items[(head + i) % items.length];
            }
            items = bigger;
            head = 0;
            tail = count;
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Q04: Custom vs Built-In Stack and Queue ===");

        // Part A: Custom Stack (initial capacity 2 proves dynamic resizing works)
        String[] edits = {
            "ORD1001: qty 1 -> 2",
            "ORD1001: address -> MG Road",
            "ORD1001: coupon SAVE10 applied",
            "ORD1001: priority -> Express"
        };
        CustomOrderStack customStack = new CustomOrderStack(2);
        System.out.println();
        System.out.println("Part A1 - Custom Stack (Undo Last Order Edit):");
        for (String edit : edits) {
            customStack.push(edit);
            System.out.println("  PUSH: " + edit + " (size=" + customStack.size()
                    + ", cap=" + customStack.capacity() + ")");
        }
        System.out.println("  PEEK: " + customStack.peek());
        while (!customStack.isEmpty()) {
            System.out.println("  UNDO: " + customStack.pop());
        }

        // Part A2: Built-in ArrayDeque as Stack (preferred over legacy synchronized java.util.Stack)
        Deque<String> builtInStack = new ArrayDeque<>();
        System.out.println();
        System.out.println("Part A2 - Built-in ArrayDeque as Stack:");
        for (String edit : edits) {
            builtInStack.push(edit);
        }
        while (!builtInStack.isEmpty()) {
            System.out.println("  UNDO: " + builtInStack.pop());
        }

        // Part B1: Custom Circular-Array Queue (shows wrap-around AND resizing)
        CustomDispatchQueue customQueue = new CustomDispatchQueue(3);
        System.out.println();
        System.out.println("Part B1 - Custom Circular-Array Queue (Dispatch Line):");
        customQueue.enqueue("ORD2001");
        customQueue.enqueue("ORD2002");
        System.out.println("  Enqueued ORD2001, ORD2002 -> Dispatched: " + customQueue.dequeue());
        customQueue.enqueue("ORD2003");
        customQueue.enqueue("ORD2004"); // wraps around to index 0
        customQueue.enqueue("ORD2005"); // triggers resize from 3 -> 6
        System.out.println("  After wrap + resize (size=" + customQueue.size()
                + ", cap=" + customQueue.capacity() + "), next=" + customQueue.peek());
        while (!customQueue.isEmpty()) {
            System.out.println("  DISPATCH: " + customQueue.dequeue());
        }

        // Part B2: Built-in ArrayDeque as Queue
        Deque<String> builtInQueue = new ArrayDeque<>();
        System.out.println();
        System.out.println("Part B2 - Built-in ArrayDeque as Queue:");
        builtInQueue.offer("ORD2001");
        builtInQueue.offer("ORD2002");
        System.out.println("  DISPATCH: " + builtInQueue.poll());
        builtInQueue.offer("ORD2003");
        builtInQueue.offer("ORD2004");
        builtInQueue.offer("ORD2005");
        while (!builtInQueue.isEmpty()) {
            System.out.println("  DISPATCH: " + builtInQueue.poll());
        }

        // Edge-case validation
        System.out.println();
        System.out.println("Edge-Case Validation:");
        try {
            customStack.pop();
        } catch (NoSuchElementException ex) {
            System.out.println("  Empty stack pop   -> caught " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
        try {
            customQueue.dequeue();
        } catch (NoSuchElementException ex) {
            System.out.println("  Empty queue deq   -> caught " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
        try {
            customStack.push("   ");
        } catch (IllegalArgumentException ex) {
            System.out.println("  Blank stack push  -> caught " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }

        System.out.println();
        System.out.println("Comparison: Both custom and ArrayDeque achieve O(1) amortized push/pop/enqueue/dequeue");
        System.out.println("and O(n) space. Prefer ArrayDeque in production because it is battle-tested, generic,");
        System.out.println("and avoids the unnecessary synchronization overhead of legacy java.util.Stack.");
    }
}
