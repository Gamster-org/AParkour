package me.davidml16.aparkour.database.types;

import me.davidml16.aparkour.utils.AccountNames;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.pool.HikariPool;
import me.davidml16.aparkour.Main;
import me.davidml16.aparkour.data.LeaderboardEntry;
import me.davidml16.aparkour.managers.ColorManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class MySQL implements Database {

    private HikariDataSource hikari;

    private final String host;
    private final String user;
    private final String password;
    private final String database;
    private final int port;
    private final int poolSize;

    private final Main main;

    public MySQL(Main main) {
        this.main = main;
        this.host = main.getConfig().getString("MySQL.Host");
        this.user = main.getConfig().getString("MySQL.User");
        this.password = main.getConfig().getString("MySQL.Password");
        this.database = main.getConfig().getString("MySQL.Database");
        this.port = main.getConfig().getInt("MySQL.Port");
        this.poolSize = Math.max(2, Math.min(16, main.getConfig().getInt("MySQL.PoolSize", 6)));
    }

    @Override
    public void close() {
        if(hikari != null) {
            hikari.close();
        }
    }

    @Override
    public void open() {
        if (hikari != null)  return;

        try {
            HikariConfig config = getConfig();
            hikari = new HikariDataSource(config);

            Main.log.sendMessage(ColorManager.translate(
                    "    &aMySQL has been enabled! &7(HikariCP pool=" + poolSize + ")"));
        } catch (HikariPool.PoolInitializationException e) {
            Main.log.sendMessage(ColorManager.translate("    &cMySQL has an error on the conection! Now trying with SQLite..."));
            main.getStorage().changeToSQLite();
        }
    }

    private HikariConfig getConfig() {
        HikariConfig config = new HikariConfig();
        config.setPoolName("TKParkour-MySQL");
        config.setJdbcUrl("jdbc:mysql://" + this.host + ":" + this.port + "/" + this.database
                + "?useSSL=false&autoReconnect=true&characterEncoding=utf8");
        config.setUsername(this.user);
        config.setPassword(this.password);
        config.setDriverClassName("com.mysql.jdbc.Driver");
        config.setMaximumPoolSize(poolSize);
        config.setMinimumIdle(Math.min(2, poolSize));
        config.setConnectionTimeout(15000L);
        config.setIdleTimeout(60000L);
        config.setMaxLifetime(300000L);
        config.setLeakDetectionThreshold(15000L);
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");
        return config;
    }

    public void loadTables() {
        PreparedStatement statement = null;
        Connection connection = null;
        try {
            connection = hikari.getConnection();
            statement = connection.prepareStatement("CREATE TABLE IF NOT EXISTS ap_times (`UUID` varchar(40) NOT NULL, `parkourID` varchar(25) NOT NULL, `lastTime` bigint NOT NULL, `bestTime` bigint NOT NULL, PRIMARY KEY (`UUID`, `parkourID`));");
            statement.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            if(statement != null) {
                try {
                    statement.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if(connection != null) {
                try {
                    connection.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }

        PreparedStatement statement2 = null;
        Connection connection2 = null;
        try {
            connection2 = hikari.getConnection();
            statement2 = connection2.prepareStatement("CREATE TABLE IF NOT EXISTS ap_playernames (`UUID` varchar(40) NOT NULL, `NAME` varchar(40), PRIMARY KEY (`UUID`));");
            statement2.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            if(statement2 != null) {
                try {
                    statement2.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if(connection2 != null) {
                try {
                    connection2.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public void deleteParkourRows(String parkour) {
        Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
            PreparedStatement ps = null;
            Connection connection = null;
            try {
                connection = hikari.getConnection();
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
                if (connection != null) {
                    try {
                        connection.close();
                    } catch (SQLException throwables) {
                        throwables.printStackTrace();
                    }
                }
            }
        });
    }

    public boolean hasData(UUID uuid, String parkour) throws SQLException {
        PreparedStatement ps = null;
        ResultSet rs = null;
        Connection connection = null;
        try {
            connection = hikari.getConnection();
            ps = connection.prepareStatement("SELECT * FROM ap_times WHERE UUID = ? AND parkourID = ?");
            ps.setString(1, uuid.toString());
            ps.setString(2, parkour);
            rs = ps.executeQuery();

            if (rs.next()) {
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            if(ps != null) ps.close();
            if(rs != null) rs.close();
            if(connection != null) connection.close();
        }

        return false;
    }

    public void createData(UUID uuid, String parkour) throws SQLException {
        PreparedStatement ps = null;
        Connection connection = null;
        try {
            connection = hikari.getConnection();
            ps = connection.prepareStatement("REPLACE INTO ap_times (UUID,parkourID,lastTime,bestTime) VALUES(?,?,0,0)");
            ps.setString(1, uuid.toString());
            ps.setString(2, parkour);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            if(ps != null) ps.close();
            if(connection != null) connection.close();
        }
    }

    public boolean hasName(Player p) throws SQLException {
        PreparedStatement ps = null;
        ResultSet rs = null;
        Connection connection = null;
        try {
            connection = hikari.getConnection();
            ps = connection.prepareStatement("SELECT * FROM ap_playernames WHERE UUID = ?");
            ps.setString(1, p.getUniqueId().toString());
            rs = ps.executeQuery();

            if (rs.next()) {
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            if(ps != null) ps.close();
            if(rs != null) rs.close();
            if(connection != null) connection.close();
        }

        return false;
    }

    public void updatePlayerName(Player p) {
        String name = AccountNames.of(p);
        Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
            PreparedStatement ps = null;
            Connection connection = null;
            try {
                connection = hikari.getConnection();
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
                if (connection != null) {
                    try {
                        connection.close();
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
        Connection connection = null;
        try {
            connection =  hikari.getConnection();
            ps = connection.prepareStatement("SELECT * FROM ap_playernames WHERE UUID = ?");
            ps.setString(1, uuid);
            rs = ps.executeQuery();

            if (rs.next()) {
                return rs.getString("NAME");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            if(ps != null) ps.close();
            if(rs != null) rs.close();
            if(connection != null) connection.close();
        }


        return "";
    }

    public String getPlayerUUID(String name) throws SQLException {
        PreparedStatement ps = null;
        ResultSet rs = null;
        Connection connection = null;
        try {
            connection =  hikari.getConnection();
            ps = connection.prepareStatement("SELECT * FROM ap_playernames WHERE NAME = ?");
            ps.setString(1, name);
            rs = ps.executeQuery();

            if (rs.next()) {
                return rs.getString("UUID");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            if(ps != null) ps.close();
            if(rs != null) rs.close();
            if(connection != null) connection.close();
        }

        return "";
    }

    public Long getLastTime(UUID uuid, String parkour) throws SQLException {
        PreparedStatement ps = null;
        ResultSet rs = null;
        Connection connection = null;
        try {
            connection = hikari.getConnection();
            ps = connection.prepareStatement("SELECT * FROM ap_times WHERE UUID = ? AND parkourID = ?");
            ps.setString(1, uuid.toString());
            ps.setString(2, parkour);

            rs = ps.executeQuery();
            while (rs.next()) {
                return rs.getLong("lastTime");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            if(ps != null) ps.close();
            if(rs != null) rs.close();
            if(connection != null) connection.close();
        }

        return 0L;
    }

    public Long getBestTime(UUID uuid, String parkour) throws SQLException {
        PreparedStatement ps = null;
        ResultSet rs = null;
        Connection connection = null;
        try {
            connection = hikari.getConnection();
            ps = connection.prepareStatement("SELECT * FROM ap_times WHERE UUID = ? AND parkourID = ?");
            ps.setString(1, uuid.toString());
            ps.setString(2, parkour);

            rs = ps.executeQuery();
            while (rs.next()) {
                return rs.getLong("bestTime");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            if(ps != null) ps.close();
            if(rs != null) rs.close();
            if(connection != null) connection.close();
        }

        return 0L;
    }

    public void setTimes(UUID uuid, Long lastTime, Long bestTime, String parkour) {
        Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
            PreparedStatement ps = null;
            Connection connection = null;
            try {
                connection = hikari.getConnection();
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
                if (connection != null) {
                    try {
                        connection.close();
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

    /** One connection: SELECT all rows for UUID, INSERT IGNORE missing courses. Always completes. */
    private CompletableFuture<Map<String, Long>> loadPlayerTimes(UUID uuid, boolean lastTime) {
        CompletableFuture<Map<String, Long>> result = new CompletableFuture<>();
        Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
            HashMap<String, Long> times = new HashMap<>();
            try {
                List<String> parkours = resolveParkourIds();
                try (Connection connection = hikari.getConnection()) {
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
                            "INSERT IGNORE INTO ap_times (UUID,parkourID,lastTime,bestTime) VALUES(?,?,0,0)")) {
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
            // Single connection + JOIN — never nest getPlayerName() while holding a pool connection
            try (Connection connection = hikari.getConnection();
                 PreparedStatement ps = connection.prepareStatement(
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

                Bukkit.getScheduler().runTask(main, () -> result.complete(times));
            } catch (SQLException e) {
                e.printStackTrace();
                Bukkit.getScheduler().runTask(main, () -> result.complete(times));
            }
        });

        return result;
    }

}