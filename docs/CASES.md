# Cases

This build supports Cases on Minecraft 1.21.1 with NeoForge. Open a ProjectE Transmutation Table or Tablet, select **Gambling → Cases**, choose a difficulty and place an EMC wager. The items on the reel are visual markers. The server settles the round in EMC before the reel stops.

| Item | Easy multiplier · chance | Medium multiplier · chance | Hard multiplier · chance |
| --- | ---: | ---: | ---: |
| Copper Ingot | 0.50× · 43.950% | 0.25× · 37.864% | 0.00× · 25.491% |
| Iron Ingot | 0.75× · 25.40% | 0.50× · 31.10% | 0.25× · 46.00% |
| Gold Ingot | 1.00× · 15.00% | 1.00× · 15.00% | 0.75× · 12.00% |
| Diamond | 1.50× · 8.00% | 2.00× · 9.953% | 2.50× · 12.512% |
| Emerald | 2.50× · 4.966% | 4.00× · 4.482% | 6.00× · 3.00% |
| Netherite Ingot | 5.00× · 2.482% | 10.00× · 1.50% | 20.00× · 0.896% |
| Nether Star | 25.00× · 0.20% | 50.00× · 0.10% | 100.00× · 0.10% |
| Triple Nether Star (Supreme) | 75.00× · 0.002% | 150.00× · 0.001% | 300.00× · 0.001% |
| **Theoretical RTP** | **98.00%** | **98.00%** | **98.00%** |
| **Chance of profit** | **15.650%** | **16.036%** | **16.509%** |

Each difficulty uses 100,000 equally likely tickets. The probability-weighted sum of its payout multipliers gives the theoretical return before rounding. Payouts round down to whole EMC and the net result subtracts the wager. A 1.00× result returns the wager in full.

**Possible Drops** shows the items and multipliers for the selected difficulty. In **History**, hover over a Cases round to view the item, difficulty, wager, payout, net result, and completion time. **Statistics** supports the Cases filter and includes these rounds in **All**.

The server's wager limits apply. Cases uses the fixed tables above and its own multiplier ranges. The shared multiplier cap for Crash and Roulette does not apply to Cases. Server owners can disable it with `casesEnabled = false` in the world configuration.
