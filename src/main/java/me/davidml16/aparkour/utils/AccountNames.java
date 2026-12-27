package me.davidml16.aparkour.utils;

import net.luency.capricorn.client.CapricornClientPlugin;
import net.luency.capricorn.client.user.LocalUser;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Player.getName() is the nickname while somebody is nicked with the CapricornClient. */
public final class AccountNames {
    private AccountNames() {}

    public static String of(Player player) {
        return Bukkit.getPluginManager().isPluginEnabled("CapricornClient") ? Capricorn.nameOf(player) : player.getName();
    }

    /** Separate, so that nothing of the client is loaded without it. */
    private static final class Capricorn {
        static String nameOf(Player player) {
            LocalUser user = CapricornClientPlugin.getInstance().getUsers().getUser(player);
            return user == null ? player.getName() : user.getName();
        }
    }
}
