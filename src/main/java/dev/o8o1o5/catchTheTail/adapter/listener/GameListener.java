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
        UUID hunterTargetId = null;
        if (killerGamePlayer != null && gameManager.getActiveGameSession() != null) {
            hunterTargetId = gameManager.getActiveGameSession().getTargetManager().getTarget(killerGamePlayer.getPlayerUuid());
        }

        // Case 1: Natural Death or non-player killer
        // Case 2: Wrong Kill
        boolean isWrongKill = killerGamePlayer != null && !victimGamePlayer.getPlayerUuid().equals(hunterTargetId);

        if (killerGamePlayer == null || isWrongKill) {
            event.getDrops().clear();
            event.setKeepInventory(true);
            event.setKeepLevel(true);

            // Respawn logic must be handled here because it needs the plugin instance for the scheduler
            // and is a direct consequence of the death event itself.
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (victimGamePlayer.isOnline()) {
                        victimGamePlayer.getBukkitPlayer().spigot().respawn();

                        // For wrong kills, teleport to a safe place. For natural death, they go to prison.
                        if (isWrongKill) {
                            Location safeLocation = gameManager.getRandomSafeLocation();
                            if (safeLocation == null) {
                                safeLocation = Bukkit.getWorlds().get(0).getSpawnLocation();
                            }
                            victimGamePlayer.teleport(safeLocation);
                            victimGamePlayer.setGameMode(GameMode.SURVIVAL);
                        }
                    }
                }
            }.runTaskLater(plugin, 1L);
        }
        // Case 3: Correct Kill - Let items drop normally.
    }
}

