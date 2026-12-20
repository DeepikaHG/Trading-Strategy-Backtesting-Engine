package com.trading;
import java.io.IOException;
import java.nio.file.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
public class CsvDataLoader {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);
    public record Loaded(List<Candle> candles, int invalid, int duplicates) {}
    public Loaded load(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path);
        if (lines.isEmpty() || !lines.get(0).trim().equalsIgnoreCase("Timestamp,Open,High,Low,Close,Volume"))
            throw new IllegalArgumentException("Expected header: Timestamp,Open,High,Low,Close,Volume");
        Map<LocalDateTime,Candle> rows = new TreeMap<>();
        int invalid = 0, duplicates = 0;
        for (int i = 1; i < lines.size(); i++) {
            try {
                String[] s = lines.get(i).split(",", -1);
                if (s.length != 6) throw new IllegalArgumentException();
                for (int j = 0; j < s.length; j++) s[j] = s[j].trim();
                LocalDateTime t = LocalDateTime.parse(s[0], FORMAT);
                double o = Double.parseDouble(s[1]), h = Double.parseDouble(s[2]), l = Double.parseDouble(s[3]), c = Double.parseDouble(s[4]);
                long v = Long.parseLong(s[5]);
                if (!(o > 0 && h > 0 && l > 0 && c > 0) || !Double.isFinite(o+h+l+c)
                        || h < Math.max(o,c) || l > Math.min(o,c) || h < l || v < 0)
                    throw new IllegalArgumentException();
                if (rows.putIfAbsent(t, new Candle(t,o,h,l,c,v)) != null) duplicates++;
            } catch (RuntimeException ex) { invalid++; }
        }
        return new Loaded(List.copyOf(rows.values()), invalid, duplicates);
    }
}
