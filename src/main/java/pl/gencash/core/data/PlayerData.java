package pl.gencash.core.data;

import java.util.UUID;

public class PlayerData {
    private final UUID uuid;
    private String name;
    private double cash;
    private double pln;
    private String rank;
    private int blocksMined;

    public PlayerData(UUID uuid, String name, double cash, double pln, String rank, int blocksMined) {
        this.uuid = uuid;
        this.name = name;
        this.cash = cash;
        this.pln = pln;
        this.rank = rank;
        this.blocksMined = blocksMined;
    }

    public UUID getUuid() { return uuid; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getCash() { return cash; }
    public void setCash(double cash) { this.cash = Math.max(0, cash); }
    public void addCash(double amount) { this.cash = Math.max(0, this.cash + amount); }
    public boolean takeCash(double amount) {
        if (this.cash < amount) return false;
        this.cash -= amount;
        return true;
    }

    public double getPln() { return pln; }
    public void setPln(double pln) { this.pln = Math.max(0, pln); }
    public void addPln(double amount) { this.pln = Math.max(0, this.pln + amount); }
    public boolean takePln(double amount) {
        if (this.pln < amount) return false;
        this.pln -= amount;
        return true;
    }

    public String getRank() { return rank; }
    public void setRank(String rank) { this.rank = rank.toLowerCase(); }
    public int getBlocksMined() { return blocksMined; }
    public void addBlocksMined(int amount) { this.blocksMined += amount; }
}
