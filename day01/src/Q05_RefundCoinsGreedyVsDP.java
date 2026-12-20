import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Day 1 - Set 1, Task 5 (Q5):
 * Computes the minimum number of notes/coins for a refund amount using:
 *   1. Greedy approach (always take the largest coin that fits)
 *   2. Dynamic Programming (bottom-up optimal substructure)
 * Also proves Greedy fails on non-canonical denominations {1, 3, 4} for amount 6.
 */
public class Q05_RefundCoinsGreedyVsDP {

    static class CoinResult {
        final boolean possible;
        final int count;
        final List<Integer> coinsUsed;

        CoinResult(boolean possible, int count, List<Integer> coinsUsed) {
            this.possible = possible;
            this.count = count;
            this.coinsUsed = coinsUsed;
        }

        @Override
        public String toString() {
            if (!possible) {
                return "IMPOSSIBLE (no exact combination)";
            }
            return count + " coin(s)/note(s) -> " + coinsUsed;
        }
    }

    // Greedy works cleanly for canonical currency sets (like INR/USD),
    // taking as many of the largest denomination as fit before moving smaller.
    public static CoinResult greedyChange(int[] denominations, int amount) {
        if (amount < 0 || denominations == null || denominations.length == 0) {
            return new CoinResult(false, -1, new ArrayList<Integer>());
        }
        if (amount == 0) {
            return new CoinResult(true, 0, new ArrayList<Integer>());
        }
        int[] sorted = Arrays.copyOf(denominations, denominations.length);
        Arrays.sort(sorted);

        List<Integer> used = new ArrayList<>();
        int remaining = amount;
        for (int i = sorted.length - 1; i >= 0; i--) {
            int coin = sorted[i];
            if (coin <= 0) {
                continue;
            }
            while (remaining >= coin) {
                used.add(coin);
                remaining -= coin;
            }
        }
        if (remaining != 0) {
            return new CoinResult(false, -1, new ArrayList<Integer>());
        }
        return new CoinResult(true, used.size(), used);
    }

    // Bottom-up DP guarantees the true minimum count for ANY positive denomination set.
    // dp[a] = fewest coins needed to make amount a; chosenCoin[a] records the coin picked.
    public static CoinResult dpChange(int[] denominations, int amount, boolean printTable) {
        if (amount < 0 || denominations == null || denominations.length == 0) {
            return new CoinResult(false, -1, new ArrayList<Integer>());
        }
        if (amount == 0) {
            return new CoinResult(true, 0, new ArrayList<Integer>());
        }

        int impossible = amount + 1; // Safe sentinel larger than any valid coin count
        int[] dp = new int[amount + 1];
        int[] chosenCoin = new int[amount + 1];
        Arrays.fill(dp, impossible);
        dp[0] = 0;

        for (int a = 1; a <= amount; a++) {
            for (int coin : denominations) {
                if (coin > 0 && coin <= a && dp[a - coin] + 1 < dp[a]) {
                    dp[a] = dp[a - coin] + 1;
                    chosenCoin[a] = coin;
                }
            }
        }

        if (printTable) {
            System.out.print("  Amount (a)    : ");
            for (int a = 0; a <= amount; a++) {
                System.out.printf("%4d", a);
            }
            System.out.println();
            System.out.print("  Min coins dp  : ");
            for (int a = 0; a <= amount; a++) {
                System.out.printf("%4s", dp[a] == impossible ? "INF" : String.valueOf(dp[a]));
            }
            System.out.println();
            System.out.print("  Last coin     : ");
            for (int a = 0; a <= amount; a++) {
                System.out.printf("%4s", a == 0 || dp[a] == impossible ? "-" : String.valueOf(chosenCoin[a]));
            }
            System.out.println();
        }

        if (dp[amount] == impossible) {
            return new CoinResult(false, -1, new ArrayList<Integer>());
        }

        // Backtrack chosenCoin[] from amount down to 0 to list the actual coins used
        List<Integer> used = new ArrayList<>();
        int curr = amount;
        while (curr > 0) {
            int c = chosenCoin[curr];
            used.add(c);
            curr -= c;
        }
        return new CoinResult(true, dp[amount], used);
    }

    public static void main(String[] args) {
        System.out.println("=== Q05: Refund Notes/Coins - Greedy vs Dynamic Programming ===");

        // Part A: Standard INR currency denominations (canonical - Greedy IS optimal)
        int[] inrDenominations = { 500, 200, 100, 50, 20, 10, 5, 2, 1 };
        int refundAmount = 1388;
        System.out.println();
        System.out.println("Part A - Standard INR Denominations " + Arrays.toString(inrDenominations)
                + ", Refund = " + refundAmount);
        CoinResult gInr = greedyChange(inrDenominations, refundAmount);
        CoinResult dInr = dpChange(inrDenominations, refundAmount, false);
        System.out.println("  Greedy : " + gInr);
        System.out.println("  DP     : " + dInr);

        // Part B: Non-canonical denominations where Greedy FAILS
        int[] trickyDenominations = { 1, 3, 4 };
        int trickyAmount = 6;
        System.out.println();
        System.out.println("Part B - Greedy Failure Counterexample " + Arrays.toString(trickyDenominations)
                + ", Refund = " + trickyAmount);
        CoinResult gTricky = greedyChange(trickyDenominations, trickyAmount);
        CoinResult dTricky = dpChange(trickyDenominations, trickyAmount, true);
        System.out.println("  Greedy : " + gTricky + "  <-- SUBOPTIMAL!");
        System.out.println("  DP     : " + dTricky + "  <-- OPTIMAL!");

        // Part C: Second counterexample ({1, 6, 10} for 12)
        int[] tricky2 = { 1, 6, 10 };
        int amount2 = 12;
        System.out.println();
        System.out.println("Part C - Another Counterexample " + Arrays.toString(tricky2)
                + ", Refund = " + amount2);
        System.out.println("  Greedy : " + greedyChange(tricky2, amount2));
        System.out.println("  DP     : " + dpChange(tricky2, amount2, false));

        // Edge-case validation
        System.out.println();
        System.out.println("Edge-Case Validation:");
        System.out.println("  Amount = 0                -> " + dpChange(inrDenominations, 0, false));
        System.out.println("  Negative amount (-10)     -> " + dpChange(inrDenominations, -10, false));
        System.out.println("  Empty denominations       -> " + dpChange(new int[0], 10, false));
        System.out.println("  Impossible {2,4} for 3    -> " + dpChange(new int[] { 2, 4 }, 3, false));

        System.out.println();
        System.out.println("Complexity (d = number of denominations, A = refund amount):");
        System.out.println("  Greedy : O(d log d) time (sorting), O(d) space - fails on non-canonical coin sets.");
        System.out.println("  DP     : O(A * d) time, O(A) space - always finds the true minimum.");
    }
}
