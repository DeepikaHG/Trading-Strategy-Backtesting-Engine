package com.trading;
import java.nio.file.*;
public class Main {
    public static void main(String[] args) throws Exception {
        Path input = Path.of(args.length > 0 ? args[0] : "data/sample.csv");
        StrategyConfig config = StrategyConfig.defaults();
        var loaded = new CsvDataLoader().load(input);
        System.out.printf("Loaded: %d, invalid: %d, duplicates: %d%n",loaded.candles().size(),loaded.invalid(),loaded.duplicates());
        if (loaded.candles().isEmpty()) throw new IllegalArgumentException("No valid candles");
        var strategy = new MovingAverageStrategy(config);
        var result = new BacktestEngine(config,strategy).run(loaded.candles());
        new PerformanceReport().write(result,Path.of("output"));
    }
}
