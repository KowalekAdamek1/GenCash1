package pl.gencash.core;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import pl.gencash.core.commands.MainCommands;
import pl.gencash.core.listeners.GameListener;
import pl.gencash.core.listeners.GuiListener;
import pl.gencash.core.managers.DataManager;
import pl.gencash.core.managers.GeneratorManager;
import pl.gencash.core.managers.GuiManager;
import pl.gencash.core.managers.IslandManager;
import pl.gencash.core.managers.RankManager;
import pl.gencash.core.managers.ScoreboardManager;

public final class GenCashPlugin extends JavaPlugin {

    private DataManager dataManager;
    private RankManager rankManager;
    private IslandManager islandManager;
    private GeneratorManager generatorManager;
    private GuiManager guiManager;
    private ScoreboardManager scoreboardManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.dataManager = new DataManager(this);
        this.rankManager = new RankManager(this);
        this.islandManager = new IslandManager(this);
        this.generatorManager = new GeneratorManager(this);
        this.guiManager = new GuiManager(this);
        this.scoreboardManager = new ScoreboardManager(this);

        MainCommands cmds = new MainCommands(this);
        String[] cmdList = {"portfel", "is", "generatory", "kasa", "pay", "sellall", "podloz", "ban", "unban", "rangiadm", "gencash"};
        for (String c : cmdList) {
            if (getCommand(c) != null) {
                getCommand(c).setExecutor(cmds);
            }
        }

        Bukkit.getPluginManager().registerEvents(new GameListener(this), this);
        Bukkit.getPluginManager().registerEvents(new GuiListener(this), this);

        Bukkit.getScheduler().runTaskTimer(this, () -> scoreboardManager.updateAll(), 20L, 40L);
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            dataManager.saveAll();
            islandManager.save();
            generatorManager.savePlaced();
        }, 6000L, 6000L);

        getLogger().info("GenCashCore 2.0 uruchomiony poprawnie!");
    }

    @Override
    public void onDisable() {
        if (dataManager != null) dataManager.saveAll();
        if (islandManager != null) islandManager.save();
        if (generatorManager != null) generatorManager.savePlaced();
    }

    public DataManager getDataManager() { return dataManager; }
    public RankManager getRankManager() { return rankManager; }
    public IslandManager getIslandManager() { return islandManager; }
    public GeneratorManager getGeneratorManager() { return generatorManager; }
    public GuiManager getGuiManager() { return guiManager; }
    public ScoreboardManager getScoreboardManager() { return scoreboardManager; }
}
