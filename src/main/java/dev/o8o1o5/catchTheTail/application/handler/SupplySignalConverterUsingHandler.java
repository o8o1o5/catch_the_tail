package dev.o8o1o5.catchTheTail.application.handler;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.domain.event.SupplySignalConverterUsedEvent;
import dev.o8o1o5.catchTheTail.domain.player.CrateTrackingMode;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.Random;

public class SupplySignalConverterUsingHandler implements Listener {

    private final Random random = new Random();

    public SupplySignalConverterUsingHandler(CatchTheTail plugin) { // Changed constructor

    }

    @EventHandler
    public void onSupplySignalConverterUsed(SupplySignalConverterUsedEvent event) {
        GamePlayer gamePlayer = event.getGamePlayer();
        Player player = gamePlayer.getBukkitPlayer();

        CrateTrackingMode currentMode = gamePlayer.getCrateTrackingMode();
        CrateTrackingMode nextMode = currentMode.getNext();
        gamePlayer.setCrateTrackingMode(nextMode);

        player.sendMessage(ChatColor.YELLOW + "보급상자 추적 모드: " + ChatColor.GOLD + nextMode.getDisplayName());
    }
}
