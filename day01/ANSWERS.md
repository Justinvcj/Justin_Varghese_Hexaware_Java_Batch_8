# Day 01 — Assignment Answers, Traces, Complexity Notes & Real Output

> All Java programs were compiled with `javac 25.0.4.1` (0 errors) and executed on Windows 11 PowerShell 5.1. All outputs pasted below are real captured outputs from `day01/output/q01.txt` through `q15.txt`.

## Assumptions Made
1. **Datasets:** No CSV files were present in the workspace, so deterministic synthetic data was generated in `day01/data/` (`GenerateData.java`) with fixed seeds (`101`, `202`, `303`) and intentional duplicates/boundaries/ties.
2. **Money precision:** Prices/amounts are parsed and stored as integer cents (`long amountCents`) to avoid binary floating-point rounding bugs when sorting or hashing.
3. **Same minute vs 60 seconds (Q3 & Q8):** Q3 shows *both* fixed clock-minute bucketing (`yyyy-MM-dd HH:mm`) and a rolling 60-second window (`|t1 - t2| <= 60s`), proving why rolling windows catch cross-minute duplicates (`09:20:50` vs `09:21:15`). Q8 uses the rolling 60-second window (inclusive) because bank posting timestamps in the file are unsorted.
4. **Refund currency (Q5):** Uses realistic INR denominations `{500, 200, 100, 50, 20, 10, 5, 2, 1}` for the canonical greedy case and `{1, 3, 4}` (amount `6`) plus `{1, 6, 10}` (amount `12`) as greedy-failure counterexamples.
5. **Hospital scheduling (Q15):** Solves the literal wording (maximum *count* of appointments) with DP and compares against 3 greedy heuristics; also adds a clearly marked bonus weighted example (maximum *total minutes*) showing where DP beats earliest-finish-time greedy.
6. **Coding style:** Solutions in `src/` use beginner-friendly Core Java (classes, arrays, loops, explicit `Comparator`, basic `HashMap`/`HashSet`/`ArrayDeque`). Modern JDK 25 equivalents (`record`, lambdas, streams) are contrasted in `STUDY_GUIDE.md`.

---

# Set 1 — Retail Order Desk

## Q1 (`Q01_OrderSearchBenchmark.java`) — Linear vs Binary Search on 50,000 Orders
- **Approach:** Load `orders.csv` into an `Order[]` array (skipping malformed rows and verifying the sorted precondition on `orderId`). Implement linear search (`O(n)`) and overflow-safe binary search (`low + (high - low) / 2`, `O(log n)`). Warm up the JVM and benchmark 2,000 random lookups plus best/middle/worst/not-found probes.
- **Complexity:** Linear Search — Best `O(1)`, Avg/Worst `O(n)`, Space `O(1)`. Binary Search — Best `O(1)`, Avg/Worst `O(log n)` (max 16 checks for 50,000 rows), Space `O(1)`.
- **Observed Difference & Why:** Binary search was **237.5x faster** (`1.165 ms` vs `276.616 ms`) with **1,722.3x fewer comparisons** (`14.7` vs `25,275.9` average), because each probe eliminates half of the remaining orders instead of stepping one by one.
- **Real Output (`output/q01.txt`):**
```text
=== Q01: Retail Order Search Benchmark ===
Loaded file  : day01\data\orders.csv
Record count : 50000

Single-Lookup Comparison Counts:
Case                       Target ID   Linear Cmp   Binary Cmp  
-----------------------------------------------------------------
First (best for linear)    ORD000001   1            15          
Middle (best for binary)   ORD025000   25000        1           
Last (worst for linear)    ORD050000   50000        16          
Not Found                  ORD999999   50000        16          

Sample Lookup (ORD025000): ORD025000 | CUST9003 | 899.00 | 2026-12-14 15:56:10 [found in 1 binary comparisons]

Benchmark: 2000 random lookups over 50000 orders
Linear Search : 276.616 ms total | 138.31 us/lookup | avg 25275.9 comparisons
Binary Search : 1.165 ms total | 0.58 us/lookup | avg 14.7 comparisons
Speedup       : 237.5x faster (1722.3x fewer comparisons)

Edge-Case Validation:
  Null target  -> index=-1
  Blank target -> index=-1
  Empty array  -> index=-1

Explanation: On 50,000 sorted records, linear search checks ~25,000 items on average O(n),
while binary search halves the range each step and needs at most 16 comparisons O(log n).
```

## Q2 (`Q02_OrderSortComparison.java`) — Bubble Sort vs Merge Sort vs Built-In Sort (Descending)
- **Approach:** Implement Bubble Sort with an early-exit flag (`O(n^2)`) and Merge Sort with a single reusable buffer (`O(n log n)`, stable), then compare both against `Arrays.sort(Order[], Comparator)` (TimSort in JDK 25) on 10,000 orders. Verify all three produce identical element sequences (confirming stability).
- **Complexity:** Bubble Sort — Best `O(n)` (already sorted), Avg/Worst `O(n^2)`, Space `O(1)`. Merge Sort — Best/Avg/Worst `O(n log n)`, Space `O(n)`. `Arrays.sort` (TimSort) — Best `O(n)`, Avg/Worst `O(n log n)`, Space `O(n)`.
- **Paper Trace — First 3 Passes of Bubble Sort (Descending):**
  Initial: `[O1=450, O2=120, O3=890, O4=310, O5=640, O6=120, O7=950, O8=500]`
  - **Pass 1** (smallest remaining sinks to index 7): compare `(450,120)` ok; `(120,890)` swap; `(120,310)` swap; `(120,640)` swap; `(120,120)` ok (strict `<` keeps stability!); `(120,950)` swap; `(120,500)` swap → `[O1=450, O3=890, O4=310, O5=640, O2=120, O7=950, O8=500, O6=120]`
  - **Pass 2** (compares up to index 6): `(450,890)` swap; `(450,310)` ok; `(310,640)` swap; `(310,120)` ok; `(120,950)` swap; `(120,500)` swap → `[O3=890, O1=450, O5=640, O4=310, O7=950, O8=500, O2=120, O6=120]`
  - **Pass 3** (compares up to index 5): `(890,450)` ok; `(450,640)` swap; `(450,310)` ok; `(310,950)` swap; `(310,500)` swap → `[O3=890, O5=640, O1=450, O7=950, O8=500, O4=310, O2=120, O6=120]`
- **Real Output Note:** `Merge Sort` (`2.269 ms`, `120,425` comparisons) beat `Bubble Sort` (`124.214 ms`, `49,978,890` comparisons — **415x more comparisons**). In this single cold 10k run, custom `Merge Sort` was also slightly faster than `Arrays.sort` (`4.348 ms`) because `Arrays.sort` goes through `Comparator` interface dispatch and TimSort run-detection overhead on a small cold slice; in real production apps, `Arrays.sort` is still preferred because it is tested, adaptive (`O(n)` on nearly sorted data), and handles edge cases.
- **Real Output (`output/q02.txt`):**
```text
=== Q02: Order Sort Comparison (Descending by Amount) ===

Part A - Bubble Sort First 3 Passes Trace (Descending):
  Initial     : [O1=450.00, O2=120.00, O3=890.00, O4=310.00, O5=640.00, O6=120.00, O7=950.00, O8=500.00]
  After Pass 1: [O1=450.00, O3=890.00, O4=310.00, O5=640.00, O2=120.00, O7=950.00, O8=500.00, O6=120.00]
  After Pass 2: [O3=890.00, O1=450.00, O5=640.00, O4=310.00, O7=950.00, O8=500.00, O2=120.00, O6=120.00]
  After Pass 3: [O3=890.00, O5=640.00, O1=450.00, O7=950.00, O8=500.00, O4=310.00, O2=120.00, O6=120.00]
  Final Sorted: [O7=950.00, O3=890.00, O5=640.00, O8=500.00, O1=450.00, O4=310.00, O2=120.00, O6=120.00]

Part B - Benchmark on 10000 records from orders.csv:
Algorithm              Time (ms)    Comparisons     Swaps / Copies     Sorted? 
----------------------------------------------------------------------------
Bubble Sort O(n^2)     124.214      49978890        24756600           true    
Merge Sort O(n log n)  2.269        120425          133616             true    
Arrays.sort (TimSort)  4.348        N/A (JDK)       N/A (JDK)          true    

Stability/Identity Check (all three identical order sequences?):
  Bubble == Merge   : true
  Merge  == BuiltIn : true

Top 5 Orders by Amount:
  #1 ORD005268(4999.94)
  #2 ORD000700(4998.53)
  #3 ORD004463(4998.33)
  #4 ORD000360(4998.30)
  #5 ORD008223(4998.10)

Edge-Case Validation: empty array length after sorting = 0
```

## Q3 (`Q03_DuplicateOrderDetector.java`) — Duplicate Order Detection
- **Approach:** Build a composite key using `customerId` and integer `amountCents`. Approach A appends the clock-minute substring (`yyyy-MM-dd HH:mm`) for a `HashMap`/`HashSet` lookup; Approach B maps `customerId|amountCents` to the list of seen orders and checks `|t1 - t2| <= 60s`, catching duplicates across minute boundaries.
- **Complexity:** Time `O(n)` average (`O(n^2)` worst case only if all keys collide or one customer submits `n` identical-amount orders). Space `O(n)`.
- **Real Output (`output/q03.txt`):**
```text
=== Q03: Duplicate Order Detector ===
Loaded orders: 50000

Approach A - Same Clock-Minute Bucket (HashMap) (2 duplicate(s) found):
  ORD000500 & ORD000501 | CUST9001 | 1499.50 | 2026-12-14 09:08:00 vs 2026-12-14 09:08:20 | gap=20s
  ORD025000 & ORD025001 | CUST9003 | 899.00 | 2026-12-14 15:56:10 vs 2026-12-14 15:56:55 | gap=45s
  HashSet flag count: 2 | Time: 25.064 ms

Approach B - Rolling 60-Second Window (HashMap) (3 duplicate(s) found):
  ORD000500 & ORD000501 | CUST9001 | 1499.50 | 2026-12-14 09:08:00 vs 2026-12-14 09:08:20 | gap=20s
  ORD001200 & ORD001201 | CUST9002 | 2599.00 | 2026-12-14 09:20:50 vs 2026-12-14 09:21:15 | gap=25s
  ORD025000 & ORD025001 | CUST9003 | 899.00 | 2026-12-14 15:56:10 vs 2026-12-14 15:56:55 | gap=45s
  Time: 16.104 ms

Notice: CUST9002 (ORD001200 at 09:20:50 vs ORD001201 at 09:21:15, gap=25s)
is MISSED by clock-minute bucketing but CAUGHT by the rolling 60-second window.
CUST9004 (gap=120s) and CUST9005 (different amount) are properly NOT flagged.

Complexity (n = number of orders):
  Time  : O(n) average (vs O(n^2) brute-force pairwise comparison)
  Space : O(n) to store seen keys/orders in the hash table

Edge-Case Validation: empty list duplicates = 0
```

## Q4 (`Q04_OrderStackAndQueue.java`) — Custom vs Built-In Stack and Queue
- **Approach:** Build `CustomOrderStack` using a dynamic resizing array (LIFO — undo last edit) and `CustomDispatchQueue` using a circular array with modulo indices and resize-unwrapping (FIFO — dispatch line). Null out removed slots to avoid memory leaks, then replicate both with `ArrayDeque`.
- **Complexity:** Push/Pop/Enqueue/Dequeue — `O(1)` amortized (`O(n)` on resize), Peek/isEmpty — `O(1)`, Space `O(n)`.
- **Why `ArrayDeque` beats legacy `java.util.Stack`:** `Stack` extends `Vector`, adding unnecessary synchronization locks on every method and exposing random-index mutations that break LIFO discipline. `ArrayDeque` is faster, non-synchronized, and handles both Stack and Queue roles cleanly.
- **Real Output (`output/q04.txt`):**
```text
=== Q04: Custom vs Built-In Stack and Queue ===

Part A1 - Custom Stack (Undo Last Order Edit):
  PUSH: ORD1001: qty 1 -> 2 (size=1, cap=2)
  PUSH: ORD1001: address -> MG Road (size=2, cap=2)
  PUSH: ORD1001: coupon SAVE10 applied (size=3, cap=4)
  PUSH: ORD1001: priority -> Express (size=4, cap=4)
  PEEK: ORD1001: priority -> Express
  UNDO: ORD1001: priority -> Express
  UNDO: ORD1001: coupon SAVE10 applied
  UNDO: ORD1001: address -> MG Road
  UNDO: ORD1001: qty 1 -> 2

Part A2 - Built-in ArrayDeque as Stack:
  UNDO: ORD1001: priority -> Express
  UNDO: ORD1001: coupon SAVE10 applied
  UNDO: ORD1001: address -> MG Road
  UNDO: ORD1001: qty 1 -> 2

Part B1 - Custom Circular-Array Queue (Dispatch Line):
  Enqueued ORD2001, ORD2002 -> Dispatched: ORD2001
  After wrap + resize (size=4, cap=6), next=ORD2002
  DISPATCH: ORD2002
  DISPATCH: ORD2003
  DISPATCH: ORD2004
  DISPATCH: ORD2005

Part B2 - Built-in ArrayDeque as Queue:
  DISPATCH: ORD2001
  DISPATCH: ORD2002
  DISPATCH: ORD2003
  DISPATCH: ORD2004
  DISPATCH: ORD2005

Edge-Case Validation:
  Empty stack pop   -> caught NoSuchElementException: Undo stack is empty
  Empty queue deq   -> caught NoSuchElementException: Dispatch queue is empty
  Blank stack push  -> caught IllegalArgumentException: Edit action cannot be null or blank

Comparison: Both custom and ArrayDeque achieve O(1) amortized push/pop/enqueue/dequeue
and O(n) space. Prefer ArrayDeque in production because it is battle-tested, generic,
and avoids the unnecessary synchronization overhead of legacy java.util.Stack.
```

## Q5 (`Q05_RefundCoinsGreedyVsDP.java`) — Minimum Refund Notes/Coins (Greedy vs DP)
- **Approach:** Greedy sorts denominations ascending and repeatedly picks the largest coin `<= remaining`. Bottom-up DP builds `dp[0..amount]` where `dp[a] = min(dp[a - coin] + 1)` and stores `chosenCoin[a]` to backtrack the exact coins used.
- **Complexity:** Greedy — Time `O(d log d)` (sorting) + coin loop, Space `O(d)`. DP — Time `O(A * d)`, Space `O(A)`, where `d` = number of denominations and `A` = refund amount.
- **Why Greedy fails on `{1, 3, 4}` for `6`:** Taking `4` looks best locally, leaving `2` which forces `1 + 1` (3 coins). DP compares all options for `a = 6` and finds `dp[3] + 1 = 2` (`3 + 3`).
- **Real Output (`output/q05.txt`):**
```text
=== Q05: Refund Notes/Coins - Greedy vs Dynamic Programming ===

Part A - Standard INR Denominations [500, 200, 100, 50, 20, 10, 5, 2, 1], Refund = 1388
  Greedy : 10 coin(s)/note(s) -> [500, 500, 200, 100, 50, 20, 10, 5, 2, 1]
  DP     : 10 coin(s)/note(s) -> [500, 500, 200, 100, 50, 20, 10, 5, 2, 1]

Part B - Greedy Failure Counterexample [1, 3, 4], Refund = 6
  Amount (a)    :    0   1   2   3   4   5   6
  Min coins dp  :    0   1   2   1   1   2   2
  Last coin     :    -   1   1   3   4   1   3
  Greedy : 3 coin(s)/note(s) -> [4, 1, 1]  <-- SUBOPTIMAL!
  DP     : 2 coin(s)/note(s) -> [3, 3]  <-- OPTIMAL!

Part C - Another Counterexample [1, 6, 10], Refund = 12
  Greedy : 3 coin(s)/note(s) -> [10, 1, 1]
  DP     : 2 coin(s)/note(s) -> [6, 6]

Edge-Case Validation:
  Amount = 0                -> 0 coin(s)/note(s) -> []
  Negative amount (-10)     -> IMPOSSIBLE (no exact combination)
  Empty denominations       -> IMPOSSIBLE (no exact combination)
  Impossible {2,4} for 3    -> IMPOSSIBLE (no exact combination)

Complexity (d = number of denominations, A = refund amount):
  Greedy : O(d log d) time (sorting), O(d) space - fails on non-canonical coin sets.
  DP     : O(A * d) time, O(A) space - always finds the true minimum.
```

### Set 1 Deliverable — One-Page Complexity & Data-Structure Rationale Note

| Task | Chosen Structure / Algorithm | Best | Average | Worst | Space | Rationale |
|---|---|---|---|---|---|---|
| Q1 Order lookup | Sorted array + Binary Search | O(1) | O(log n) | O(log n) | O(1) | 50k sorted orders need <= 16 checks vs ~25k average for linear scan. |
| Q2 Rank orders | Merge Sort / `Arrays.sort` (vs Bubble Sort) | O(n log n) / O(n) | O(n log n) | O(n log n) | O(n) | Stable and hundreds of times fewer comparisons than O(n^2) Bubble Sort. |
| Q3 Duplicate orders | `HashMap<String, List<Order>>` | O(n) | O(n) | O(n^2) | O(n) | Avoids O(n^2) pairwise scans and catches cross-minute duplicates inside 60s. |
| Q4 Undo & Dispatch | Dynamic-array Stack & circular-array Queue (or `ArrayDeque`) | O(1) | O(1) amort. | O(n) resize | O(n) | Exact LIFO/FIFO behavior with no element shifting on dequeue. |
| Q5 Refund coins | Greedy (canonical currency) / DP (general sets) | O(d log d) / O(A*d) | same | same | O(d) / O(A) | Greedy is fast for INR/USD; DP guarantees optimal minimum on any coin set. |

---

# Set 2 — Retail Banking Transaction Review

## Q6 (`Q06_TransactionSearchComparisons.java`) — Binary vs Linear Comparisons on 100,000 IDs
- **Approach:** Load all 100,000 sorted transaction IDs from `transactions.csv`. Run binary search across *every single* ID to obtain exact empirical best (`1`), average (`15.69`), worst (`17`), and not-found (`17`) comparison counts, and compare with linear search (`1`, `50,000.50`, `100,000`, `100,000`).
- **Complexity:** Binary Search — Best `O(1)`, Avg/Worst `O(log n)`, Space `O(1)`. Linear Search — Best `O(1)`, Avg/Worst `O(n)`, Space `O(1)`.
- **Real Output (`output/q06.txt`):**
```text
=== Q06: Transaction ID Search Comparison Counts ===
Loaded file  : day01\data\transactions.csv
Record count : 100000

Case                   Binary Search      Linear Search     
------------------------------------------------------------
Best case (found)      1 (TXN050000)      1 (TXN000001)     
Average case (found)   15.69              50000.50          
Worst case (found)     17 (TXN000002)     100000 (TXN100000)
Not found (TXN999999)  17                 100000            

Theoretical binary max floor(log2(100000)) + 1 = 17
Full 100,000 binary lookups : 12.619 ms total (0.126 us/lookup)
1,000 sampled linear lookups: 140.273 ms total (140.273 us/lookup, avg 49951.0 cmp)
Average comparison reduction: 3186.9x fewer comparisons with Binary Search

Edge-Case Validation:
  Null target  -> index=-1
  Empty array  -> index=-1
```

## Q7 (`Q07_StatementSortStability.java`) — Insertion Sort, Merge Sort & Stability
- **Approach:** Sort a customer statement containing tied posting timestamps (`10:00:00` has `#1 ATM Withdrawal A` and `#2 ATM Fee Charge`; `09:30:00` has `#3 CityCafe Purchase` and `#4 CityCafe Tip`) with Insertion Sort (strict `>`), Merge Sort (left tie-break `<= 0`), and unstable Selection Sort for contrast.
- **Why Stability Matters:** A stable sort preserves original ledger sequence whenever timestamps tie. In the real run below, Selection Sort swapped `#2 ATM Fee Charge` ahead of `#1 ATM Withdrawal A`, corrupting the audit trail and step-by-step running balance.
- **Complexity:** Insertion Sort — Best `O(n)` (nearly sorted statements), Avg/Worst `O(n^2)`, Space `O(1)`. Merge Sort — Best/Avg/Worst `O(n log n)`, Space `O(n)`.
- **Real Output (`output/q07.txt`):**
```text
=== Q07: Statement Sort & Stability Demonstration ===

Original Statement (unordered by date, ledger order #1..#6):
  #1 TXN101 | 2026-12-14 10:00:00 | ATM Withdrawal A     | -500.00
  #2 TXN102 | 2026-12-14 10:00:00 | ATM Fee Charge       | -20.00
  #3 TXN103 | 2026-12-14 09:30:00 | CityCafe Purchase    | -150.00
  #4 TXN104 | 2026-12-14 09:30:00 | CityCafe Tip         | -25.00
  #5 TXN105 | 2026-12-14 08:15:00 | Salary Credit        | +50000.00
  #6 TXN106 | 2026-12-14 11:45:00 | MetroFuel            | -1200.00

After Insertion Sort (STABLE):
  #5 TXN105 | 2026-12-14 08:15:00 | Salary Credit        | +50000.00
  #3 TXN103 | 2026-12-14 09:30:00 | CityCafe Purchase    | -150.00
  #4 TXN104 | 2026-12-14 09:30:00 | CityCafe Tip         | -25.00
  #1 TXN101 | 2026-12-14 10:00:00 | ATM Withdrawal A     | -500.00
  #2 TXN102 | 2026-12-14 10:00:00 | ATM Fee Charge       | -20.00
  #6 TXN106 | 2026-12-14 11:45:00 | MetroFuel            | -1200.00

After Merge Sort (STABLE):
  #5 TXN105 | 2026-12-14 08:15:00 | Salary Credit        | +50000.00
  #3 TXN103 | 2026-12-14 09:30:00 | CityCafe Purchase    | -150.00
  #4 TXN104 | 2026-12-14 09:30:00 | CityCafe Tip         | -25.00
  #1 TXN101 | 2026-12-14 10:00:00 | ATM Withdrawal A     | -500.00
  #2 TXN102 | 2026-12-14 10:00:00 | ATM Fee Charge       | -20.00
  #6 TXN106 | 2026-12-14 11:45:00 | MetroFuel            | -1200.00

After Selection Sort (UNSTABLE contrast):
  #5 TXN105 | 2026-12-14 08:15:00 | Salary Credit        | +50000.00
  #3 TXN103 | 2026-12-14 09:30:00 | CityCafe Purchase    | -150.00
  #4 TXN104 | 2026-12-14 09:30:00 | CityCafe Tip         | -25.00
  #2 TXN102 | 2026-12-14 10:00:00 | ATM Fee Charge       | -20.00
  #1 TXN101 | 2026-12-14 10:00:00 | ATM Withdrawal A     | -500.00
  #6 TXN106 | 2026-12-14 11:45:00 | MetroFuel            | -1200.00

Stability Check (relative order preserved for equal timestamps?):
  Insertion Sort : true
  Merge Sort     : true
  Selection Sort : false

Why Stability Matters in Banking:
  When two entries share the exact same timestamp (e.g. TXN101 withdrawal #1
  and TXN102 fee #2 at 10:00:00), a stable sort guarantees the fee stays AFTER
  the withdrawal. An unstable sort (like Selection Sort above) swapped #1 and #2,
  which corrupts statement audit order and step-by-step running balances.

Edge-Case Validation: empty statement sorted safely (len=0).
```

## Q8 (`Q08_DuplicatePostingDetector.java`) — Duplicate Card Postings Within 60 Seconds
- **Approach:** Group 100,000 transactions in a `HashMap<String, List<Transaction>>` using the composite key `accountId|amountCents|merchant`. Compare `Math.abs(epochSec1 - epochSec2) <= 60` within each tiny bucket so unsorted timestamps and cross-minute boundaries work accurately.
- **Complexity:** Time `O(n)` average, Space `O(n)`. Brute-force pairwise checking would need ~5 billion comparisons (`100,000 * 99,999 / 2`).
- **Real Output (`output/q08.txt`):**
```text
=== Q08: Duplicate Card Posting Detector ===
Loaded transactions: 100000
Window: <= 60 seconds | Found: 3 duplicate(s) | Time: 38.406 ms

  TXN001000 & TXN001001 | ACC99001 | 425.00 | FreshMart  | 2026-12-14 10:15:40 vs 2026-12-14 10:16:10 | gap=30s
  TXN050000 & TXN050001 | ACC99002 | 1299.00 | TechStore  | 2026-12-14 14:30:00 vs 2026-12-14 14:30:00 | gap=0s
  TXN075000 & TXN075001 | ACC99003 | 75.00 | CityCafe   | 2026-12-14 17:05:00 vs 2026-12-14 17:06:00 | gap=60s

Boundary Verification:
  TXN001000 & TXN001001 (30s cross-minute) -> FLAGGED
  TXN050000 & TXN050001 (0s exact tie)     -> FLAGGED
  TXN075000 & TXN075001 (60s exact limit)  -> FLAGGED
  TXN088888 & TXN088889 (61s outside)      -> NOT FLAGGED

Why HashMap: Brute-force pairwise checking on 100,000 rows needs ~5 billion comparisons.
HashMap with composite key accountId|amountCents|merchant runs in O(n) average time,
O(n) space, and handles unsorted posting timestamps across minute boundaries.

Edge-Case Validation: negative window (-5) -> 0 matches
```

## Q9 (`Q09_BankQueueAndStack.java`) — Review Queue & Adjustment Stack (No Collections)
- **Approach:** Build `ReviewBacklogQueue` with a circular `String[]` (auto-doubling when full, wrapping `head`/`tail` with `%`) for strict FIFO order, and `AdjustmentStack` with a singly linked `Node` chain for strict LIFO reversal with zero resizing pauses.
- **Complexity:** Queue `O(1)` amortized enqueue/dequeue; Stack `O(1)` worst-case push/pop; Space `O(n)`.
- **Real Output (`output/q09.txt`):**
```text
=== Q09: Bank Manual-Review Queue & Adjustment Stack (From Scratch) ===

Part A - Manual-Review Backlog (FIFO Queue - Circular Array):
  Next to review : TXN001001 - Possible duplicate FreshMart $425.00
  Reviewed (1st) : TXN001001 - Possible duplicate FreshMart $425.00
  Reviewed       : TXN050001 - Same-second TechStore $1299.00
  Reviewed       : TXN075001 - Boundary 60s CityCafe $75.00
  Reviewed       : TXN091234 - High-value SkyTravel $2499.00

Part B - Reverse Last Adjustment (LIFO Stack - Singly Linked List):
  APPLY   : ACC99001: Waive late fee +15.00 (stack size=1)
  APPLY   : ACC99001: Refund duplicate TXN001001 +425.00 (stack size=2)
  APPLY   : ACC99002: Temporary hold -1299.00 (stack size=3)
  LATEST  : ACC99002: Temporary hold -1299.00
  REVERSE : ACC99002: Temporary hold -1299.00  <-- last in, first reversed
  REVERSE : ACC99001: Refund duplicate TXN001001 +425.00
  REVERSE : ACC99001: Waive late fee +15.00

Edge-Case Validation:
  Empty queue dequeue -> caught NoSuchElementException: Manual-review queue is empty
  Empty stack pop     -> caught NoSuchElementException: No adjustments left to reverse
  Null stack push     -> caught IllegalArgumentException: Adjustment description cannot be null or blank

Complexity: Queue enqueue/dequeue O(1) amortized; Stack push/pop O(1) worst-case; Space O(n).
```

## Q10 (`Q10_TransactionMinMaxDnC.java`) — Divide-and-Conquer Min/Max vs Brute Force
- **Approach:** Compare a single-pass brute-force loop (`2(n - 1)` comparisons) against recursive tournament Divide-and-Conquer (base cases: size 1 = 0 cmp, size 2 = 1 cmp, merge = 2 cmp).
- **Complexity:** Brute Force — Time `O(n)` (`199,998` cmp), Space `O(1)`. Divide-and-Conquer — Time `O(n)` (`165,534` cmp — **17.23% fewer** on `100,000` rows), Space `O(log n)` call stack. Exact `3n/2 - 2 = 149,998` is reached when `n` is a power of 2 or elements are paired iteratively.
- **Real Output (`output/q10.txt`):**
```text
=== Q10: Min & Max Transaction Amount (Divide-and-Conquer vs Brute Force) ===
Loaded transactions: 100000

Approach               Min (ID)           Max (ID)           Comparisons    Time (ms)   
---------------------------------------------------------------------------------------
Brute Force Scan       1.00 (TXN012345)   9999.99 (TXN098765) 199998         0.047       
Divide and Conquer     1.00 (TXN012345)   9999.99 (TXN098765) 165534         1.563       

Comparison savings : 34464 fewer comparisons (17.23% less than brute-force)
Exact match check  : true
Note on wall-clock : Both are O(n). Brute-force often matches or slightly beats recursive
D&C in raw nanoseconds because it avoids call-stack frames and result-object allocation,
even though midpoint D&C does significantly fewer element comparisons.
Tip: exact 3n/2 - 2 (149,998 for n=100,000) occurs when n is a power of 2 or elements are paired.

Edge-Case Validation:
  Single item -> min=50.00, max=50.00, cmp=0
  Empty array -> caught IllegalArgumentException: Input arrays must be non-empty and equal length
```

### Set 2 Deliverable — Complexity Table & Justification

| Task | Algorithm / Structure | Best | Average | Worst | Space | Justification |
|---|---|---|---|---|---|---|
| Q6 Search 100k IDs | Binary Search | O(1) | O(log n) | O(log n) | O(1) | 3,186.9x fewer comparisons than linear search on sorted transaction IDs. |
| Q6 Search (baseline) | Linear Search | O(1) | O(n) | O(n) | O(1) | Only suitable when data is unsorted or searched once. |
| Q7 Statement sort | Insertion Sort | O(n) | O(n^2) | O(n^2) | O(1) | Stable, zero extra memory, ideal for small or nearly sorted statements. |
| Q7 Statement sort | Merge Sort | O(n log n) | O(n log n) | O(n log n) | O(n) | Stable and guaranteed O(n log n) for large monthly/annual statements. |
| Q8 Dup postings | `HashMap` composite key | O(n) | O(n) | O(n^2) | O(n) | Finds same `(account, amount, merchant)` within 60s without sorting. |
| Q9 Review backlog | Circular-array Queue | O(1) | O(1) amort. | O(n) resize | O(n) | Strict FIFO fairness for manual fraud/duplicate reviews. |
| Q9 Undo adjustment | Linked-list Stack | O(1) | O(1) | O(1) | O(n) | Strict LIFO reversal with zero array-resize pauses. |
| Q10 Min/Max | Brute-force scan | O(n) | O(n) | O(n) | O(1) | Simplest and fastest wall-clock (no recursion overhead), `2n - 2` cmp. |
| Q10 Min/Max | Divide-and-Conquer | O(n) | O(n) | O(n) | O(log n) | Reduces element comparisons (`165,534` vs `199,998`); ideal when comparisons are costly. |

---

# Set 3 — Hospital Appointment Desk

## Q11 (`Q11_PatientSearchBenchmark.java`) — Linear vs Binary Search (1,000 Lookups / 20,000 Rows)
- **Approach:** Load 20,000 unique sorted patient records from `patients.csv`. Run 1,000 deterministic queries (900 existing + 100 missing IDs) after JVM warm-up and report time and average comparisons.
- **Complexity:** Linear Search — `O(n)` per lookup; Binary Search — `O(log n)` per lookup (<= 15 checks). Space `O(1)`.
- **Real Output (`output/q11.txt`):**
```text
=== Q11: Hospital Patient Search Benchmark ===
Loaded file  : day01\data\patients.csv
Record count : 20000

1,000 Look-ups (900 found + 100 missing) on 20000 patients:
  Linear Search : 56.246 ms total | 56.25 us/lookup | avg 10813.7 cmp | hits=900
  Binary Search : 0.707 ms total | 0.71 us/lookup | avg 13.6 cmp | hits=900
  Speedup       : 79.6x faster (797.6x fewer comparisons)

Sample Lookup (PAT12345): PAT12345 | Kabir Patel | urgency=4 | slot=11:30 [13 binary comparisons]

Explanation: Linear search takes O(n) per lookup (~11,000 checks average with 10% misses),
so 1,000 lookups do ~11 million comparisons. Binary search takes O(log n) (<= 15 checks),
so 1,000 lookups do ~14,000 comparisons total. Trade-off: data must stay sorted by patientId.

Edge-Case Validation: blank ID -> index=-1
```

## Q12 (`Q12_AppointmentSortComparison.java`) — Selection Sort vs Quick Sort (Urgency, Arrival Time)
- **Approach:** Sort by `(urgency ascending, arrivalMinute ascending)`. Selection Sort swaps at most once per pass (`n - 1` swaps max). Quick Sort uses Hoare partitioning with median-of-three pivot so the 4 repeated urgency levels split evenly without degenerating to `O(n^2)`.
- **Typed Paper Trace — Selection Sort (6 appointments):**
  - Initial: `[A1(u3,t40), A2(u1,t55), A3(u2,t15), A4(u1,t20), A5(u4,t10), A6(u2,t5)]`
  - Pass 1 (idx 0): min in `[0..5]` is `A4(u1,t20)` at idx 3 → swap idx 0 & 3 → `[A4(u1,t20), A2(u1,t55), A3(u2,t15), A1(u3,t40), A5(u4,t10), A6(u2,t5)]`
  - Pass 2 (idx 1): min in `[1..5]` is `A2(u1,t55)` already at idx 1 → 0 swaps
  - Pass 3 (idx 2): min in `[2..5]` is `A6(u2,t5)` at idx 5 → swap idx 2 & 5 → `[A4(u1,t20), A2(u1,t55), A6(u2,t5), A1(u3,t40), A5(u4,t10), A3(u2,t15)]`
  - Pass 4 (idx 3): min in `[3..5]` is `A3(u2,t15)` at idx 5 → swap idx 3 & 5 → `[A4(u1,t20), A2(u1,t55), A6(u2,t5), A3(u2,t15), A5(u4,t10), A1(u3,t40)]`
  - Pass 5 (idx 4): min in `[4..5]` is `A1(u3,t40)` at idx 5 → swap idx 4 & 5 → `[A4(u1,t20), A2(u1,t55), A6(u2,t5), A3(u2,t15), A1(u3,t40), A5(u4,t10)]`
- **Complexity:** Selection Sort — `O(n^2)` time always, `<= n - 1` swaps, `O(1)` space, unstable. Quick Sort — `O(n log n)` avg (`O(n^2)` worst), `O(log n)` stack space, unstable.
- **Real Output (`output/q12.txt`):**
```text
=== Q12: Hospital Appointment Sort (Selection Sort vs Quick Sort) ===

Part A - Selection Sort Pass-by-Pass Trace (sort key: urgency, arrivalMinute):
  Initial: [A1(u3,t40), A2(u1,t55), A3(u2,t15), A4(u1,t20), A5(u4,t10), A6(u2,t5)]
  Pass 1 (min picked into idx 0): [A4(u1,t20), A2(u1,t55), A3(u2,t15), A1(u3,t40), A5(u4,t10), A6(u2,t5)]
  Pass 2 (min picked into idx 1): [A4(u1,t20), A2(u1,t55), A3(u2,t15), A1(u3,t40), A5(u4,t10), A6(u2,t5)]
  Pass 3 (min picked into idx 2): [A4(u1,t20), A2(u1,t55), A6(u2,t5), A1(u3,t40), A5(u4,t10), A3(u2,t15)]
  Pass 4 (min picked into idx 3): [A4(u1,t20), A2(u1,t55), A6(u2,t5), A3(u2,t15), A5(u4,t10), A1(u3,t40)]
  Pass 5 (min picked into idx 4): [A4(u1,t20), A2(u1,t55), A6(u2,t5), A3(u2,t15), A1(u3,t40), A5(u4,t10)]

Part B - Benchmark on 20003 appointments:
Algorithm          Time (ms)    Comparisons      Swaps        Sorted? 
--------------------------------------------------------------------
Selection Sort     585.090      200050003        19982        true    
Quick Sort         5.413        373922           82675        true    

First 5 Appointments After Quick Sort:
  #1 APT19664(u1,t0) patient=PAT19664 slot=14:30
  #2 APT02089(u1,t0) patient=PAT02089 slot=11:30
  #3 APT12756(u1,t0) patient=PAT12756 slot=11:30
  #4 APT13703(u1,t0) patient=PAT13703 slot=16:00
  #5 APT13182(u1,t0) patient=PAT13182 slot=10:30

Key Takeaway (Swaps vs Time):
  Selection Sort performs FAR fewer swaps (at most n - 1 = 20002), useful only when
  writing/moving records is very expensive (e.g. flash memory). However, its O(n^2)
  comparisons (~200050003) make it dramatically slower than Quick Sort's O(n log n).
  Note: Neither standard Selection Sort nor Quick Sort is stable.

Edge-Case Validation: single-item quick sort safe (sorted=true).
```

## Q13 (`Q13_DoubleBookingDetector.java`) — Double-Booked Slot Detection
- **Approach:** Store each booking in a `HashMap<String, Appointment>` keyed by `patientId|slot`. If the key already exists, report a double-booking conflict immediately. Benchmark against a nested list scan on the first 5,000 rows.
- **Why List Scan Is Unacceptable:** On 20,003 rows, a nested list scan performs up to **200,050,003** comparisons (`O(n^2)`), and checking a new booking at the desk scans the whole roster every time. `HashMap` validates each booking in `O(1)` average time (`O(n)` total).
- **Real Output (`output/q13.txt`):**
```text
=== Q13: Hospital Double-Booking Detector ===
Loaded bookings: 20003

HashMap found 3 double-booking(s) in 14.123 ms:
  APT00105 & APT20001 | PAT00105 (Rohan Iyer) | slot=14:30
  APT05432 & APT20002 | PAT05432 (Ananya Nair) | slot=15:00
  APT19999 & APT20003 | PAT19999 (Priya Sharma) | slot=12:00

Why a List Scan Is Unacceptable at This Volume:
  On just 5000 rows, list scan took 63.302 ms and 12497500 comparisons.
  On all 20003 rows, worst-case list scan needs 200,050,003 comparisons - O(n^2).
  HashMap needs ~20,003 key lookups - O(n) average time, O(n) space.
  At live booking desks (checking every new booking), HashMap checks conflicts in O(1)
  instead of re-scanning the entire roster.

Edge-Case Validation: null input -> 0 conflicts
```

## Q14 (`Q14_HospitalQueueAndStack.java`) — Walk-In Queue & Recent-Patients Stack (From Scratch)
- **Approach:** Implement both structures from scratch with a custom singly-linked `Node` class (no `java.util` collections). `WalkInTokenQueue` maintains `head` and `tail` (clearing `tail = null` when the last patient is dequeued). `RecentPatientsStack` pushes and pops at `top`.
- **Complexity:** All operations (`issueToken`, `callNext`, `recordView`, `reopenMostRecent`, `peek*`) are `O(1)` worst-case; Space `O(n)`.
- **Real Output (`output/q14.txt`):**
```text
=== Q14: Hospital Walk-In Queue & Recent-Patients Stack (From Scratch) ===

Part A - Walk-In Token Line (FIFO Linked Queue):
  Waiting count : 3
  Peek next     : Token #101 - PAT00012 (Aarav Sharma)
  Called        : Token #101 - PAT00012 (Aarav Sharma)
  Called        : Token #102 - PAT00480 (Diya Patel)
  Called        : Token #103 - PAT01025 (Rohan Nair)
  Called        : Token #104 - PAT01599 (Meera Iyer)

Part B - Recent Patients Viewed (LIFO Linked Stack):
  Most recent   : PAT01025 - Rohan Nair (09:32)
  Back / Reopen : PAT01025 - Rohan Nair (09:32)
  Back / Reopen : PAT00480 - Diya Patel (09:18)
  Back / Reopen : PAT00012 - Aarav Sharma (09:05)

Edge-Case Validation:
  Empty queue callNext -> caught NoSuchElementException: No walk-in patients waiting
  Empty stack reopen   -> caught NoSuchElementException: No recently viewed patients
  Blank token issue    -> caught IllegalArgumentException: Token entry cannot be null or blank

Complexity: All queue & stack operations run in O(1) worst-case time; space O(n).
```

## Q15 (`Q15_AppointmentScheduleDP.java`) — Doctor Shift Scheduling (DP vs Greedy)
- **Approach:** Sort slots by `endMin`, find each slot's rightmost compatible predecessor with binary search (`findLastCompatible`), and fill `dp[i + 1] = max(dp[i], weight + dp[prev[i] + 1])` (`weight = 1` for max count, `weight = duration` for bonus max minutes). Backtrack `take[]` to print the chosen schedule, then compare against 3 greedy orderings.
- **Complexity:** Both DP (with binary search) and Greedy run in `O(n log n)` time; DP uses `O(n)` extra space.
- **Real Output (`output/q15.txt`):**
```text
=== Q15: Doctor Appointment Scheduling - DP vs Greedy ===

Available Appointment Slots:
  A1[09:00-12:00 (180m)]
  A2[09:30-10:30 (60m)]
  A3[10:30-11:30 (60m)]
  A4[11:30-12:30 (60m)]
  A5[10:15-10:45 (30m)]
  A6[12:30-13:30 (60m)]
  A7[11:30-14:00 (150m)]
  A8[13:30-14:30 (60m)]

Part A - Objective: MAXIMUM NUMBER OF APPOINTMENTS (unweighted count)
  DP (optimal)               : count=5, totalMin=300, slots=[A2[09:30-10:30 (60m)], A3[10:30-11:30 (60m)], A4[11:30-12:30 (60m)], A6[12:30-13:30 (60m)], A8[13:30-14:30 (60m)]]
  Greedy (earliest finish)   : count=5, totalMin=300, slots=[A2[09:30-10:30 (60m)], A3[10:30-11:30 (60m)], A4[11:30-12:30 (60m)], A6[12:30-13:30 (60m)], A8[13:30-14:30 (60m)]]
  Greedy (earliest start)    : count=3, totalMin=300, slots=[A1[09:00-12:00 (180m)], A6[12:30-13:30 (60m)], A8[13:30-14:30 (60m)]]
  Greedy (shortest duration) : count=4, totalMin=210, slots=[A5[10:15-10:45 (30m)], A4[11:30-12:30 (60m)], A6[12:30-13:30 (60m)], A8[13:30-14:30 (60m)]]

Part B - BONUS Objective: MAXIMUM TOTAL CONSULTATION MINUTES (weighted)
  Slots: [W1[09:00-09:30 (30m)], W2[09:15-11:30 (135m)], W3[09:30-10:00 (30m)]]
  Greedy (earliest finish)   : count=2, totalMin=60, slots=[W1[09:00-09:30 (30m)], W3[09:30-10:00 (30m)]]
  DP (weighted optimal)      : count=1, totalMin=135, slots=[W2[09:15-11:30 (135m)]]

Key Insight:
  1. When maximizing COUNT (literal question), DP and Greedy-Earliest-Finish BOTH find
     the optimum (5 slots), while Earliest-Start (3) and Shortest-Duration (4) fail.
  2. When maximizing TOTAL DURATION (weighted slots), even Earliest-Finish Greedy fails
     (60m vs DP's 135m above) because it ignores how much time each slot yields.
  Complexity: DP with binary search is O(n log n) time, O(n) space.

Edge-Case Validation:
  Empty shift -> count=0, totalMin=0, slots=[]
  Invalid slot (end<=start) -> caught IllegalArgumentException: End time must be after start time for BAD
```

### Set 3 Deliverable — Short Note on Complexity & Data-Structure Choice
- **Search (`Q11`):** Keep the patient roster sorted by `patientId` so receptionists get `O(log n)` lookup (79.6x faster for 1,000 queries) instead of `O(n)` scans.
- **Sort (`Q12`):** Prefer `Quick Sort` (`5.413 ms`) over `Selection Sort` (`585.090 ms`) for the 20,003-row schedule; `Selection Sort` only wins on raw swap count (`19,982` vs `82,675`).
- **Conflict detection (`Q13`):** `HashMap` keyed by `patientId|slot` turns `200 million` possible comparisons into `~20,003` lookups (`14.1 ms`).
- **Queues & Stacks (`Q14`):** Singly-linked Queue and Stack guarantee strict `O(1)` worst-case FIFO/LIFO operations with unbounded dynamic growth.
- **Scheduling (`Q15`):** DP handles both unweighted count (matching earliest-finish greedy) and weighted duration (where every greedy heuristic can fail).
