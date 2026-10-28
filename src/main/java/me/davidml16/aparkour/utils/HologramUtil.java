package me.davidml16.aparkour.utils;

import eu.decentsoftware.holograms.api.DHAPI;
import eu.decentsoftware.holograms.api.holograms.Hologram;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Thin DecentHolograms wrapper replacing HolographicDisplays usage.
 * All AParkour holograms use the {@code apk_} id prefix (not saved to disk).
 */
public final class HologramUtil {
  public static final String PREFIX = "apk_";

  private HologramUtil() {
  }

  public static Hologram create(String id, Location location, String... lines) {
    return create(id, location, Arrays.asList(lines));
  }

  public static Hologram create(String id, Location location, List<String> lines) {
    if (id == null || location == null) {
      return null;
    }
    DHAPI.removeHologram(id);
    List<String> safe = lines != null ? lines : new ArrayList<String>();
    return DHAPI.createHologram(id, location, false, safe);
  }

  public static Hologram createPersonal(String id, Location location, Player viewer, List<String> lines) {
    Hologram hologram = create(id, location, lines);
    if (hologram == null || viewer == null) {
      return hologram;
    }
    hologram.setDefaultVisibleState(false);
    hologram.setShowPlayer(viewer);
    return hologram;
  }

  public static void setLine(Hologram hologram, int index, String text) {
    if (hologram == null) {
      return;
    }
    DHAPI.setHologramLine(hologram, index, text != null ? text : "");
  }

  public static void delete(Hologram hologram) {
    if (hologram != null) {
      try {
        hologram.delete();
      } catch (Throwable ignored) {
        // already removed
      }
    }
  }

  public static void removeById(String id) {
    if (id != null) {
      DHAPI.removeHologram(id);
    }
  }

  /** Wipe every managed AParkour hologram (plates, tops, personal stats). */
  public static void clearAllManaged() {
    Set<String> names = Hologram.getCachedHologramNames();
    List<String> toDelete = new ArrayList<String>();
    for (String name : names) {
      if (name != null && name.startsWith(PREFIX)) {
        toDelete.add(name);
      }
    }
    for (String name : toDelete) {
      DHAPI.removeHologram(name);
    }
  }

  public static String plateStartId(String parkourId) {
    return PREFIX + "plate_start_" + sanitize(parkourId);
  }

  public static String plateEndId(String parkourId) {
    return PREFIX + "plate_end_" + sanitize(parkourId);
  }

  public static String plateCheckpointId(String parkourId, int index) {
    return PREFIX + "plate_cp_" + sanitize(parkourId) + "_" + index;
  }

  public static String statsId(Player player, String parkourId) {
    return PREFIX + "stats_" + player.getUniqueId() + "_" + sanitize(parkourId);
  }

  public static String topHeaderId(String parkourId) {
    return PREFIX + "top_h_" + sanitize(parkourId);
  }

  public static String topBodyId(String parkourId) {
    return PREFIX + "top_b_" + sanitize(parkourId);
  }

  public static String topFooterId(String parkourId) {
    return PREFIX + "top_f_" + sanitize(parkourId);
  }

  private static String sanitize(String id) {
    if (id == null) {
      return "unknown";
    }
    return id.replaceAll("[^A-Za-z0-9_\\-]", "_");
  }
}
