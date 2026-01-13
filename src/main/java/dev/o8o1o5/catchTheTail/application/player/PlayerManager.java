package dev.o8o1o5.catchTheTail.application.player;

import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerManager implements Listener {

    private final Map<UUID, GamePlayer> gamePlayers = new HashMap<>();
    private final JavaPlugin plugin;

    public PlayerManager(JavaPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
        // Initialize GamePlayer for players already online when the plugin starts
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            addPlayer(onlinePlayer);
        }
    }

    /**
     * Adds a new GamePlayer to the manager when a player joins the server.
     * If the player already has a GamePlayer object (e.g., re-joining during a game),
     * it updates the Bukkit Player reference.
     * @param bukkitPlayer The Bukkit Player object.
     */
    public void addPlayer(Player bukkitPlayer) {
        UUID uuid = bukkitPlayer.getUniqueId();
        if (gamePlayers.containsKey(uuid)) {
            // Player re-joined, update their Bukkit Player reference
            gamePlayers.get(uuid).updateBukkitPlayerReference(bukkitPlayer);
            Bukkit.getLogger().info("Updated GamePlayer reference for " + bukkitPlayer.getName());
        } else {
            // New player, create a new GamePlayer object
            GamePlayer newGamePlayer = new GamePlayer(uuid, bukkitPlayer);
            gamePlayers.put(uuid, newGamePlayer);
            Bukkit.getLogger().info("Created new GamePlayer for " + bukkitPlayer.getName());
        }
    }

    /**
     * Removes a GamePlayer from the manager when a player quits the server.
     * In a minigame context, you might want to keep the GamePlayer object
     * if the game is active and the player might rejoin, but for now, we remove it.
     * More sophisticated logic can be added here later (e.g., marking as 'offline').
     * @param playerUuid The UUID of the player.
     */
    public void removePlayer(UUID playerUuid) {
        // For now, simply remove. In a game, you might mark as offline or handle game state differently.
        GamePlayer removedPlayer = gamePlayers.remove(playerUuid);
        if (removedPlayer != null) {
            Bukkit.getLogger().info("Removed GamePlayer for " + Bukkit.getOfflinePlayer(playerUuid).getName());
        }
    }

    /**
     * Retrieves a GamePlayer object by its UUID.
     * @param playerUuid The UUID of the player.
     * @return The GamePlayer object, or null if not found.
     */
    public GamePlayer getGamePlayer(UUID playerUuid) {
        return gamePlayers.get(playerUuid);
    }

    /**
     * Retrieves a GamePlayer object by its Bukkit Player instance.
     * @param bukkitPlayer The Bukkit Player object.
     * @return The GamePlayer object, or null if not found.
     */
    public GamePlayer getGamePlayer(Player bukkitPlayer) {
        return gamePlayers.get(bukkitPlayer.getUniqueId());
    }

    /**
     * Returns an unmodifiable collection of all active GamePlayer objects.
     * @return Collection of GamePlayer objects.
     */
    public Collection<GamePlayer> getAllGamePlayers() {
        return Collections.unmodifiableCollection(gamePlayers.values());
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        addPlayer(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        removePlayer(event.getPlayer().getUniqueId());
    }
}
