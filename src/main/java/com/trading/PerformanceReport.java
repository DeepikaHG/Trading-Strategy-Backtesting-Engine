package com.trading;
import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
public class PerformanceReport {
    public void write(BacktestResult r, Path dir) throws IOException {
        Files.createDirectories(dir);
        long wins = r.trades().stream().filter(t -> t.netPnl() > 0).count();
        long losses = r.trades().stream().filter(t -> t.netPnl() < 0).count();
        int n = r.trades().size();
        double gross = r.trades().stream().mapToDouble(Trade::grossPnl).sum();
        double net = r.trades().stream().mapToDouble(Trade::netPnl).sum();
        String report = String.format(Locale.ROOT,"Initial capital: %.2f%nFinal capital: %.2f%nTotal trades: %d%nProfitable: %d%nUnprofitable: %d%nBreakeven: %d%nWin rate: %.2f%%%nGross P&L: %.2f%nNet P&L: %.2f%nMax drawdown: %.2f%%%n",r.initialCapital(),r.finalCapital(),n,wins,losses,n-wins-losses,n == 0 ? 0 : 100.0*wins/n,gross,net,r.maxDrawdown());
        Files.writeString(dir.resolve("performance_report.txt"),report);
        StringBuilder csv = new StringBuilder("EntryTime,ExitTime,EntryPrice,ExitPrice,Quantity,GrossPnL,Fees,NetPnL,Reason\n");
        for (Trade t : r.trades()) csv.append(String.format(Locale.ROOT,"%s,%s,%.4f,%.4f,%d,%.4f,%.4f,%.4f,%s%n",t.entryTime(),t.exitTime(),t.entryPrice(),t.exitPrice(),t.quantity(),t.grossPnl(),t.fees(),t.netPnl(),t.reason()));
        Files.writeString(dir.resolve("trade_history.csv"),csv.toString());
        System.out.print(report);
    }
}
