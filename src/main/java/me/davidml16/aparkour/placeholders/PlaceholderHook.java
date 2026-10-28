package me.davidml16.aparkour.placeholders;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.davidml16.aparkour.Main;
import me.davidml16.aparkour.api.ParkourAPI;
import me.davidml16.aparkour.data.LeaderboardEntry;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class PlaceholderHook extends PlaceholderExpansion {

    private final Main main;
    private final ParkourAPI api;
    public PlaceholderHook(Main main) {
        this.main = main;
        this.api = main.getParkourAPI();
    }

    @Override
    public boolean canRegister() {
        return Bukkit.getPluginManager().getPlugin(main.getName()) != null;
    }

    @Override
    public boolean register() {
        if (!canRegister()) {
            return false;
        }

        return super.register();
    }

    @Override
    public boolean persist(){
        return true;
    }

    @Override
    public String getIdentifier() {
        return "tkparkour";
    }

    @Override
    public String getAuthor() {
        return "DavidML16";
    }

    @Override
    public String getVersion() {
        return "1.0.0";
    }

    @Override
    public String onRequest(OfflinePlayer offlinePlayer, String identifier) {
        if (offlinePlayer == null || identifier == null) return "";

        Player player = offlinePlayer.getPlayer();
        String[] identifiers = identifier.split("_");
        if (identifiers.length == 0) return null;

        try {
            if (identifier.equals("ct")) {
                if (player == null) return "0";
                return "" + api.getCurrentTime(player);
            }

            if (identifier.equals("ctf")) {
                if (player == null) return "N/A";
                return "" + api.getCurrentTimeFormatted(player);
            }

            switch (identifiers[0]) {
                case "lt":
                    if (player == null || identifiers.length < 2) return "N/A";
                    if (api.getParkoursIDs().contains(identifiers[1])) {
                        long time = api.getLastTime(player, identifiers[1]);
                        if (time == 0) return "N/A";
                        return "" + time;
                    }
                    break;
                case "ltf":
                    if (player == null || identifiers.length < 2) return "N/A";
                    if (api.getParkoursIDs().contains(identifiers[1])) {
                        long time = api.getLastTime(player, identifiers[1]);
                        if (time == 0) return "N/A";
                        return "" + api.getLastTimeFormatted(player, identifiers[1]);
                    }
                    break;
                case "bt":
                    if (player == null || identifiers.length < 2) return "N/A";
                    if (api.getParkoursIDs().contains(identifiers[1])) {
                        long time = api.getBestTime(player, identifiers[1]);
                        if (time == 0) return "N/A";
                        return "" + time;
                    }
                    break;
                case "btf":
                    if (player == null || identifiers.length < 2) return "N/A";
                    if (api.getParkoursIDs().contains(identifiers[1])) {
                        long time = api.getBestTime(player, identifiers[1]);
                        if (time == 0) return "N/A";
                        return "" + api.getBestTimeFormatted(player, identifiers[1]);
                    }
                    break;
                case "players":
                    if (identifiers.length < 2) return "N/A";
                    if (api.getParkoursIDs().contains(identifiers[1])) {
                        return "" + api.getParkourByID(identifiers[1]).getPlaying().size();
                    }
                    return "N/A";
                case "playing":
                    if (player == null || identifiers.length < 2) return "";
                    switch (identifiers[1]) {
                        case "id":
                            return api.getParkourByPlayer(player) != null ? api.getParkourByPlayer(player).getId() : "";
                        case "name":
                            return api.getParkourByPlayer(player) != null ? api.getParkourByPlayer(player).getName() : "";
                        case "players":
                            return api.getParkourByPlayer(player) != null
                                    ? "" + api.getParkourByPlayer(player).getPlaying().size() : "0";
                        default:
                            return "N/A";
                    }
                case "top":
                    if (identifiers.length < 4) return "N/A";
                    List<LeaderboardEntry> board = api.getLeaderboard(identifiers[2]);
                    if (board == null) board = Collections.emptyList();
                    int position;
                    try {
                        position = Integer.parseInt(identifiers[3]);
                    } catch (NumberFormatException e) {
                        return "N/A";
                    }
                    if (position <= 0 || position > 10) return "N/A";
                    if (!api.getParkoursIDs().contains(identifiers[2])) return "N/A";
                    if (position > board.size()) {
                        return "name".equals(identifiers[1]) ? "NONE" : "N/A";
                    }
                    LeaderboardEntry entry = board.get(position - 1);
                    if ("name".equals(identifiers[1])) {
                        return entry.getName() != null ? entry.getName() : "NONE";
                    }
                    if ("time".equals(identifiers[1])) {
                        return main.getTimerManager().millisToString(
                                main.getLanguageHandler().getMessage("Timer.Formats.ParkourTimer"),
                                entry.getTime());
                    }
                    return "N/A";
                default:
                    break;
            }
        } catch (Exception ignored) {
            return "N/A";
        }
        return null;
    }
}
