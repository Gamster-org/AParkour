package me.davidml16.aparkour.tasks;

import me.davidml16.aparkour.Main;
import org.bukkit.Bukkit;

public class HologramTask {
	
	private Integer id;

	private final Main main;
	public HologramTask(Main main) {
		this.main = main;
	}

	class Task implements Runnable {
		@Override
		public void run() {
			main.getTopHologramManager().reloadTopHolograms();
		}
	}
	
	public int getId() { return id != null ? id : -1; }

	@SuppressWarnings("deprecation")
	public void start() {
		if (id != null) {
			stop();
		}
		id = Bukkit.getServer().getScheduler().scheduleAsyncRepeatingTask(main, new Task(), 20L, 20);
	}
	
	public void stop() {
		if (id != null) {
			Bukkit.getServer().getScheduler().cancelTask(id);
			id = null;
		}
	}
	
}
