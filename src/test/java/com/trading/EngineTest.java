package com.trading;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class EngineTest {
    @TempDir Path temp;
    static final StrategyConfig CFG = StrategyConfig.defaults();
    static Candle candle(int i,double o,double h,double l,double c) {
        return new Candle(LocalDateTime.of(2026,1,1,9,15).plusMinutes(i),o,h,l,c,100);
    }
    static MovingAverageStrategy scripted(Signal... signals) {
        return new MovingAverageStrategy(CFG) {
            @Override public Signal signal(List<Candle> c,int i) { return i < signals.length ? signals[i] : Signal.HOLD; }
        };
    }
    static BacktestResult run(List<Candle> c, Signal... s) { return new BacktestEngine(CFG,scripted(s)).run(c); }
    @Test void loaderSortsAndRejects() throws Exception {
        Path f=temp.resolve("data.csv");
        Files.writeString(f,"Timestamp,Open,High,Low,Close,Volume\n2026-01-01 09:16,100,102,99,101,5\n2026-01-01 09:15,100,102,99,101,5\n2026-01-01 09:15,100,102,99,101,5\n2026-01-01 09:17,,102,99,101,5\n2026-01-01 09:18,100,99,98,101,5\n");
        var r=new CsvDataLoader().load(f);
        assertEquals(2,r.candles().size()); assertEquals(2,r.invalid()); assertEquals(1,r.duplicates());
        assertTrue(r.candles().get(0).timestamp().isBefore(r.candles().get(1).timestamp()));
    }
    @Test void crossoverAndWarmup() {
        var c=new ArrayList<Candle>();
        for(int i=0;i<21;i++) c.add(candle(i,100,100,100,100));
        c.add(candle(21,110,110,110,110));
        for(int i=22;i<28;i++) c.add(candle(i,90,90,90,90));
        var s=new MovingAverageStrategy(CFG);
        assertEquals(Signal.HOLD,s.signal(c,19)); assertEquals(Signal.BUY,s.signal(c,21));
        assertTrue(java.util.stream.IntStream.range(22,c.size()).anyMatch(i -> s.signal(c,i)==Signal.SELL));
    }
    @Test void nextOpenAndFeesAndFinalClose() {
        var r=run(List.of(candle(0,100,100,100,100),candle(1,100,103,99,102)),Signal.BUY);
        var t=r.trades().get(0); assertEquals(1,t.entryTime().getMinute()-15); assertEquals(199,t.quantity());
        assertEquals("END",t.reason()); assertEquals(102,t.exitPrice());
        assertEquals((102-100)*199-(100+102)*199*.001,t.netPnl(),1e-8);
        assertEquals(100000+t.netPnl(),r.finalCapital(),1e-8);
    }
    @Test void stopFirstAndGap() {
        var both=run(List.of(candle(0,100,100,100,100),candle(1,100,105,97,100)),Signal.BUY);
        assertEquals("STOP",both.trades().get(0).reason()); assertEquals(98,both.trades().get(0).exitPrice(),1e-8);
        var gap=run(List.of(candle(0,100,100,100,100),candle(1,100,101,99,100),candle(2,95,96,94,95)),Signal.BUY);
        assertEquals("STOP_GAP",gap.trades().get(0).reason()); assertEquals(95,gap.trades().get(0).exitPrice());
    }
    @Test void targetAndSellAndSinglePosition() {
        var target=run(List.of(candle(0,100,100,100,100),candle(1,100,105,99,104)),Signal.BUY);
        assertEquals("TARGET",target.trades().get(0).reason());
        var r=run(List.of(candle(0,100,100,100,100),candle(1,100,101,99,100),candle(2,100,101,99,100),candle(3,101,102,100,101)),Signal.BUY,Signal.BUY,Signal.SELL);
        assertEquals(1,r.trades().size()); assertEquals("SELL",r.trades().get(0).reason());
        assertEquals(101,r.trades().get(0).exitPrice());
    }
    @Test void noTradesAndDrawdown() throws Exception {
        var r=run(List.of(candle(0,100,100,100,100)));
        assertEquals(0,r.trades().size()); assertEquals(100000,r.finalCapital());
        new PerformanceReport().write(r,temp);
        assertTrue(Files.readString(temp.resolve("performance_report.txt")).contains("Win rate: 0.00%"));
        var loss=run(List.of(candle(0,100,100,100,100),candle(1,100,101,97,98)),Signal.BUY);
        assertTrue(loss.maxDrawdown()>0);
    }
    @Test void configValidation() { assertThrows(IllegalArgumentException.class,()->new StrategyConfig(20,5,100,.2,.001,.02,.04)); }
}
