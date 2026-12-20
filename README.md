# Trading Strategy Backtesting Engine

A single-instrument, long-only historical backtester in Java 17. No live trading or external API is used.

## Run
Install JDK 17+ and Maven. From the project root:

```sh
mvn test
mvn package
java -cp target/classes com.trading.Main
# optional alternative CSV
java -cp target/classes com.trading.Main data/sample.csv
```

Alternatively open pom.xml in IntelliJ as a Maven project, set Project SDK to 17, and run Main.java with working directory set to the project root. Maven downloads JUnit and build plugins on first use. Output is written to `output/performance_report.txt` and `output/trade_history.csv`.

## Design
- CsvDataLoader validates and sorts candles; first valid row per timestamp wins. Invalid/missing fields, invalid timestamps, non-finite/nonpositive prices, inconsistent OHLC and negative volume are skipped and counted. Header must be Timestamp,Open,High,Low,Close,Volume. Timestamp format is yyyy-MM-dd HH:mm (strict); no quoted fields or embedded commas supported. Timestamps are local, with no timezone conversion.
- MovingAverageStrategy compares two consecutive complete simple moving averages of closing prices. Defaults: 5 and 20. BUY on previous fast <= slow and current fast > slow; SELL on previous fast >= slow and current fast < slow. No signal until 21 candles. Only data through the current close is used.
- BacktestEngine executes the previous close's signal at the next open. One long position at a time; no shorts. Defaults: INR 100,000, 20% of available cash per entry including entry fee, 0.1% fee on each side, 2% stop, 4% target. Whole units only, rounded down. Parameters are in StrategyConfig.defaults().
- Existing positions crossing a stop or target at the open exit at that open (including favorable target gaps), before any pending signal. Otherwise pending SELL executes at open; BUY opens only if flat. After opening, check candle low/high, including the entry candle. If both levels are touched, assume stop first. Intrabar fills occur at the threshold; no extra slippage. Remaining position closes at final close. Last signal is discarded if no next candle exists. Trade timestamps identify the candle, not an exact intrabar execution time.
- PerformanceReport writes summary and individual trades. Win/loss uses net P&L, breakeven is separate. Drawdown uses candle-close marked equity (cash plus position market value), including final liquidation and initial equity; intrabar drawdown is not measured. Gross P&L excludes fees; net includes both. Floating-point calculations are used; display is rounded, not exchange-grade accounting.

## Trade-offs and limitations
Single instrument, no short selling, no market impact, no partial fills, no live data, no exchange calendar, no additional slippage or tax. Missing minutes are not synthesized; next candle means next valid row. CSV is read into memory and SMA recomputed for clarity rather than optimized for streaming. Sample data is synthetic and not evidence of a profitable strategy.

## Tests
JUnit covers CSV validation and ordering, crossover/warm-up, next-open execution, fees, final liquidation, stop/target, gap handling, one position, SELL, drawdown, no trades and config validation.
