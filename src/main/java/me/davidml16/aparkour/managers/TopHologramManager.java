package me.davidml16.aparkour.managers;

import eu.decentsoftware.holograms.api.holograms.Hologram;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import me.davidml16.aparkour.Main;
import me.davidml16.aparkour.data.LeaderboardEntry;
import me.davidml16.aparkour.data.Parkour;
import me.davidml16.aparkour.utils.HologramUtil;
import org.bukkit.Bukkit;
import org.bukkit.World;

public class TopHologramManager {

    private final Map<String, Hologram> holoHeader;
    private final Map<String, Hologram> holoBody;
    private final Map<String, Hologram> holoFooter;

    private int timeLeft;
    private int reloadInterval;

    private final Main main;

    public TopHologramManager(Main main, int reloadInterval) {
        this.main = main;
        this.reloadInterval = reloadInterval;
        this.holoHeader = new HashMap<>();
        this.holoBody = new HashMap<>();
        this.holoFooter = new HashMap<>();
    }

    public Map<String, Hologram> getHoloHeader() {
        return holoHeader;
    }

    public Map<String, Hologram> getHoloBody() {
        return holoBody;
    }

    public Map<String, Hologram> getHoloFooter() {
        return holoFooter;
    }

    public int getTimeLeft() {
        return timeLeft;
    }

    public void setReloadInterval(int reloadInterval) {
        this.reloadInterval = reloadInterval;
    }

    public void restartTimeLeft() {
        this.timeLeft = reloadInterval;
    }

    public void loadTopHolograms() {
        for (String id : new ArrayList<>(holoHeader.keySet())) {
            removeHologram(id);
        }
        holoBody.clear();
        holoHeader.clear();
        holoFooter.clear();
        if (main.isHologramsEnabled()) {
            // Stagger DB loads so Hikari is not stampeded (1 tick apart)
            int delay = 0;
            for (String parkour : main.getParkourHandler().getParkours().keySet()) {
                final String id = parkour;
                Bukkit.getScheduler().runTaskLater(main, () -> loadTopHologram(id), delay);
                delay++;
            }
        }
    }

    public void loadTopHologram(String id) {
        if (main.isHologramsEnabled()) {
            Parkour parkour = main.getParkourHandler().getParkours().get(id);
            if (parkour == null) return;

            main.getDatabaseHandler().getParkourBestTimes(parkour.getId(), 10).thenAccept(leaderboard -> {
                main.getLeaderboardHandler().addLeaderboard(parkour.getId(), leaderboard);

                Bukkit.getScheduler().scheduleSyncDelayedTask(main, () -> {
                    if (parkour.getTopHologram() != null) {
                        List<String> headerLines = new ArrayList<>();
                        headerLines.add(main.getLanguageHandler()
                                .getMessage("Holograms.Top.Header.Line1").replaceAll("%parkour%", parkour.getName()));
                        headerLines.add(main.getLanguageHandler()
                                .getMessage("Holograms.Top.Header.Line2").replaceAll("%parkour%", parkour.getName()));
                        Hologram header = HologramUtil.create(
                                HologramUtil.topHeaderId(id),
                                parkour.getTopHologram().clone().add(0.5D, 4.5D, 0.5D),
                                headerLines);

                        List<String> bodyLines = new ArrayList<>();
                        World world = parkour.getTopHologram().getWorld();
                        if (world == null && !Bukkit.getWorlds().isEmpty()) {
                            world = Bukkit.getWorlds().get(0);
                        }
                        if (leaderboard != null && world != null) {
                            int i = 0;
                            for (LeaderboardEntry entry : leaderboard) {
                                bodyLines.add(main.getLanguageHandler()
                                        .getMessage("Holograms.Top.Body.Line")
                                        .replaceAll("%player%", main.getPlayerDataHandler().getPlayerName(world, entry.getName()))
                                        .replaceAll("%position%", Integer.toString(i + 1))
                                        .replaceAll("%time%", main.getTimerManager().millisToString(main.getLanguageHandler().getMessage("Timer.Formats.ParkourTimer"), entry.getTime())));
                                i++;
                            }
                            for (int j = i; j < 10; j++) {
                                bodyLines.add(main.getLanguageHandler()
                                        .getMessage("Holograms.Top.Body.NoTime").replaceAll("%position%", Integer.toString(j + 1)));
                            }
                        } else {
                            for (int i = 0; i < 10; i++) {
                                bodyLines.add(main.getLanguageHandler()
                                        .getMessage("Holograms.Top.Body.NoTime").replaceAll("%position%", Integer.toString(i + 1)));
                            }
                        }
                        Hologram body = HologramUtil.create(
                                HologramUtil.topBodyId(id),
                                parkour.getTopHologram().clone().add(0.5D, 3.75D, 0.5D),
                                bodyLines);

                        List<String> footerLines = new ArrayList<>();
                        footerLines.add(main.getLanguageHandler()
                                .getMessage("Holograms.Top.Footer.Line")
                                .replaceAll("%time%", main.getTimerManager().millisToString(main.getLanguageHandler().getMessage("Timer.Formats.HologramUpdate"), timeLeft * 1000L)));
                        Hologram footer = HologramUtil.create(
                                HologramUtil.topFooterId(id),
                                parkour.getTopHologram().clone().add(0.5D, 1D, 0.5D),
                                footerLines);

                        holoHeader.put(id, header);
                        holoBody.put(id, body);
                        holoFooter.put(id, footer);
                    }
                }, 20L);
            });
        }
    }

    public void reloadTopHolograms() {
        if (main.isHologramsEnabled()) {
            if (timeLeft <= 0) {
                int delay = 0;
                for (Parkour parkour : main.getParkourHandler().getParkours().values()) {
                    final Parkour pk = parkour;
                    if(pk.getTopHologram() != null) {
                        Bukkit.getScheduler().runTask(main, () -> {
                            if (holoFooter.containsKey(pk.getId())) {
                                HologramUtil.setLine(holoFooter.get(pk.getId()), 0,
                                        main.getLanguageHandler().getMessage("Holograms.Top.Footer.Updating"));
                            }
                        });
                    }

                    Bukkit.getScheduler().runTaskLater(main, () ->
                        main.getDatabaseHandler().getParkourBestTimes(pk.getId(), 10).thenAccept(leaderboard -> {
                            main.getLeaderboardHandler().addLeaderboard(pk.getId(), leaderboard);

                            Bukkit.getScheduler().scheduleSyncDelayedTask(main, () -> {
                                if(pk.getTopHologram() != null) {
                                    if (holoBody.containsKey(pk.getId()) && holoFooter.containsKey(pk.getId())) {
                                        Hologram body = holoBody.get(pk.getId());
                                        World world = pk.getTopHologram().getWorld();
                                        if (world == null && !Bukkit.getWorlds().isEmpty()) {
                                            world = Bukkit.getWorlds().get(0);
                                        }
                                        if (world == null || body == null || leaderboard == null) return;
                                        int i = 0;
                                        for (; i < leaderboard.size(); i++) {
                                            HologramUtil.setLine(body, i, main.getLanguageHandler()
                                                    .getMessage("Holograms.Top.Body.Line").replaceAll("%position%", Integer.toString(i + 1))
                                                    .replaceAll("%player%", main.getPlayerDataHandler().getPlayerName(world, leaderboard.get(i).getName()))
                                                    .replaceAll("%time%", main.getTimerManager().millisToString(main.getLanguageHandler().getMessage("Timer.Formats.ParkourTimer"), leaderboard.get(i).getTime())));
                                        }
                                        for (int j = i; j < 10; j++) {
                                            HologramUtil.setLine(body, j, main.getLanguageHandler()
                                                    .getMessage("Holograms.Top.Body.NoTime").replaceAll("%position%", Integer.toString(j + 1)));
                                        }
                                    }
                                }
                            }, 20L);
                        }), delay);
                    delay++;
                }

                restartTimeLeft();
            }

            Bukkit.getScheduler().runTask(main, () -> {
                for (String parkour : main.getParkourHandler().getParkours().keySet()) {
                    if (holoFooter.containsKey(parkour)) {
                        HologramUtil.setLine(holoFooter.get(parkour), 0,
                                main.getLanguageHandler()
                                        .getMessage("Holograms.Top.Footer.Line")
                                        .replaceAll("%time%", main.getTimerManager().millisToString(main.getLanguageHandler().getMessage("Timer.Formats.HologramUpdate"), timeLeft * 1000L)));
                    }
                }
            });

            timeLeft--;
        }
    }

    public void removeHologram(String id) {
        if (main.isHologramsEnabled()) {
            if (holoHeader.containsKey(id)) {
                HologramUtil.delete(holoHeader.get(id));
                holoHeader.remove(id);
            }

            if (holoBody.containsKey(id)) {
                HologramUtil.delete(holoBody.get(id));
                holoBody.remove(id);
            }

            if (holoFooter.containsKey(id)) {
                HologramUtil.delete(holoFooter.get(id));
                holoFooter.remove(id);
            }
        }
    }

}
