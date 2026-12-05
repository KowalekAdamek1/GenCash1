package pl.gencash.core.managers;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import pl.gencash.core.GenCashPlugin;
import pl.gencash.core.data.PlayerData;

public class ScoreboardManager {
    private final GenCashPlugin plugin;

    public ScoreboardManager(GenCashPlugin plugin) {
        this.plugin = plugin;
    }

    public void updateAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            update(p);
        }
    }

    public void update(Player p) {
        PlayerData data = plugin.getDataManager().getData(p);
        RankManager.RankInfo rank = plugin.getRankManager().getRank(data.getRank());
        int gens = plugin.getGeneratorManager().countPlayerGens(p.getUniqueId());

        Scoreboard sb = Bukkit.getScoreboardManager().getNewScoreboard();
        String title = plugin.getConfig().getString("settings.scoreboard-title", "&6&lGENCASH").replace('&', '§');
        Objective obj = sb.registerNewObjective("gencash", Criteria.DUMMY, title);
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);

        setLine(obj, 9, "§7§m----------------");
        setLine(obj, 8, "§fNick: §e" + p.getName());
        setLine(obj, 7, "§fRanga: " + rank.prefix());
        setLine(obj, 6, " ");
        setLine(obj, 5, "§fPortfel PLN: §a§l" + String.format("%.2f", data.getPln()) + " zł");
        setLine(obj, 4, "§fGotówka: §6" + String.format("%.2f", data.getCash()) + "$");
        setLine(obj, 3, "§fGeneratory: §b" + gens + "/" + rank.maxGens());
        setLine(obj, 2, "§fMnożnik: §d x" + rank.multiplier());
        setLine(obj, 1, "§7§m---------------- ");

        p.setScoreboard(sb);
    }

    private void setLine(Objective obj, int score, String text) {
        obj.getScore(text).setScore(score);
    }
}
