package com.trading;
import java.time.LocalDateTime;
import java.util.*;
public class BacktestEngine {
    private final StrategyConfig cfg;
    private final MovingAverageStrategy strategy;
    public BacktestEngine(StrategyConfig cfg, MovingAverageStrategy strategy) { this.cfg = cfg; this.strategy = strategy; }
    private record Position(LocalDateTime time, double price, long qty, double entryFee) {}
    private double close(Position p, Candle c, double price, String reason, List<Trade> trades) {
        double gross = (price-p.price())*p.qty();
        double exitFee = price*p.qty()*cfg.fee();
        double fees = p.entryFee()+exitFee;
        trades.add(new Trade(p.time(),c.timestamp(),p.price(),price,p.qty(),gross,fees,gross-fees,reason));
        return price*p.qty()-exitFee;
    }
    public BacktestResult run(List<Candle> candles) {
        double cash = cfg.initialCapital(), peak = cash, maxDD = 0;
        Position p = null;
        Signal pending = Signal.HOLD;
        List<Trade> trades = new ArrayList<>();
        List<Double> equity = new ArrayList<>();
        for (int i = 0; i < candles.size(); i++) {
            Candle c = candles.get(i);
            // Opening gaps on an existing position take priority over a pending signal.
            if (p != null && c.open() <= p.price()*(1-cfg.stopLoss())) {
                cash += close(p,c,c.open(),"STOP_GAP",trades); p = null;
            } else if (p != null && c.open() >= p.price()*(1+cfg.takeProfit())) {
                cash += close(p,c,c.open(),"TARGET_GAP",trades); p = null;
            }
            if (pending == Signal.SELL && p != null) {
                cash += close(p,c,c.open(),"SELL",trades); p = null;
            } else if (pending == Signal.BUY && p == null) {
                long qty = (long)Math.floor(cash*cfg.allocation()/(c.open()*(1+cfg.fee())));
                if (qty > 0) {
                    double fee = c.open()*qty*cfg.fee();
                    cash -= c.open()*qty+fee;
                    p = new Position(c.timestamp(),c.open(),qty,fee);
                }
            }
            // OHLC cannot determine intrabar ordering: stop wins if both touched.
            if (p != null) {
                double stop = p.price()*(1-cfg.stopLoss()), target = p.price()*(1+cfg.takeProfit());
                if (c.low() <= stop) { cash += close(p,c,stop,"STOP",trades); p = null; }
                else if (c.high() >= target) { cash += close(p,c,target,"TARGET",trades); p = null; }
            }
            if (i == candles.size()-1 && p != null) {
                cash += close(p,c,c.close(),"END",trades); p = null;
            }
            double value = cash + (p == null ? 0 : p.qty()*c.close());
            equity.add(value); peak = Math.max(peak,value);
            maxDD = Math.max(maxDD,(peak-value)/peak*100);
            pending = strategy.signal(candles,i); // only closes through i are used
        }
        return new BacktestResult(cfg.initialCapital(),cash,maxDD,List.copyOf(trades),List.copyOf(equity));
    }
}
