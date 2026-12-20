package com.trading;
import java.util.List;
public class MovingAverageStrategy {
    private final StrategyConfig config;
    public MovingAverageStrategy(StrategyConfig config) { this.config = config; }
    private double sma(List<Candle> candles, int end, int period) {
        double sum = 0;
        for (int i = end-period+1; i <= end; i++) sum += candles.get(i).close();
        return sum / period;
    }
    public Signal signal(List<Candle> candles, int i) {
        if (i < config.slow()) return Signal.HOLD;
        double pf = sma(candles,i-1,config.fast()), ps = sma(candles,i-1,config.slow());
        double f = sma(candles,i,config.fast()), s = sma(candles,i,config.slow());
        if (pf <= ps && f > s) return Signal.BUY;
        if (pf >= ps && f < s) return Signal.SELL;
        return Signal.HOLD;
    }
}
