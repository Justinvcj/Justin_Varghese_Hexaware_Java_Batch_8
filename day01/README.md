# Day 01 — Problem Solving Techniques and Data Structures - I

**Assignment Source:** `Java Track – Day 1 Assignment` (PDF — source of truth)  
**Training Plan Row:** Day 1 — *Problem Solving Techniques and Data Structures* (`Java foundation training plan.xlsx`, dates ignored)

## Topics from the Excel Plan (Day 1)
- **Algorithm Basics:** Heuristic approach, Brute Force, Greedy, Divide and Conquer, Dynamic Programming, Time & Space Complexity (Big-O) via manual dry runs, business mapping
- **Data Structures Basics:** Array, Linked List, Stack, Queue (custom implementations vs built-in classes)
- **Sorting Techniques:** Bubble Sort, Insertion Sort, Selection Sort, Merge Sort, Quick Sort, stability & complexity comparison, `Collections.sort()` / `Arrays.sort()`
- **Searching Techniques:** Linear Search, Binary Search (benchmarking on sorted IDs)
- **Hands-on Problem Solving Lab I:** Restate problem, list constraints/edge cases, choose data structure, dry run, code, state complexity

## Conflicts Noted (Assignment PDF Wins)
1. **Scenario mismatch:** Excel Day 1 specifies 5 problems on the *Training Management System* capstone dataset, while the attached Day 1 PDF contains 3 domain sets (*Retail Order Desk*, *Retail Banking Transaction Review*, *Hospital Appointment Desk*). All 3 sets (15 tasks) are solved here.
2. **Capstone mismatch:** Excel references TMS, while the attached capstone PDF is *CollabSpace* (ignored per Hard Rule 1).
3. **Topic order:** Excel introduces Hashing/HashMaps on Day 2 and Core Java/Collections on Days 12–15, while the Day 1 PDF asks for Java solutions using hash-based duplicate detection, built-in sort, and built-in Stack/Queue comparisons. Solutions in `src/` use beginner-friendly Core Java (no streams, lambdas, `var`, or records); `STUDY_GUIDE.md` (local only) shows both beginner and modern JDK 25 styles side by side.
4. **Set 3 Task 5 wording:** Asks for DP to maximize the *number* of appointments with different durations plus a greedy comparison. For max *count*, earliest-finish greedy is also optimal; DP strictly beats earliest-finish greedy for max *total duration*. Both are demonstrated in `Q15_AppointmentScheduleDP.java`.

## Question Status Table

| Q# | Set / Task | Type | File | Status |
|---|---|---|---|---|
| Q1 | Set 1, Task 1 — Order linear vs binary search (50,000 rows) | Java program + explanation | `src/Q01_OrderSearchBenchmark.java` | assumed (synthetic `orders.csv`) |
| Q2 | Set 1, Task 2 — O(n^2) vs O(n log n) vs built-in sort (10,000 rows) + 3-pass trace | Java program + trace + explanation | `src/Q02_OrderSortComparison.java` | done |
| Q3 | Set 1, Task 3 — Duplicate orders within same minute (hash structure) | Java program + explanation | `src/Q03_DuplicateOrderDetector.java` | done |
| Q4 | Set 1, Task 4 — Custom Stack/Queue vs built-in equivalents | Java program + comparison | `src/Q04_OrderStackAndQueue.java` | done |
| Q5 | Set 1, Task 5 — Refund min coins (Greedy vs DP + failing set) | Java program + explanation | `src/Q05_RefundCoinsGreedyVsDP.java` | done |
| Q6 | Set 2, Task 1 — Binary vs linear search comparisons (100,000 IDs) | Java program + comparison table | `src/Q06_TransactionSearchComparisons.java` | assumed (synthetic `transactions.csv`) |
| Q7 | Set 2, Task 2 — Statement sort (Insertion & Merge) + stability | Java program + explanation | `src/Q07_StatementSortStability.java` | done |
| Q8 | Set 2, Task 3 — Duplicate postings within 60s + justification | Java program + explanation | `src/Q08_DuplicatePostingDetector.java` | done |
| Q9 | Set 2, Task 4 — Bank Queue & Stack without library collections | Java program | `src/Q09_BankQueueAndStack.java` | done |
| Q10 | Set 2, Task 5 — Divide-and-Conquer min/max vs brute-force scan | Java program + comparison | `src/Q10_TransactionMinMaxDnC.java` | done |
| Q11 | Set 3, Task 1 — Patient search benchmark (1,000 lookups on 20,000 rows) | Java program + explanation | `src/Q11_PatientSearchBenchmark.java` | assumed (synthetic `patients.csv`) |
| Q12 | Set 3, Task 2 — Appointment sort (Selection vs Quick Sort, swaps & time) | Java program + trace + explanation | `src/Q12_AppointmentSortComparison.java` | done |
| Q13 | Set 3, Task 3 — Double-booked slot detection + why list scan fails | Java program + explanation | `src/Q13_DoubleBookingDetector.java` | done |
| Q14 | Set 3, Task 4 — Walk-in Queue & recent-patients Stack from scratch | Java program | `src/Q14_HospitalQueueAndStack.java` | done |
| Q15 | Set 3, Task 5 — Doctor shift scheduling (DP vs Greedy) | Java program + explanation | `src/Q15_AppointmentScheduleDP.java` | assumed (unweighted + weighted bonus) |

## Folder Layout
```text
day01/
  README.md
  ANSWERS.md
  STUDY_GUIDE.md   (local only, ignored via .gitignore)
  data/
    GenerateData.java
    orders.csv           (50,000 sorted retail orders with known duplicates)
    transactions.csv     (100,000 sorted txn IDs with unsorted timestamps & known duplicates)
    patients.csv         (20,000 unique sorted patient records)
    appointments.csv     (20,003 appointment rows including 3 guaranteed double-bookings)
  src/
    Q01_*.java ... Q15_*.java
  output/
    q01.txt ... q15.txt
```

## How to Compile and Run (Windows PowerShell 5.1, JDK 25)

Run from the workspace root folder (`Hexaware Assignemnts`):

### 1. (Optional) Regenerate the deterministic synthetic CSV datasets
```powershell
java day01/data/GenerateData.java
```

### 2. Compile all 15 assignment programs
```powershell
New-Item -ItemType Directory -Force -Path day01/bin | Out-Null
javac -d day01/bin day01/src/*.java
```

### 3. Run any single program (example: Q01)
```powershell
java -cp day01/bin Q01_OrderSearchBenchmark
```
Programs that load CSV files accept an optional CSV path argument (for example, `java -cp day01/bin Q01_OrderSearchBenchmark path\to\orders.csv`) and automatically search `data/` or `day01/data/` when no argument is given.

### 4. Run all 15 programs and save outputs to `day01/output/`
```powershell
$utf8 = New-Object System.Text.UTF8Encoding $false
Get-ChildItem day01/src/Q*.java | Sort-Object Name | ForEach-Object {
  $cls = $_.BaseName
  $num = $cls.Substring(1, 2)
  $out = & java -cp day01/bin $cls | Out-String
  [System.IO.File]::WriteAllText((Join-Path (Resolve-Path 'day01/output') "q$num.txt"), $out, $utf8)
  Write-Output "Ran $cls -> day01/output/q$num.txt"
}
```
