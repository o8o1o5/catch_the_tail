package dev.o8o1o5.catchTheTail.adapter.listener;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.game.GameManager;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.UUID;

public class GameListener implements Listener {
    private final CatchTheTail plugin;
    private final PlayerManager playerManager;
    private final GameManager gameManager;

    public GameListener(CatchTheTail plugin) {
        this.plugin = plugin;
        this.playerManager = plugin.getPlayerManager();
        this.gameManager = plugin.getGameManager();
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!gameManager.isGameInProgress()) {
            return;
        }

        Player bukkitVictim = event.getEntity();
        GamePlayer victimGamePlayer = playerManager.getGamePlayer(bukkitVictim.getUniqueId());

        if (victimGamePlayer == null) {
            return; // Not a game player
        }

        Player bukkitKiller = bukkitVictim.getKiller();
        GamePlayer killerGamePlayer = (bukkitKiller != null) ? playerManager.getGamePlayer(bukkitKiller.getUniqueId()) : null;


        // Delegate all core game logic to GameManager
        gameManager.handlePlayerDeath(victimGamePlayer, killerGamePlayer);


        // --- Handle event-specific outcomes that require the 'event' object ---
        // Determine if it's a wrong kill (same logic as before)
        UUID hunterTargetId = null;
        if (killerGamePlayer != null && gameManager.getActiveGameSession() != null) {
            hunterTargetId = gameManager.getActiveGameSession().getTargetManager().getTarget(killerGamePlayer.getPlayerUuid());
        }
        boolean isWrongKill = killerGamePlayer != null && !victimGamePlayer.getPlayerUuid().equals(hunterTargetId);

        // Always clear drops, keep inventory, and keep level for all death types.
        event.getDrops().clear();
        event.setKeepInventory(true);
        event.setKeepLevel(true);

        // Respawn logic for natural deaths and wrong kills.
        // Correct kills lead to SPECTATOR mode, handled in GameSession.
        if (killerGamePlayer == null || isWrongKill) { // If natural death or wrong kill
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (victimGamePlayer.isOnline()) {
                        victimGamePlayer.getBukkitPlayer().spigot().respawn();
                        Location safeLocation = gameManager.getRandomSafeLocation();
                        if (safeLocation == null) {
                            safeLocation = Bukkit.getWorlds().get(0).getSpawnLocation();
                        }
                        victimGamePlayer.teleport(safeLocation);
                        victimGamePlayer.setGameMode(GameMode.SURVIVAL); // Ensure they are in survival
                    }
                }
            }.runTaskLater(plugin, 1L);
        }
    }
}

