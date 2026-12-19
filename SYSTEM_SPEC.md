# SYSTEM_SPEC.md — NSE Quantitative Swing Trading Engine
**Tech Stack:** Java 17+ | Spring Boot 3.x | Maven | Zerodha Kite Connect v3 Java SDK (`com.zerodhatech.kiteconnect`) | Apache Commons Math 3 | Bucket4j

---

## 0. Anti-Hallucination & Coding Guardrails for AI
When generating code for this repository, strictly adhere to these rules:
1. **NO Invented SDK Methods:** Only use verified methods from `com.zerodhatech.kiteconnect.KiteConnect` (e.g., `getInstruments("NSE")`, `getHistoricalData(...)`, `getHoldings()`, `getPositions()`, `getMargins("equity")`, `placeOrder(...)`, `modifyOrder(...)`, `cancelOrder(...)`, `placeGTT(...)`, `modifyGTT(...)`, `getGTTs()`). Do NOT invent wrapper methods that do not exist in the official `javakiteconnect` library.
2. **NO Look-Ahead Bias:** Every calculation at bar index `t` must strictly use data from indices `0` through `t`. Never access `t + 1` or full-series `mean()`/`std()` during signal generation.
3. **Long-Only Cash Equity Enforcement:** Overnight short-selling of equities is illegal for retail traders in India. All strategy forecasts MUST be clamped to `[0.0, 20.0]`. Never generate `SELL` orders unless `currentHoldingQty > 0` (closing/reducing an existing long position).
4. **Precision:** Use `double` for internal statistical/EWMA calculations and `BigDecimal` (rounded to `0.05` tick size via `RoundingMode.HALF_UP`) only when constructing final Kite `OrderParams` or `GTTParams` prices.
5. **Determinism & Testability:** All services must inject a `Clock` bean (`java.time.Clock`) instead of calling `LocalDate.now()` or `LocalDateTime.now()` directly so backtests and unit tests can replay historical dates deterministically.

---

## 1. Package Architecture (`com.sigmatrader.kite`)
Organize all code cleanly into these packages:
- `config/` — `KiteConfig`, `RateLimiterConfig` (Bucket4j), `TradingProperties` (`@ConfigurationProperties(prefix = "trading")`).
- `domain/` — Immutable Java `record` types: `Candle`, `InstrumentMeta`, `RuleForecast`, `CombinedForecast`, `SubsystemPosition`, `TargetPosition`, `TradeInstruction`, `PortfolioState`.
- `data/` — `InstrumentCacheService`, `KiteHistoricalDataService`, `DataSanitizer`.
- `alpha/` — `ForecastRule` (interface), `MinerviniStage2Filter`, `VcpDetector`, `EwmacRule`, `MeanReversionPullbackRule`, `ForecastCombiner`.
- `risk/` — `VolatilityService`, `RiskTargetService`, `PositionSizingService`, `CostGuardrailService`, `RiskGuardService` (CPPI & trailing stops).
- `portfolio/` — `SectorHandcraftAllocator`, `PortfolioManager` (IDM, 1% ADV cap, 10% position inertia).
- `execution/` — `KiteOrderRouter`, `GttStopManager`, `TradingScheduler` (cron jobs).
- `backtest/` — `BacktestEngine`, `PerformanceMetrics` (Sharpe, Skew, MaxDD, Monte Carlo p-value).

---

## 2. Zerodha Kite Connect v3 Integration & Rate Limits

### 2.1 Session & Token Lifecycle
- Kite `access_token` expires daily at **06:00 AM IST** (`Asia/Kolkata`).
- Maintain an `AtomicBoolean sessionValid` flag. Before any scheduled job runs, call `kiteConnect.getMargins("equity")`. If a `TokenException` (`403`) is thrown, set `sessionValid = false`, abort execution, and log a `CRITICAL` alert.

### 2.2 Rate Limiting (Bucket4j)
Create separate `io.github.bucket4j.Bucket` beans:
- **`historicalBucket`:** Capacity `3`, refill `2` tokens per `1 second` (strictly below Kite's 3 req/sec hard limit to avoid `429 TooManyRequestsException`).
- **`orderBucket`:** Capacity `10`, refill `8` tokens per `1 second` (below Kite's 10 req/sec limit).
- **`quoteBucket`:** Capacity `1`, refill `1` token per `1 second` (batch up to 500 symbols per `getLTP()` / `getQuote()` call).
- **Retry Policy:** On `NetworkException` or `429`, retry up to 3 times with exponential backoff (`500ms`, `1000ms`, `2000ms`). Never retry `OrderException` or `InputException`.

### 2.3 Instrument & Order Constants
- **Exchange:** `"NSE"`
- **Product:** `Constants.PRODUCT_CNC` (`"CNC"` — Cash and Carry delivery)
- **Order Type:** `Constants.ORDER_TYPE_LIMIT` (`"LIMIT"`) with a marketable buffer (`LTP * 1.002` for BUY, `LTP * 0.998` for SELL, rounded to `0.05` tick size) to avoid fat-finger slippage on midcaps while ensuring fills.
- **Validity:** `Constants.VALIDITY_DAY` (`"DAY"`)
- **Tick Size:** `0.05` INR for all NSE equities above ₹1.

---

## 3. Data Pipeline & Sanitization (`data/`)

### 3.1 Historical Data Requirements
- Fetch at least **300 trading days** (~450 calendar days) of `"day"` interval candles per symbol so `SMA_200` (plus 22-day slope lookback) and `EWMAC(64, 256)` warm up completely.
- Always fetch `"INDIA VIX"` (`instrument_token = 264969` on NSE) alongside the stock universe.

### 3.2 `DataSanitizer` Validation Rules
Before passing any `List<Candle>` to indicators:
1. **Sort:** Strictly ascending by `Candle.timestamp()`.
2. **OHLC Integrity:** Drop or throw `DataIntegrityException` if `open <= 0 || high <= 0 || low <= 0 || close <= 0 || high < low || volume < 0`.
3. **Split/Bonus Continuity Check (Chan, *Quantitative Trading* Ch. 3):**
   - Compute `overnightReturn = (close[t] / close[t-1]) - 1.0`.
   - NSE daily price bands are max `±20%` (except F&O stocks on rare days). If `Math.abs(overnightReturn) > 0.25`, flag symbol as `CORP_ACTION_ANOMALY` and exclude from trading for 5 days until verified.
4. **Liquidity & Price Gate (Chan, *Quantitative Trading* Ch. 5):**
   - `ADV_20 = mean(volume[t-19 .. t])`
   - `ADT_20 = ADV_20 * close[t]`
   - **Hard Reject** if `close[t] < 50.0` (penny stock) OR `ADT_20 < 50_000_000.0` (₹5 Crore minimum daily turnover).

---

## 4. Alpha Signals & Forecast Scaling (`alpha/`)
Every rule implements:
```java
public interface ForecastRule {
    String ruleName();
    double calculateForecast(List<Candle> historyUpToT, double dailyPriceVolPct);
}
```
**Contract:** Expected long-run average `|forecast| ≈ 10.0`. Output MUST be clamped to `[0.0, 20.0]`.

### 4.1 Rule 1: Minervini Stage-2 Trend & VCP (`MinerviniVcpRule`)
*(Source: Trade Like a Stock Market Wizard, Ch. 5 pp. 79–80 & Ch. 10 pp. 189–257)*
First evaluate the **8-Point Stage-2 Trend Template** at bar `t`:
1. `close[t] > sma(150, t)` AND `close[t] > sma(200, t)`
2. `sma(150, t) > sma(200, t)`
3. `sma(200, t) > sma(200, t - 22)` (200-SMA rising for at least 1 month)
4. `sma(50, t) > sma(150, t)` AND `sma(50, t) > sma(200, t)`
5. `close[t] > sma(50, t)`
6. `close[t] >= 1.30 * lowestLow(252, t)` (≥ 30% above 52-week low)
7. `close[t] >= 0.75 * highestHigh(252, t)` (within 25% of 52-week high)
8. `rsRating(t) >= 70.0` (Cross-sectional percentile rank `0–100` across the active universe using weighted return: `0.4 * ret_63d + 0.2 * ret_126d + 0.2 * ret_189d + 0.2 * ret_252d`).

- **If ANY of the 8 conditions fails:** Return `0.0` immediately (and optionally act as a hard universe gatekeeper for other momentum rules).
- **If Stage-2 passes, evaluate Volatility Contraction Pattern (VCP):**
  - Scan the last 60 bars for swing highs and swing lows to identify 2 to 4 successive base contractions `C_1, C_2, ..., C_k` where depth `D_i = (Peak_i - Trough_i) / Peak_i`.
  - Verify contraction tightness: `D_k < D_{k-1}` and final contraction `D_k <= 0.12` (`≤ 12%` depth).
  - Verify volume dry-up in final 5 bars before breakout: `mean(volume[t-5 .. t-1]) < 0.65 * smaVolume(50, t)`.
  - **Scoring:**
    - Stage-2 valid, base forming (no breakout yet): `+5.0`
    - Stage-2 valid + VCP tight (`D_k <= 0.12`) + `close[t] > pivotHigh` + `volume[t] >= 1.5 * smaVolume(50, t)`: `+20.0` (Full Breakout Signal).

### 4.2 Rule 2: Carver EWMAC Trend-Following (`EwmacRule`)
*(Source: Systematic Trading, Ch. 7 & Appendix B pp. 329–332)*
Instantiate 4 variations with `(L_fast, L_slow)` and fixed `forecastScalar`:
- `EWMAC(8, 32)` -> `scalar = 5.30`
- `EWMAC(16, 64)` -> `scalar = 3.75`
- `EWMAC(32, 128)` -> `scalar = 2.65`
- `EWMAC(64, 256)` -> `scalar = 1.87`

**Exact Math:**
- `alpha_fast = 2.0 / (L_fast + 1.0)`, `alpha_slow = 2.0 / (L_slow + 1.0)`
- Initialize `ewmaFast[0] = close[0]`, `ewmaSlow[0] = close[0]`, iterate forward to `t`.
- `rawCrossover = ewmaFast[t] - ewmaSlow[t]`
- `priceVolPoints = dailyPriceVolPct * close[t]`
- `rawForecast = (rawCrossover / priceVolPoints) * scalar`
- `return Math.max(0.0, Math.min(20.0, rawForecast))`

### 4.3 Rule 3: Chan Mean-Reversion Pullback (`MeanReversionPullbackRule`)
*(Source: Algorithmic Trading, Ch. 2 pp. 46–48, Ch. 3 pp. 70–72, Ch. 4 p. 93)*
- **Trend Safety Gate:** Require `close[t] > sma(50, t)` (never catch falling knives in downtrends).
- **Ornstein-Uhlenbeck Half-Life (`HL`):**
  - Over trailing `N = 120` bars, run Ordinary Least Squares (OLS) regression: `Δy(i) = λ * y(i-1) + μ + ε`, where `y(i) = close[i]` and `Δy(i) = close[i] - close[i-1]`.
  - If `λ >= 0`, series is not mean-reverting -> return `0.0`.
  - `halfLife = -Math.log(2.0) / λ`.
  - If `halfLife < 5.0 || halfLife > 30.0`, outside swing horizon -> return `0.0`.
- **Bollinger Z-Score Signal:**
  - Set `lookback = (int) Math.round(halfLife)`.
  - `ma = sma(lookback, t)`, `sd = sampleStdDev(lookback, t)`.
  - `zScore = (close[t] - ma) / sd`.
  - If `zScore < -1.0`: `rawForecast = -zScore * 10.0` (e.g., `zScore = -1.5` -> `+15.0`).
  - If `zScore >= -0.2`: `rawForecast = 0.0` (mean reversion complete -> exit).
  - Clamp output to `[0.0, 20.0]`.

### 4.4 Forecast Combination (`ForecastCombiner`)
*(Source: Systematic Trading, Ch. 8 & Appendix D p. 344)*
- Default handcrafted weights `W`:
  - `MinerviniVcpRule`: `0.30`
  - `Ewmac(8, 32)`: `0.10`
  - `Ewmac(16, 64)`: `0.15`
  - `Ewmac(32, 128)`: `0.10`
  - `Ewmac(64, 256)`: `0.10`
  - `MeanReversionPullbackRule`: `0.25`
  - *(Note: Dynamically zero-out weight and renormalize if a rule fails the Cost Speed Limit in Section 5.4).*
- **Forecast Diversification Multiplier (`FDM`):**
  - `FDM = Math.min(2.5, 1.0 / Math.sqrt(W^T * H_rules * W))` where `H_rules` is the pairwise correlation matrix of rule forecasts (negative entries floored at `0.0`). Default static `FDM = 1.35` until 2+ years of live/backtest history is accumulated.
- `combinedForecast = Math.max(0.0, Math.min(20.0, rawWeightedSum * FDM))`

---

## 5. Volatility Targeting, Position Sizing & Cost Guardrails (`risk/`)
*(Source: Systematic Trading, Ch. 9, 10, 12 & Appendix D pp. 345–346)*

### 5.1 Daily Price Volatility (`VolatilityService`)
- Compute daily percentage returns: `r[i] = (close[i] - close[i-1]) / close[i-1]`.
- Use **36-day EWMA** of squared returns (`lambda_vol = 2.0 / (36.0 + 1.0) = 0.05405405`):
  - Initialize `variance[1] = r[1] * r[1]`.
  - For `i = 2 .. t`: `variance[i] = lambda_vol * (r[i] * r[i]) + (1.0 - lambda_vol) * variance[i-1]`.
  - `dailyPriceVolPct = Math.sqrt(variance[t])` (e.g., `0.018` for `1.8%` daily volatility).
  - Floor `dailyPriceVolPct` at `0.005` (`0.5%`) to prevent oversized positions on artificially quiet stocks.

### 5.2 Volatility Targeting (`RiskTargetService`)
- `tradingCapital` (`C_t`): `Available Cash + Current Market Value of CNC Holdings`.
- `percentageVolTarget` (`σ_%`): Configurable in `application.yml`, default **`0.18`** (`18%` annual volatility, Half-Kelly for realistic `0.36` post-cost Sharpe).
  - **India VIX Regime Adjustment:** If `INDIA_VIX[t] > 25.0`, scale `effectiveVolTarget = σ_% * 0.75`; if `INDIA_VIX[t] > 30.0`, scale `effectiveVolTarget = σ_% * 0.50`.
- `annualCashVolTarget = C_t * effectiveVolTarget`
- `dailyCashVolTarget = annualCashVolTarget / 16.0` (`sqrt(256) = 16`).

### 5.3 Subsystem Position (`PositionSizingService`)
- `blockValue = close[t] * 0.01` (value of 1 share moving 1%).
- `instrumentValueVolatility (IVV) = blockValue * (dailyPriceVolPct * 100.0) = close[t] * dailyPriceVolPct` (daily ₹ risk per share).
- `volatilityScalar = dailyCashVolTarget / IVV`
- `subsystemPositionShares = (combinedForecast * volatilityScalar) / 10.0`

### 5.4 Indian Equity Cost & Speed Limit (`CostGuardrailService`)
Exact NSE CNC Delivery round-trip cost model per share:
- Brokerage (Zerodha CNC): `₹0.00`
- STT (`0.1%` buy + `0.1%` sell): `0.0020 * close[t]`
- Stamp Duty (`0.015%` buy): `0.00015 * close[t]`
- Exchange Txn + SEBI + DP + GST (`~0.008%`): `0.00008 * close[t]`
- Estimated Half-Spread Slippage (`0.05%` each way): `0.0010 * close[t]`
- **Total Round-Trip Cost (`C_rt`):** `0.00323 * close[t]` (`0.323%`).
- **Standardized Cost in Annual Sharpe Units:**
  - `standardizedCostSR = C_rt / (16.0 * IVV)`
- **Speed Limit Check:**
  - `annualCostDragSR = ruleTurnoverRoundTripsPerYear * standardizedCostSR`
  - **Rule:** Reject any rule variation on an instrument where `annualCostDragSR > 0.13` (Carver Ch. 12 Speed Limit).

---

## 6. Portfolio Allocation & Order Generation (`portfolio/`)

### 6.1 Sector-Grouped Instrument Weights (`SectorHandcraftAllocator`)
*(Source: Systematic Trading, Ch. 4 Table 8 & Ch. 11)*
- Group the active NSE universe (e.g., Nifty Next 50 + Nifty Midcap 150) by NSE Sector (`IT`, `Banking/Finance`, `Pharma`, `Auto`, `Capital Goods`, `FMCG`, `Metals/Energy`, `Consumer`).
- Allocate equal weight across sectors (`1.0 / numActiveSectors`), and equal weight to stocks within each sector (`sectorWeight / stocksInSector`), ensuring `sum(instrumentWeight) == 1.0`.
- **Instrument Diversification Multiplier (`IDM`):**
  - `IDM = Math.min(2.5, 1.0 / Math.sqrt(W_inst^T * H_sub * W_inst))` where `H_sub = 0.70 * H_returns` (negative correlations floored at `0.0`). Default `IDM = 2.0` for a diversified multi-sector NSE basket of 15+ stocks.

### 6.2 Final Target Shares, Granularity & Position Inertia
For each instrument `i`:
1. `unroundedPortfolioShares = subsystemPositionShares * instrumentWeight[i] * IDM`
2. **Minimum Granularity Filter (Carver Ch. 12):**
   - Compute `maxPossibleShares = 2.0 * volatilityScalar * instrumentWeight[i] * IDM` (position at max forecast `+20.0`).
   - If `maxPossibleShares < 4.0`, set `targetShares = 0` (stock price is too high relative to account capital to scale smoothly).
3. **1% ADV Liquidity Cap (Chan, *QT* Ch. 5):**
   - `cappedShares = Math.min(unroundedPortfolioShares, 0.01 * ADV_20)`
   - `targetShares = (int) Math.round(cappedShares)`
4. **10% Position Inertia Filter (Carver Ch. 11, p. 211):**
   - Let `currentShares` = actual CNC holding quantity from Kite (`getHoldings()` + intraday net `CNC` positions).
   - **Exception (Full Exit):** If `targetShares == 0` and `currentShares > 0`, generate `SELL` for `currentShares` immediately (ignore inertia on full exits).
   - **Exception (New Entry):** If `currentShares == 0` and `targetShares >= 1`, generate `BUY` for `targetShares`.
   - **Rebalance Inertia:** If `currentShares > 0` and `targetShares > 0`:
     - `deviation = Math.abs(targetShares - currentShares) / (double) currentShares`
     - If `deviation <= 0.10`, **HOLD (do not trade)**.
     - Otherwise, generate `BUY` (`targetShares - currentShares`) or `SELL` (`currentShares - targetShares`).

---

## 7. Risk Guardrails, Trailing Stops & Kill-Switch (`risk/RiskGuardService`)

### 7.1 Hybrid Trailing Stop-Loss + Server-Side Kite GTT
*(Source: Minervini Ch. 12–13 & Carver Ch. 13)*
- Every open position tracks `entryPrice` and `highestHighSinceEntry` in a local SQLite/PostgreSQL persistence table (`trade_positions`).
- **Stop Distance:** `stopOffset = Math.min(0.10 * entryPrice, 4.0 * dailyPriceVolPoints)` (caps single-trade loss at `≤ 10%` per Minervini while giving `4σ` breathing room per Carver `X = 4`).
- **Trailing Stop Price:** `stopPrice = roundToTick(highestHighSinceEntry - stopOffset)`.
- **Ratchet Rule:** `stopPrice` may ONLY move **upward** (`newStopPrice = Math.max(previousStopPrice, calculatedStopPrice)`). Never lower a stop loss.
- **Kite GTT Sync:** Maintain a server-side `SINGLE` trigger GTT order on Zerodha (`kiteConnect.placeGTT` / `modifyGTT`) at `triggerPrice = stopPrice` and `limitPrice = roundToTick(stopPrice * 0.99)` so NSE/Zerodha protects the downside intraday even if the Spring Boot server crashes.

### 7.2 CPPI Portfolio Drawdown Kill-Switch
*(Source: Chan, Algorithmic Trading Ch. 8, pp. 180–182)*
- Persist `highWaterMarkEquity` (`HWM = Math.max(previousHWM, currentTotalEquity)`).
- Configure `maxDrawdownLimit` (`D`, default `0.15` = `15%`).
- `killSwitchFloor = HWM * (1.0 - D)`.
- **Trigger Condition:** If `currentTotalEquity <= killSwitchFloor`:
  1. Set `systemHalted = true` in persistent state (requires manual admin reset).
  2. Cancel all pending open orders on Kite.
  3. Block all new `BUY` orders while keeping protective GTT stops active (or liquidate all positions if `emergencyLiquidateOnKillSwitch = true`).

---

## 8. Daily Execution Schedule (`execution/TradingScheduler`)
All cron expressions execute in `zone = "Asia/Kolkata"`, Monday–Friday (excluding NSE holidays):
- **`08:45 AM IST` — Pre-Market Health & Token Check:** Validate Kite `access_token`, refresh NSE instrument master CSV, check `INDIA VIX` and `highWaterMarkEquity`.
- **`03:45 PM IST` — Post-Close Signal & Rebalance Run:**
  1. Fetch latest daily candles for universe (after NSE provisional/final close).
  2. Run `DataSanitizer` -> `ForecastCombiner` -> `PositionSizingService` -> `PortfolioManager`.
  3. Persist `TradeInstruction` list (`AMO` — After Market Orders with `Constants.VARIETY_AMO`, `PRODUCT_CNC`, `ORDER_TYPE_LIMIT`) OR queue for `09:16 AM IST` market open execution.
- **`09:16 AM IST` — Market Open Execution & GTT Sync:**
  1. Execute queued `BUY`/`SELL` limit orders using live `getQuote()` bid/ask (`LTP * 1.002` for buys, `LTP * 0.998` for sells).
  2. Update `highestHighSinceEntry` and sync GTT stop-loss triggers.

---

## 9. Mandatory JUnit 5 Verification Suite (`src/test/`)
Every generated module must include JUnit 5 tests verifying:
1. **`TruncationLookAheadTest` (Chan *QT* Ch. 3):** Run `BacktestEngine` on 500 days (`T_0 .. T_499`), then run on 470 days (`T_0 .. T_469`). Assert `forecasts` and `targetShares` are equal within `1e-9`.
2. **`CarverMathTest` (Carver Ch. 8–11):** Verify EWMA volatility (`36-day`), forecast clamping `[0, 20]`, `FDM <= 2.5`, `IDM <= 2.5`, and exact `10%` position inertia boundary (`current=100, target=110 -> NO TRADE`; `current=100, target=111 -> BUY 11`).
3. **`KillSwitchTest` (Chan *AT* Ch. 8):** Verify `HWM = ₹10,00,000`, `D = 0.15`, `currentEquity = ₹8,49,999` triggers `systemHalted = true` and blocks all `BUY` instructions.
