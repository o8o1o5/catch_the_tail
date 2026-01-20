package dev.o8o1o5.catchTheTail.application.gameTarget;

import dev.o8o1o5.catchTheTail.CatchTheTail; // Add this import
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer; // Add this import
import dev.o8o1o5.catchTheTail.domain.player.PlayerRole; // Add this import

import java.util.*;

public class TargetManager {
    private final Map<UUID, UUID> targetMap = new HashMap<>(); // Key: Hunter, Value: Target
    private final Map<UUID, UUID> reverseTargetMap = new HashMap<>(); // Key: Target, Value: Hunter
    private final PlayerManager playerManager;
    private final CatchTheTail plugin; // Add plugin field

    public TargetManager(CatchTheTail plugin, PlayerManager playerManager) { // Modify constructor
        this.plugin = plugin;
        this.playerManager = playerManager;
    }

    public void setupTargets(List<UUID> playerUuids) {
        targetMap.clear();
        reverseTargetMap.clear();
        Collections.shuffle(playerUuids); // Shuffle the list of player UUIDs

        // Assign roles and setup targets
        for (int i = 0; i < playerUuids.size(); i++) {
            UUID hunterId = playerUuids.get(i);
            UUID targetId = playerUuids.get((i + 1) % playerUuids.size());

            targetMap.put(hunterId, targetId);
            reverseTargetMap.put(targetId, hunterId);

            // Set role for hunter
            GamePlayer hunterGamePlayer = playerManager.getGamePlayer(hunterId);
            if (hunterGamePlayer != null) {
                hunterGamePlayer.setRole(PlayerRole.HUNTER);
            }

            // Set role for target (only if not already set as HUNTER from previous iteration)
            GamePlayer targetGamePlayer = playerManager.getGamePlayer(targetId);
            if (targetGamePlayer != null && targetGamePlayer.getRole() != PlayerRole.HUNTER) {
                targetGamePlayer.setRole(PlayerRole.TARGET);
            }
        }
    }

    public UUID getTarget(UUID hunterId) {
        UUID targetId = targetMap.get(hunterId);
        // Log when getTarget is called and what it returns
        this.plugin.getLogger().info("TargetManager.getTarget called for hunterId: " + hunterId + ", returning targetId: " + targetId);
        return targetId;
    }

    public UUID getHunter(UUID targetId) {
        return reverseTargetMap.get(targetId);
    }

    public void updateTarget(UUID hunterId, UUID newTargetId) {
        // 기존 관계 제거
        UUID oldTargetId = targetMap.get(hunterId);
        if (oldTargetId != null) {
            reverseTargetMap.remove(oldTargetId);
        }

        // 새로운 관계 설정
        targetMap.put(hunterId, newTargetId);
        reverseTargetMap.put(newTargetId, hunterId);
    }

    public void removeTarget(UUID victimId) {
        // 피해자가 타겟이었던 관계에서 제거
        UUID hunterOfVictim = reverseTargetMap.remove(victimId);
        if (hunterOfVictim != null) {
            targetMap.remove(hunterOfVictim);
        }

        // 피해자가 헌터였던 관계에서 제거
        UUID targetOfVictim = targetMap.remove(victimId);
        if (targetOfVictim != null) {
            reverseTargetMap.remove(targetOfVictim);
        }
    }
}
