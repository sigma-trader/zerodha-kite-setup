# HoraStack Swing Trading & Quantitative Concepts Guide

**Purpose:** A concise, strictly essential reference merging trading mechanics, price action, and quantitative math concepts—with **zero coding or application setup**.  
**Current Progress:** Module 1 (Data & Arithmetic Mean) Completed — Next: Module 2 (Simple Moving Average).

---

## Module 1: Data, Observations & Arithmetic Mean ✅ *(Completed)*
* **Core Concepts:** Data, dataset, single observation, sample size (`n`), and arithmetic mean (`Sum / n`).
* **Market Application:** Summarizing closing prices over a fixed window to see where price sits relative to its recent average.

---

## Module 2: Moving Averages (SMA & EMA)
* **Simple Moving Average (SMA):** How a fixed-size rolling window drops the oldest closing price and adds the newest one to track the underlying trend.
* **Exponential Moving Average (EMA):** Why equal weights react slowly, how the smoothing multiplier `k = 2 / (period + 1)` works, and why giving higher weight to recent prices helps catch trend shifts faster.
* **Trend Filtering:** Using key benchmarks (such as the 20-day EMA for short-term swings and 50/200-day SMAs for broader trend health) to avoid trading against the main trend.

---

## Module 3: Volatility, Dispersion & Bollinger Bands
* **Variance & Standard Deviation:** Measuring how widely daily prices spread out around their average—high standard deviation signals high volatility, while low standard deviation signals calm consolidation.
* **Average True Range (ATR):** Measuring true daily price movement (including overnight gaps) to gauge how far a stock normally moves in a day.
* **Bollinger Bands:** Building a middle moving average band with upper and lower bands set at `±2 standard deviations` to spot volatility squeezes (tight bands before a big move) and overextended price stretches.

---

## Module 4: Momentum & Normalization (RSI)
* **Why Normalization Matters:** Comparing a ₹150 stock and a ₹1,500 stock on a standardized `0 to 100` scale.
* **Relative Strength Index (RSI):** Comparing average upward gains against average downward losses over a lookback period (typically 14 days).
* **Practical Reading:** Spotting overbought zones (`> 70`) where late buyers risk profit-booking, and healthy pullback zones (`40–50`) inside an existing uptrend.

---

## Module 5: Market Structure, Price Action & Trend Slope
* **Candlesticks & Volume:** Reading open, high, low, close (OHLC) alongside volume—understanding why breakouts backed by strong volume carry institutional conviction while low-volume spikes often fail.
* **Local Minima & Maxima:** Identifying swing highs (peaks) and swing lows (valleys) to map out geometric support (floors) and resistance (ceilings).
* **Linear Regression Slope:** Fitting a straight line of best fit across a recent window (e.g., 10 days) to measure whether trend direction is positive, negative, or flat.

---

## Module 6: High-Probability Swing Setups & Trade Lifecycle
* **Setup 1 — The Trend Pullback:** Entering an established uptrend when price pulls back calmly on low volume to a rising 20 EMA or prior support zone, then bounces on fresh buying volume.
* **Setup 2 — Consolidation Breakout:** Entering when a stock trades in a tight sideways range (volatility squeeze) and breaks above resistance on a clear volume surge.
* **Entry Discipline:** Avoiding Day-2/Day-3 emotional chasing after a stock has already jumped 15%–20% in a single day.
* **Exit & Trade Management:** Planning pre-defined exit rules—booking partial profits into strength, moving stop-losses to breakeven ("free roll"), and using trailing stop-losses to protect gains.

---

## Module 7: Risk Mathematics, Position Sizing & Indian Market Rules
* **The 1%–2% Risk Rule:** Capping maximum loss on any single trade at 1% to 2% of total trading capital.
* **Exact Position Sizing Formula:** `Quantity = Max Rupee Risk / (Entry Price - Stop-Loss Price)`.
* **Risk-to-Reward (R:R) & Expectancy:** Targeting at least `1:2` or `1:3` R:R so a 35%–40% win rate still yields net long-term profits.
* **Portfolio Correlation Risk:** Treating multiple stocks moving on the same sector/news catalyst as one combined risk exposure rather than independent bets.
* **Indian Market Mechanics & Costs:** Understanding T+1 delivery settlement, DP charges on demat sells, STT, and flat **20% Short-Term Capital Gains (STCG)** tax (plus cess) on profits held under 12 months.

---

## Recommended Study Order (Concept-Only Track)
1. **Week 1:** Module 7 (Risk Math, Position Sizing & R:R) + Module 2 (SMA & EMA).
2. **Week 2:** Module 5 (Support/Resistance, Volume & Trend Slope) + Module 6 (Swing Setups & Entry/Exit Discipline).
3. **Week 3:** Module 3 (Standard Deviation, ATR & Bollinger Bands) + Module 4 (RSI & Momentum).
