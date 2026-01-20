package dev.o8o1o5.catchTheTail.application;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.domain.event.SupplySignalConverterUsedEvent;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.application.game.GameManager;
import dev.o8o1o5.catchTheTail.domain.player.CrateTrackingMode;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.Random;

public class SupplySignalConverterHandler implements Listener {

    private final PlayerManager playerManager;
    private final GameManager gameManager; // Changed from TargetManager
    private final Random random = new Random();

    public SupplySignalConverterHandler(CatchTheTail plugin) { // Changed constructor
        this.playerManager = plugin.getPlayerManager();
        this.gameManager = plugin.getGameManager();
    }

    @EventHandler
    public void onSupplySignalConverterUsed(SupplySignalConverterUsedEvent event) {
        Player player = event.getPlayer();
        GamePlayer gamePlayer = playerManager.getGamePlayer(player.getUniqueId());

        CrateTrackingMode currentMode = gamePlayer.getCrateTrackingMode();
        CrateTrackingMode nextMode = currentMode.getNext();
        gamePlayer.setCrateTrackingMode(nextMode);

        player.sendMessage(ChatColor.YELLOW + "보급상자 추적 모드: " + ChatColor.GOLD + nextMode.getDisplayName());
    }
}
