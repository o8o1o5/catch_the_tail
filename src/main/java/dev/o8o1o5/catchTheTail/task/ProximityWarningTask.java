package dev.o8o1o5.catchTheTail.task;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ProximityWarningTask extends BukkitRunnable {

    private final CatchTheTail plugin;
    private final Map<UUID, Integer> playerCooldowns = new HashMap<>();
    private static final int MAX_DISTANCE = 150;
    private static final int MAX_INTERVAL_TICKS = 40; // 2 seconds
    private static final int MIN_INTERVAL_TICKS = 5;  // 0.25 seconds

    public ProximityWarningTask(CatchTheTail plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        if (!plugin.getGameManager().isGameInProgress()) {
            this.cancel();
            return;
        }

        for (Player targetPlayer : Bukkit.getOnlinePlayers()) {
            if (targetPlayer.getGameMode() != GameMode.SURVIVAL) {
                continue;
            }

            UUID targetId = targetPlayer.getUniqueId();
            UUID hunterId = plugin.getGameManager().getTargetManager().getHunter(targetId);

            if (hunterId == null) {
                continue;
            }

            Player hunterPlayer = Bukkit.getPlayer(hunterId);

            if (hunterPlayer == null || !hunterPlayer.isOnline() || hunterPlayer.getGameMode() != GameMode.SURVIVAL) {
                continue;
            }

            // '심판' 상태인 플레이어는 경고를 받지 않음
            if (plugin.getGameManager().isPlayerJudged(targetId)) {
                continue;
            }

            if (!hunterPlayer.getWorld().equals(targetPlayer.getWorld())) {
                continue;
            }

            double distance = hunterPlayer.getLocation().distance(targetPlayer.getLocation());

            int currentCooldown = playerCooldowns.getOrDefault(targetId, 0);
            if (currentCooldown > 0) {
                playerCooldowns.put(targetId, currentCooldown - 10); // Task runs every 10 ticks
                continue;
            }


            if (distance <= MAX_DISTANCE) {
                // Calculate interval based on distance
                double progress = distance / MAX_DISTANCE; // 0.0 (close) to 1.0 (far)
                int interval = MIN_INTERVAL_TICKS + (int) ((MAX_INTERVAL_TICKS - MIN_INTERVAL_TICKS) * progress);

                targetPlayer.playSound(targetPlayer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.5f, 1.5f);
                playerCooldowns.put(targetId, interval);
            }
        }
    }
}
