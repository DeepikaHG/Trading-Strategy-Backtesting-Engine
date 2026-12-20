package com.trading;
public record StrategyConfig(int fast, int slow, double initialCapital, double allocation,
                             double fee, double stopLoss, double takeProfit) {
    public StrategyConfig {
        if (fast < 1 || slow <= fast || !Double.isFinite(initialCapital) || initialCapital <= 0
                || !(allocation > 0 && allocation <= 1) || !(fee >= 0 && fee < 1)
                || !(stopLoss > 0 && stopLoss < 1) || !(takeProfit > 0 && Double.isFinite(takeProfit)))
            throw new IllegalArgumentException("Invalid strategy configuration");
    }
    public static StrategyConfig defaults() {
        return new StrategyConfig(5, 20, 100000, .20, .001, .02, .04);
    }
}
