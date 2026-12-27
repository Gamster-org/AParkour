package me.davidml16.aparkour.database.types;

import me.davidml16.aparkour.utils.AccountNames;
import me.davidml16.aparkour.Main;
import me.davidml16.aparkour.data.LeaderboardEntry;
import me.davidml16.aparkour.managers.ColorManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.File;
import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class SQLite implements Database {

    private Connection connection;

    private final Main main;

    public SQLite(Main main) {
        this.main = main;
    }

    @Override
    public void close() {
        if(connection != null) {
            try {
                connection.close();
            } catch (SQLException throwables) {
                throwables.printStackTrace();
            }
        }
    }

    @Override
    public void open() {
        if (connection != null)  return;

        File file = new File(main.getDataFolder(), "playerData.db");
        String URL = "jdbc:sqlite:" + file;

        synchronized (this) {
            try {
                Class.forName("org.sqlite.JDBC");
                connection = DriverManager.getConnection(URL);
                Main.log.sendMessage(ColorManager.translate("    &aSQLite has been enabled!"));
            } catch (SQLException | ClassNotFoundException e) {
                Main.log.sendMessage(ColorManager.translate("    &cSQLite has an error on the conection! Plugin disabled : Database needed"));
                Bukkit.getPluginManager().disablePlugin(main);
            }
        }
    }

    public void loadTables() {
        try (PreparedStatement statement = connection.prepareStatement("CREATE TABLE IF NOT EXISTS ap_times (`UUID` varchar(40) NOT NULL, `parkourID` varchar(25) NOT NULL, `lastTime` bigint NOT NULL, `bestTime` bigint NOT NULL, PRIMARY KEY (`UUID`, `parkourID`));")) {
            statement.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }

        try (PreparedStatement statement2 = connection.prepareStatement("CREATE TABLE IF NOT EXISTS ap_playernames (`UUID` varchar(40) NOT NULL, `NAME` varchar(40), PRIMARY KEY (`UUID`));")) {
            statement2.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void deleteParkourRows(String parkour) {
        Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
            PreparedStatement ps = null;
            try {
                ps = connection.prepareStatement("DELETE FROM ap_times WHERE parkourID = ?");
                ps.setString(1, parkour);
                ps.execute();
            } catch (SQLException e) {
                e.printStackTrace();
            } finally {
                if (ps != null) {
                    try {
                        ps.close();
                    } catch (SQLException throwables) {
                        throwables.printStackTrace();
                    }
                }
            }
        });
    }

    public boolean hasData(UUID uuid, String parkour) throws SQLException {

        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM ap_times WHERE UUID = ? AND parkourID = ?")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, parkour);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return true;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    public void createData(UUID uuid, String parkour) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("REPLACE INTO ap_times (UUID,parkourID,lastTime,bestTime) VALUES(?,?,0,0)")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, parkour);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean hasName(Player p) throws SQLException {

        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM ap_playernames WHERE UUID = ?")) {
            ps.setString(1, p.getUniqueId().toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return true;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    public void updatePlayerName(Player p) {
        String name = AccountNames.of(p);
        Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
            PreparedStatement ps = null;
            try {
                ps = connection.prepareStatement("REPLACE INTO ap_playernames (UUID,NAME) VALUES(?,?)");
                ps.setString(1, p.getUniqueId().toString());
                ps.setString(2, name);
                ps.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            } finally {
                if (ps != null) {
                    try {
                        ps.close();
                    } catch (SQLException throwables) {
                        throwables.printStackTrace();
                    }
                }
            }
        });
    }

    public String getPlayerName(String uuid) throws SQLException {
        PreparedStatement ps = null;
        ResultSet rs = null;

        ps = connection.prepareStatement("SELECT * FROM ap_playernames WHERE UUID = ?");
        ps.setString(1, uuid);
        rs = ps.executeQuery();

        if (rs.next()) {
            return rs.getString("NAME");
        }

        return "";
    }

    public String getPlayerUUID(String name) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM ap_playernames WHERE NAME = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("UUID");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return "";
    }

    public Long getLastTime(UUID uuid, String parkour) {

        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM ap_times WHERE UUID = ? AND parkourID = ?")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, parkour);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    return rs.getLong("lastTime");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return 0L;
    }

    public Long getBestTime(UUID uuid, String parkour) throws SQLException {

        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM ap_times WHERE UUID = ? AND parkourID = ?")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, parkour);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    return rs.getLong("bestTime");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return 0L;
    }

    public void setTimes(UUID uuid, Long lastTime, Long bestTime, String parkour) {
        Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
            PreparedStatement ps = null;
            try {
                ps = connection.prepareStatement("REPLACE INTO ap_times (UUID,parkourID,lastTime,bestTime) VALUES(?,?,?,?)");
                ps.setString(1, uuid.toString());
                ps.setString(2, parkour);
                ps.setLong(3, lastTime);
                ps.setLong(4, bestTime);
                ps.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            } finally {
                if (ps != null) {
                    try {
                        ps.close();
                    } catch (SQLException throwables) {
                        throwables.printStackTrace();
                    }
                }
            }
        });
    }

    public CompletableFuture<Map<String, Long>> getPlayerLastTimes(UUID uuid) {
        return loadPlayerTimes(uuid, true);
    }

    public CompletableFuture<Map<String, Long>> getPlayerBestTimes(UUID uuid) {
        return loadPlayerTimes(uuid, false);
    }

    private CompletableFuture<Map<String, Long>> loadPlayerTimes(UUID uuid, boolean lastTime) {
        CompletableFuture<Map<String, Long>> result = new CompletableFuture<>();
        Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
            HashMap<String, Long> times = new HashMap<>();
            try {
                List<String> parkours = resolveParkourIds();
                synchronized (this) {
                    Map<String, long[]> existing = new HashMap<>();
                    try (PreparedStatement ps = connection.prepareStatement(
                            "SELECT parkourID, lastTime, bestTime FROM ap_times WHERE UUID = ?")) {
                        ps.setString(1, uuid.toString());
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                existing.put(rs.getString("parkourID"),
                                        new long[]{rs.getLong("lastTime"), rs.getLong("bestTime")});
                            }
                        }
                    }
                    try (PreparedStatement insert = connection.prepareStatement(
                            "INSERT OR IGNORE INTO ap_times (UUID,parkourID,lastTime,bestTime) VALUES(?,?,0,0)")) {
                        for (String parkour : parkours) {
                            long[] row = existing.get(parkour);
                            if (row != null) {
                                times.put(parkour, lastTime ? row[0] : row[1]);
                            } else {
                                insert.setString(1, uuid.toString());
                                insert.setString(2, parkour);
                                insert.addBatch();
                                times.put(parkour, 0L);
                            }
                        }
                        insert.executeBatch();
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            Bukkit.getScheduler().runTask(main, () -> result.complete(times));
        });
        return result;
    }

    private List<String> resolveParkourIds() {
        Set<String> ids = main.getParkourHandler().getParkours().keySet();
        if (!ids.isEmpty()) {
            return new ArrayList<>(ids);
        }
        List<String> fromDisk = new ArrayList<>();
        File dir = new File(main.getDataFolder(), "courses");
        File[] files = dir.listFiles();
        if (files != null) {
            for (File file : files) {
                String name = file.getName();
                if (name.endsWith(".yml")) {
                    fromDisk.add(name.substring(0, name.length() - 4));
                }
            }
        }
        return fromDisk;
    }

    public CompletableFuture<List<LeaderboardEntry>> getParkourBestTimes(String id, int amount) {
        CompletableFuture<List<LeaderboardEntry>> result = new CompletableFuture<>();

        Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
            List<LeaderboardEntry> times = new ArrayList<>();
            try {
                synchronized (this) {
                    try (PreparedStatement ps = connection.prepareStatement(
                            "SELECT t.UUID, t.bestTime, p.NAME FROM ap_times t "
                                    + "LEFT JOIN ap_playernames p ON t.UUID = p.UUID "
                                    + "WHERE t.bestTime != 0 AND t.parkourID = ? "
                                    + "ORDER BY t.bestTime ASC LIMIT ?")) {
                        ps.setString(1, id);
                        ps.setInt(2, amount);
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                UUID uuid = UUID.fromString(rs.getString("UUID"));
                                String playerName = main.getLeaderboardHandler().getPlayerNames().get(uuid);
                                if (playerName == null) {
                                    playerName = rs.getString("NAME");
                                    if (playerName == null) playerName = "";
                                    main.getLeaderboardHandler().getPlayerNames().put(uuid, playerName);
                                }
                                times.add(new LeaderboardEntry(playerName, rs.getLong("bestTime")));
                            }
                        }
                    }
                }
                Bukkit.getScheduler().runTask(main, () -> result.complete(times));
            } catch (SQLException e) {
                e.printStackTrace();
                Bukkit.getScheduler().runTask(main, () -> result.complete(times));
            }
        });

        return result;
    }

}
