package pl.gencash.core.data;

public record HiddenReward(
        String world,
        int x,
        int y,
        int z,
        String type, // "PLN" lub "CASH"
        double amount,
        String placedBy
) {}
