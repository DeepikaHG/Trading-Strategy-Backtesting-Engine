package com.trading;
import java.time.LocalDateTime;
public record Candle(LocalDateTime timestamp, double open, double high, double low, double close, long volume) {}
