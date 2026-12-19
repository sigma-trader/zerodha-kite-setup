# Swing Trading & Algorithmic System Roadmap (Java + Spring Boot + Kite Connect)

A structured curriculum covering **prerequisite market fundamentals**, **active swing trading execution**, and **Spring Boot algorithmic automation** tailored for Indian equity markets (NSE/BSE).

---

## Part 1: Prerequisites (Foundational Knowledge)
*Master these concepts before scaling capital or automating order placement.*

### 1. Indian Market Mechanics & Settlement
- [ ] **Order Types:** Market, Limit, Stop-Loss Limit (`SL-L`), Stop-Loss Market (`SL-M`), and Good Till Triggered (`GTT` / `OCO`).
- [ ] **Product Codes:** Delivery (`CNC` - Cash and Carry) vs. Intraday (`MIS` - Margin Intraday Square-off).
- [ ] **Settlement & Depository Rules:** T+1 rolling settlement, CDSL/NSDL demat credit timelines, DDPI vs. TPIN authorization for sell orders.
- [ ] **Transaction Costs & Taxes:** Brokerage, STT (0.1% on delivery buy/sell), exchange transaction charges, SEBI turnover fees, GST, stamp duty, DP charges (~₹15–₹20 per scrip), and Short-Term Capital Gains (`STCG` at 20% + cess).

### 2. Risk Management & Position Sizing (The Core Engine)
- [ ] **The 1%–2% Risk Rule:** Never risk more than 1%–2% of total trading capital on a single trade setup.
- [ ] **Position Sizing Formula:** `Quantity = Max Rupee Risk / (Entry Price - Stop-Loss Price)`.
- [ ] **The 3R Rule (Risk-to-Reward):** Only take trades offering a minimum 1:2 or 1:3 risk-to-reward ratio.
- [ ] **Portfolio Heat & Correlation:** Capping total open risk across all active positions (e.g., max 6%–8% total portfolio heat) and avoiding over-concentration in correlated sectors (e.g., holding multiple IT/cybersecurity stocks simultaneously).

### 3. Price Action & Chart Reading Basics
- [ ] **Candlestick Anatomy:** Open, High, Low, Close (`OHLC`), body-to-wick ratios, rejection wicks, and engulfing candles.
- [ ] **Market Structure:** Identifying uptrends (Higher Highs & Higher Lows), downtrends, and sideways consolidation bases.
- [ ] **Support & Resistance:** Horizontal supply/demand zones, breakout retests, and psychological round numbers.
- [ ] **Volume Analysis:** Distinguishing genuine institutional breakouts (2x+ above 20-day average volume) from low-volume fakeouts.

---

## Part 2: Active Swing Trading Skills (Execution & Strategy)
*Daily and weekly routines for finding, entering, and managing multi-day trades.*

### 4. Technical Indicators (Keep It Minimal)
- [ ] **Moving Averages:** 20 EMA (short-term momentum), 50 SMA (medium-term trend), and 200 SMA (long-term institutional trend filter).
- [ ] **Relative Strength Index (RSI):** Identifying momentum strength (`RSI > 60` in uptrends) rather than blindly shorting "overbought" stocks.
- [ ] **Average True Range (ATR):** Using 14-day ATR to set volatility-adjusted stop-losses (`1.5x ATR` below entry) so normal noise does not trigger early exits.

### 5. High-Probability Swing Setups
- [ ] **Breakout From Tight Consolidation:** Entering when a stock breaks above multi-week resistance on heavy volume after forming narrow-range candles.
- [ ] **First Pullback to 20 EMA:** Buying the first low-volume dip back to the rising 20-day EMA after an initial strong impulse move (avoiding Day-2 chasing).
- [ ] **Earnings & Catalyst Momentum (PEAD):** Trading post-earnings or sector-catalyst moves with strict invalidation levels.

### 6. Trade Management & Journaling
- [ ] **Trailing Stop-Losses:** Moving stop-loss to breakeven ("free roll") once a trade reaches `+1R` or `+1.5R`.
- [ ] **Partial Profit Booking:** Selling 50% at `2R` to lock in gains and trailing the remaining 50% using the 10 EMA or 20 EMA.
- [ ] **Trade Journaling Metrics:** Tracking Win Rate (%), Average Win (₹ / R), Average Loss (₹ / R), Expectancy, and Maximum Drawdown across batches of 20–30 trades.

---

## Part 3: Algorithmic Swing System (Java + Spring Boot + Kite Connect)
*Translating proven manual rules into your existing Spring Boot + Telegram skeleton.*

### 7. Kite Connect API & Session Architecture
- [ ] **Authentication Flow:** Automating daily `request_token` to `access_token` exchange and secure token persistence in Redis/PostgreSQL.
- [ ] **Rate Limiting & Resilience:** Handling Kite API rate limits (3 requests/sec for historical data, 10 requests/sec for orders) using Resilience4j or Bucket4j.
- [ ] **Instrument Master Sync:** Daily `@Scheduled` job at 8:30 AM IST to download and cache NSE `instrument_token` mappings.

### 8. Market Scanner & Alert Engine
- [ ] **Historical OHLCV Pipeline:** Fetching daily candles for Nifty 500 stocks via `KiteConnect.getHistoricalData()`.
- [ ] **Java Indicator Calculations:** Implementing EMA, SMA, RSI, ATR, and volume-spike filters using `ta4j` (Technical Analysis for Java) or custom math services.
- [ ] **Telegram Trade Cards:** Formatting automated 4:00 PM EOD alerts with Entry, Stop-Loss, Target, ATR, and exact share quantity based on your capital settings.

### 9. Semi-Automated Execution & GTT Management
- [ ] **Pre-Trade Risk Interceptor:** A Spring service that rejects any order violating max risk per trade, sector correlation caps, or daily loss limits.
- [ ] **Order + GTT OCO Workflow:** Placing CNC limit/market orders and automatically attaching Kite `GTT` (One Cancels Other) stop-loss and target triggers.
- [ ] **SEBI Compliance & Safety:** Keeping human-in-the-loop approval (e.g., confirming via Telegram inline button or local dashboard) and building a master kill-switch endpoint.

---

## Suggested 12-Week Learning Schedule
- **Weeks 1–3:** Master Part 1 (Position sizing, 3R math, journal every manual trade).
- **Weeks 4–6:** Master Part 2 (Practice 1–2 setups manually with small capital; refine entry timing).
- **Weeks 7–9:** Build Part 3 Modules 7 & 8 (EOD scanner + Telegram alerts in Spring Boot).
- **Weeks 10–12:** Build Part 3 Module 9 (Risk interceptor, GTT automation, and automated P&L database).
