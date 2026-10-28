package me.davidml16.aparkour.managers;

import eu.decentsoftware.holograms.api.holograms.Hologram;
import java.util.ArrayList;
import java.util.List;
import me.davidml16.aparkour.Main;
import me.davidml16.aparkour.data.Parkour;
import me.davidml16.aparkour.utils.HologramUtil;
import org.bukkit.entity.Player;

public class StatsHologramManager {

	private final Main main;
	public StatsHologramManager(Main main) {
		this.main = main;
	}

	public void loadStatsHolograms(Player p) {
		if (main.isHologramsEnabled()) {
			for (String parkour : main.getParkourHandler().getParkours().keySet()) {
				loadStatsHologram(p, parkour);
			}
		}
	}
	
	public void loadStatsHologram(Player p, String id) {
		if (main.isHologramsEnabled()) {
			Parkour parkour = main.getParkourHandler().getParkours().get(id);
			if(parkour.getStatsHologram() != null) {
				List<String> lines = new ArrayList<>();
				lines.add(main.getLanguageHandler().getMessage("Holograms.Stats.Line1"));
				lines.add(main.getLanguageHandler().getMessage("Holograms.Stats.Line2"));

                lines.replaceAll(s -> s.replaceAll("%player%", main.getPlayerDataHandler().getPlayerName(p.getWorld(), p.getName()))
                        .replaceAll("%time%", ColorManager.translate(main.getLanguageHandler().getMessage("Times.Loading")))
                        .replaceAll("%parkour%", parkour.getName()));

				Hologram hologram = HologramUtil.createPersonal(
						HologramUtil.statsId(p, parkour.getId()),
						parkour.getStatsHologram().clone().add(0.5D, 2.0D, 0.5D),
						p,
						lines);

				main.getPlayerDataHandler().getData(p).getHolograms().put(parkour.getId(), hologram);
			}
		}
	}
	
	public void reloadStatsHolograms(Player p) {
		if (main.isHologramsEnabled()) {
			for (String parkour : main.getParkourHandler().getParkours().keySet()) {
				reloadStatsHologram(p, parkour);
			}
		}
	}

	public void reloadStatsHologram(Player p, String id) {
		if (main.isHologramsEnabled()) {
			Parkour parkour = main.getParkourHandler().getParkours().get(id);

			if(!haveParkourData(p, id)) return;

			if(main.getPlayerDataHandler().getData(p).getHolograms().containsKey(parkour.getId())) {
				Hologram hologram = main.getPlayerDataHandler().getData(p).getHolograms().get(parkour.getId());

				long bestTime = main.getPlayerDataHandler().getData(p).getBestTimes().get(parkour.getId());

				List<String> lines = getLines(parkour, p, bestTime);

				HologramUtil.setLine(hologram, 0, lines.get(0));
				HologramUtil.setLine(hologram, 1, lines.get(1));
			}
		}
	}

	public boolean haveParkourData(Player p, String id) {
		Parkour parkour = main.getParkourHandler().getParkours().get(id);

		if (p == null || !p.isOnline()) return false;
		if (parkour == null) return false;
		if (main.getPlayerDataHandler().getData(p) == null) return false;
        return main.getPlayerDataHandler().getData(p).getBestTimes().containsKey(parkour.getId());
    }
	
	public List<String> getLines(Parkour parkour, Player p, long bestTime) {
		List<String> lines = new ArrayList<>();
		String NoBestTime = main.getLanguageHandler().getMessage("Times.NoBestTime");
		lines.add(main.getLanguageHandler().getMessage("Holograms.Stats.Line1"));
		lines.add(main.getLanguageHandler().getMessage("Holograms.Stats.Line2"));
		
		if (bestTime != 0) {
            lines.replaceAll(s -> s.replaceAll("%player%", main.getPlayerDataHandler().getPlayerName(p.getWorld(), p.getName()))
                    .replaceAll("%time%", main.getTimerManager().millisToString(main.getLanguageHandler().getMessage("Timer.Formats.ParkourTimer"), bestTime))
                    .replaceAll("%parkour%", parkour.getName()));
		} else {
            lines.replaceAll(s -> s.replaceAll("%player%", main.getPlayerDataHandler().getPlayerName(p.getWorld(), p.getName()))
                    .replaceAll("%time%", NoBestTime)
                    .replaceAll("%parkour%", parkour.getName()));
		}

		return lines;
	}
	
	public void removeStatsHolograms(Player p) {
		if (main.isHologramsEnabled()) {
			for (Parkour parkour : main.getParkourHandler().getParkours().values()) {
				if(parkour.getStatsHologram() != null) {
					removeStatsHologram(p, parkour.getId());
				}
			}
			main.getPlayerDataHandler().getData(p).getHolograms().clear();
		}
	}
	
	public void removeStatsHologram(Player p, String id) {
		if (main.isHologramsEnabled()) {
			if(main.getPlayerDataHandler().getData(p).getHolograms().containsKey(id)) {
				HologramUtil.delete(main.getPlayerDataHandler().getData(p).getHolograms().get(id));
				main.getPlayerDataHandler().getData(p).getHolograms().remove(id);
			}
		}
	}

	public void reloadStatsHolograms() {
		if (!main.isHologramsEnabled()) return;
		for (Player online : org.bukkit.Bukkit.getOnlinePlayers()) {
			removeStatsHolograms(online);
			loadStatsHolograms(online);
		}
	}

}
