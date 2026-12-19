# HoraStack Swing Trading & Java Quant Master Curriculum

> **Project Goal:** Build a disciplined, rule-based swing trading workflow and a **Java + Spring Boot + Zerodha Kite Connect** engine (**HoraStack**).
> **Design Philosophy:** Strictly focused on high-impact concepts for a busy software engineer. No fluff, no academic filler—only the math, market rules, and Java engineering needed to trade safely and build your system.

---

## Progress Tracker
- [x] **Module 1 (Day 1):** Data, Observations & Arithmetic Mean *(Completed — 3/3 Score)*
- [ ] **Module 2 (Day 2):** Simple Moving Average (SMA) & Trend Filters *(Up Next)*
- [ ] **Module 3 (Day 3):** Exponential Moving Average (EMA) & Smoothing
- [ ] **Module 4:** Volatility Math (Standard Deviation, ATR & Bollinger Bands)
- [ ] **Module 5:** Momentum Normalization (RSI) & Swing Setups (Price Action + Volume)
- [ ] **Module 6:** Financial Risk Math, Position Sizing & Indian Market Rules
- [ ] **Module 7:** HoraStack Spring Boot + Kite Connect Architecture & Scanner

---

## Phase 1: Market Rules & Financial Risk Math *(Must Master Before Coding)*

### 1.1 Indian Delivery (CNC) & Tax Mechanics
- **T+1 Settlement:** Delivery shares credit to your demat account the next working day. Selling from holdings requires CDSL TPIN or DDPI authorization.
- **Transaction Friction:** Factor in **0.1% STT** on buy and sell sides, exchange/SEBI fees, and **~₹15–₹20 DP charges** per scrip sold.
- **Short-Term Capital Gains (STCG) Tax:** Profits booked within 12 months are taxed at a flat **20%** (plus surcharge and 4% cess).

### 1.2 Position Sizing & The 3R Rule
- **Max Risk Per Trade (`1R`):** Never risk more than **1% to 2%** of your total trading capital on a single trade.
- **Position Size Formula:**
  $$	ext{Quantity} = \left\lfloor rac{	ext{Max Risk in ₹}}{	ext{Entry Price} - 	ext{Stop Loss Price}} ightfloor$$
- **Minimum Reward-to-Risk (`1:2` or `1:3`):** Only take trades where the realistic target is at least **2x to 3x** your stop-loss distance. At a 1:3 R:R, a 35% win rate is profitable.
- **Positive Mathematical Expectancy:**
  $$	ext{Expectancy} = (	ext{Win Rate} 	imes 	ext{Average Win}) - (	ext{Loss Rate} 	imes 	ext{Average Loss})$$
- **Portfolio Heat & Correlation:** Treat stocks moving on the same sector catalyst (e.g., two IT/cybersecurity stocks) as a single combined bet so one news reversal cannot hit your whole portfolio.

---

## Phase 2: Core Quantitative Math & Technical Indicators

### 2.1 Moving Averages (Trend Direction)
- **Simple Moving Average (SMA):** Equal-weighted mean over a rolling window of $n$ closing prices (`20 SMA`, `50 SMA`, `200 SMA`). Used to filter overall trend direction.
- **Exponential Moving Average (EMA):** Weighted moving average giving higher importance to recent candles using multiplier $k = rac{2}{	ext{period} + 1}$.
  $$	ext{EMA}_{	ext{today}} = (	ext{Price}_{	ext{today}} 	imes k) + (	ext{EMA}_{	ext{yesterday}} 	imes (1 - k))$$
- **Key Swing Benchmarks:** `20 EMA` for short-term pullback entries; `50 EMA` and `200 SMA` for medium- and long-term trend confirmation.

### 2.2 Volatility & Dispersion (Stop-Loss Sizing)
- **Standard Deviation ($\sigma$):** Measures how tightly or widely closing prices spread around their mean.
- **Bollinger Bands:** Middle band (`20 SMA`) with upper and lower bands at $\pm 2\sigma$. Useful for spotting volatility squeezes (low $\sigma$ before big breakouts) rather than blindly selling upper-band touches.
- **Average True Range (ATR):** Measures average daily high-to-low price range (including overnight gaps). Setting stops at `1.5x to 2x ATR` prevents normal market noise from shaking you out.

### 2.3 Momentum & Normalization (Cross-Stock Comparison)
- **Why Normalize?** Raw rupee prices cannot be compared across a ₹150 stock and a ₹1,500 stock. Indicators must be scaled to a standard range.
- **Relative Strength Index (RSI — 14-Period):** Bounded on a `0–100` scale comparing average gains vs. average losses.
  - **Swing Use:** Look for pullbacks into the **40–50 zone** during an uptrend rather than chasing overextended spikes above 75–80.

### 2.4 Price Action, Volume & Algorithmic Geometry
- **Support & Resistance (Local Extrema):** Mathematically defined as local maxima (swing highs) and local minima (swing lows) within an $N$-candle rolling window.
- **Volume Confirmation:** Valid breakouts require **1.5x to 2x** the 20-day average volume; low-volume breakouts often fail.
- **Linear Regression Slope (10-Day / 20-Day):** Fitting a straight line $y = mx + c$ to closing prices quantifies trend steepness ($m > 0$ uptrend, $m pprox 0$ sideways, $m < 0$ downtrend).

---

## Phase 3: High-Probability Swing Setups (Rule-Based)

### Setup A: Trend Pullback (Low Risk, High R:R)
1. Stock is trading above its rising `50 EMA` and `200 SMA`.
2. Price pulls back over 3–7 days to touch the rising `20 EMA` on **declining volume**.
3. Enter on the first bullish reversal candle closing above the prior day's high; place stop-loss below the pullback swing low.

### Setup B: Consolidation Breakout (Momentum)
1. Stock forms a tight multi-week price range (low Bollinger Band width / contracting ATR) below a clear resistance level.
2. Price closes decisively above resistance with **> 1.8x average volume**.
3. Enter near the close or on a minor retest; avoid chasing stocks that have already spiked 15%+ in a single session.

---

## Phase 4: Java + Spring Boot + Kite Connect Architecture

### 4.1 Core Domain Entities & Precision
- Use `BigDecimal` (with explicit `RoundingMode.HALF_UP`) for prices, capital, and P&L calculations; `double` is acceptable only for intermediate indicator math like EMA/RSI.
- **Core Entities:** `Candle` (OHLCV + timestamp), `TradePlan` (entry, stopLoss, target, calculatedQty, riskAmount), `TradeJournalEntry` (actual entry/exit, charges, net P&L, `R` multiple).

### 4.2 Spring Boot Service Modules
1. **Auth & Session Service:** Automates daily Kite Connect `request_token` exchange for `access_token` and caches it securely.
2. **Market Data & Indicator Engine:**
   - Pulls daily historical candles via `KiteConnect.getHistoricalData()`.
   - Implements rolling window calculations (`SMA`, `EMA`, `ATR`, `RSI`, `20-day Avg Volume`) as clean, unit-tested pure Java functions.
3. **EOD Scanner (`@Scheduled` at 3:45 PM IST):**
   - Filters Nifty 500 stocks against Setup A and Setup B criteria.
   - Pushes formatted trade setups (including pre-calculated exact share quantity) to your **Telegram bot**.
4. **Pre-Trade Risk Interceptor:**
   - Validates every order before calling Kite API: blocks trades if `riskAmount > 2% of capital`, `R:R < 2.0`, or sector exposure exceeds limits.
5. **GTT & Execution Service:**
   - Places CNC delivery orders with human-in-the-loop approval and automatically registers matching Kite **GTT OCO (Stop-Loss + Target)** orders.

---

## Teaching & Continuity Protocol
- **Format:** Theory → Everyday Analogy → Step-by-Step Math → Stock Market Example → Pure Java Implementation → Short Practice Exercises.
- **Next Lesson Ready:** **Module 2 (Day 2) — Simple Moving Average (SMA) & Java Rolling Window Implementation**.

---
*Disclaimer: This curriculum is for educational and software-engineering purposes. Indicators are analytical tools, not guaranteed profit signals. Always validate strategies with historical backtesting, realistic transaction costs, and paper trading before deploying live capital.*
