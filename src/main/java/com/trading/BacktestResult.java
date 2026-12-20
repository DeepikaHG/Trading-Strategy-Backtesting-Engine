package com.trading;
import java.util.List;
public record BacktestResult(double initialCapital, double finalCapital, double maxDrawdown,
                             List<Trade> trades, List<Double> equity) {}
