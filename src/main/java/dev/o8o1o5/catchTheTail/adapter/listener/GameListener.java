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
        plugin.getLogger().info("onPlayerDeath called for victim: " + event.getEntity().getName());
        plugin.getLogger().info("  - Victim's current GameMode: " + event.getEntity().getGameMode());

        if (!gameManager.isGameInProgress()) {
            plugin.getLogger().info("onPlayerDeath: Game is not in progress. Returning.");
            return;
        }

        Player bukkitVictim = event.getEntity();
        GamePlayer victimGamePlayer = playerManager.getGamePlayer(bukkitVictim.getUniqueId());

        if (victimGamePlayer == null) {
            plugin.getLogger().info("onPlayerDeath: Victim is not a GamePlayer. Returning.");
            return; // Not a game player
        }

        Player bukkitKiller = bukkitVictim.getKiller();
        GamePlayer killerGamePlayer = (bukkitKiller != null) ? playerManager.getGamePlayer(bukkitKiller.getUniqueId()) : null;

        plugin.getLogger().info("onPlayerDeath: Killer present: " + (killerGamePlayer != null));
        if (killerGamePlayer != null) {
            plugin.getLogger().info("  - Killer's name: " + killerGamePlayer.getBukkitPlayer().getName());
        }

        // Delegate all core game logic to GameManager
        gameManager.handlePlayerDeath(victimGamePlayer, killerGamePlayer);
        plugin.getLogger().info("onPlayerDeath: gameManager.handlePlayerDeath called.");


        // --- Handle event-specific outcomes that require the 'event' object ---
        // Determine if it's a wrong kill (same logic as before)
        UUID hunterTargetId = null;
        if (killerGamePlayer != null && gameManager.getActiveGameSession() != null) {
            hunterTargetId = gameManager.getActiveGameSession().getTargetManager().getTarget(killerGamePlayer.getPlayerUuid());
        }
        boolean isWrongKill = killerGamePlayer != null && !victimGamePlayer.getPlayerUuid().equals(hunterTargetId);
        plugin.getLogger().info("onPlayerDeath: isWrongKill: " + isWrongKill);

        // Always clear drops, keep inventory, and keep level for all death types.
        event.getDrops().clear();
        event.setKeepInventory(true);
        event.setKeepLevel(true);
        plugin.getLogger().info("onPlayerDeath: Drops cleared, inventory/level kept.");


        // 자연사 또는 잘못된 살해 시 리스폰은 PlayerRespawnEvent 핸들러에서 처리됩니다.
        // 올바른 살해는 GameSession에서 SPECTATOR 모드를 설정합니다.
        if (killerGamePlayer == null || isWrongKill) {
            plugin.getLogger().info("onPlayerDeath: Natural death or wrong kill detected. Cancelling event and delegating respawn to GameManager.");
            event.setCancelled(true); // Prevent default death screen and respawn process
            // 이 경우 리스폰 처리는 PlayerRespawnEvent에서 담당합니다.
            // 아이템 페널티는 GameManager.handlePlayerDeath에서 이미 처리되었습니다.
            if (victimGamePlayer.isOnline()) { // Only respawn if player is still online
                gameManager.handleRespawnForNaturalDeathOrWrongKill(victimGamePlayer);
                plugin.getLogger().info("onPlayerDeath: Called gameManager.handleRespawnForNaturalDeathOrWrongKill for " + bukkitVictim.getName());
            } else {
                plugin.getLogger().info("onPlayerDeath: Victim " + bukkitVictim.getName() + " went offline before forced immediate respawn via GameManager.");
            }
        } else {
            plugin.getLogger().info("onPlayerDeath: Correct kill detected. Cancelling event and setting victim to SPECTATOR mode.");
            event.setCancelled(true); // Prevent default death screen for correct kills as well.

            // Ensure the victim is in spectator mode and at their death location
            if (victimGamePlayer.isOnline()) {
                bukkitVictim.setGameMode(GameMode.SPECTATOR);
                bukkitVictim.teleport(bukkitVictim.getLocation()); // Teleport to current location to refresh client state
                victimGamePlayer.sendMessage("§c당신은 탈락했습니다. 이제부터 관전 모드입니다."); // Re-send message in case it was missed
            } else {
                plugin.getLogger().warning("onPlayerDeath: Victim " + bukkitVictim.getName() + " went offline before being set to SPECTATOR mode.");
            }
        }
        plugin.getLogger().info("onPlayerDeath: Finished processing for victim: " + bukkitVictim.getName());
    }

    @EventHandler
    public void onPlayerRespawn(org.bukkit.event.player.PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        GamePlayer gamePlayer = playerManager.getGamePlayer(player.getUniqueId());

        plugin.getLogger().info("onPlayerRespawn called for player: " + player.getName() + " (UUID: " + player.getUniqueId() + ")");
        plugin.getLogger().info("  - gamePlayer exists: " + (gamePlayer != null));
        plugin.getLogger().info("  - gameManager.isGameInProgress(): " + gameManager.isGameInProgress());
        plugin.getLogger().info("  - player.getGameMode(): " + player.getGameMode());


        if (gamePlayer == null) {
            plugin.getLogger().warning("onPlayerRespawn: gamePlayer is null for " + player.getName() + ". Returning.");
            return;
        }
        if (!gameManager.isGameInProgress()) {
            plugin.getLogger().warning("onPlayerRespawn: Game is not in progress for " + player.getName() + ". Returning.");
            return;
        }

        // 자연사 또는 잘못된 살해로 인한 리스폰일 경우
        // 이 로직은 이제 GameManager.handleRespawnForNaturalDeathOrWrongKill에서 직접 처리됩니다.
        // 올바른 살해는 GameSession에서 SPECTATOR 모드를 설정합니다.
        if (player.getGameMode() != GameMode.SPECTATOR) {
            plugin.getLogger().info("onPlayerRespawn: Player " + player.getName() + " is NOT in SPECTATOR mode. This path should ideally not be taken anymore as respawn is handled by GameManager directly.");
        } else {
            plugin.getLogger().info("onPlayerRespawn: Player " + player.getName() + " IS in SPECTATOR mode. Skipping custom respawn logic.");
        }
        plugin.getLogger().info("onPlayerRespawn: Final event.getRespawnLocation() for " + player.getName() + ": " + event.getRespawnLocation().toVector().toString());
        plugin.getLogger().info("onPlayerRespawn: Final gamePlayer.getBukkitPlayer().getGameMode() for " + player.getName() + ": " + gamePlayer.getBukkitPlayer().getGameMode());
    }


}
