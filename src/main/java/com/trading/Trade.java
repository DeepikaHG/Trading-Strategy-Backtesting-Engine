package com.trading;
import java.time.LocalDateTime;
public record Trade(LocalDateTime entryTime, LocalDateTime exitTime, double entryPrice,
                    double exitPrice, long quantity, double grossPnl, double fees, double netPnl, String reason) {}
