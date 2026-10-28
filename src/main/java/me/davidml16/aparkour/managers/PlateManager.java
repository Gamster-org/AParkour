package me.davidml16.aparkour.managers;

import me.davidml16.aparkour.data.Parkour;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

public class PlateManager {

    public void loadPlates(Parkour parkour) {
        setPlate(parkour.getStart() != null ? parkour.getStart().getLocation() : null, Material.IRON_PLATE);
        setPlate(parkour.getEnd() != null ? parkour.getEnd().getLocation() : null, Material.GOLD_PLATE);

        for (Location checkpoint : parkour.getCheckpointLocations()) {
            setPlate(checkpoint, Material.IRON_PLATE);
        }
    }

    private void setPlate(Location location, Material material) {
        if (location == null) return;
        World world = location.getWorld();
        if (world == null) return;
        try {
            Block block = world.getBlockAt(location);
            if (block.getType() != material) {
                block.setType(material);
            }
        } catch (Exception ignored) {
        }
    }

}
