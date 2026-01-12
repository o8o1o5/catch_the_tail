package dev.o8o1o5.catchTheTail.manager;

import org.bukkit.entity.Player;

import java.util.*;

public class TargetManager {
    private final Map<UUID, UUID> targetMap = new HashMap<>(); // Key: Hunter, Value: Target
    private final Map<UUID, UUID> reverseTargetMap = new HashMap<>(); // Key: Target, Value: Hunter

    public void setupTargets(List<Player> players) {
        targetMap.clear();
        reverseTargetMap.clear();
        Collections.shuffle(players);
        for (int i = 0; i < players.size(); i++) {
            UUID hunterId = players.get(i).getUniqueId();
            UUID targetId = players.get((i + 1) % players.size()).getUniqueId();
            targetMap.put(hunterId, targetId);
            reverseTargetMap.put(targetId, hunterId);
        }
    }

    public UUID getTarget(UUID hunterId) {
        return targetMap.get(hunterId);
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
