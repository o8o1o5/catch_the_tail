package dev.o8o1o5.catchTheTail.application.game;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.application.gameTarget.TargetManager;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import dev.o8o1o5.catchTheTail.domain.player.PlayerRole;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class GameManager {
    private final CatchTheTail plugin;
    private final PlayerManager playerManager;
    private GameSession activeGameSession; // Manage active game session

    public enum StartGameResult {
        SUCCESS,
        NOT_ENOUGH_PLAYERS,
        ALREADY_IN_PROGRESS
    }

    public GameManager(CatchTheTail plugin) {
        this.plugin = plugin;
        this.playerManager = plugin.getPlayerManager();
        this.activeGameSession = null; // No game active initially
    }

    public StartGameResult startLobbyGame() {
        if (isGameInProgress()) {
            return StartGameResult.ALREADY_IN_PROGRESS;
        }

        List<UUID> playerUuids = playerManager.getAllGamePlayers().stream()
                .filter(gp -> gp.isOnline() && gp.getRole() == PlayerRole.LOBBY)
                .map(GamePlayer::getPlayerUuid)
                .collect(Collectors.toList());

        if (playerUuids.size() < 2) {
            return StartGameResult.NOT_ENOUGH_PLAYERS;
        }

        startGame(playerUuids);
        return StartGameResult.SUCCESS;
    }

    public void startGame(List<UUID> playerUuids) {
        if (activeGameSession != null && activeGameSession.isGameInProgress()) {
            activeGameSession.stopGame(); // Stop any ongoing game
        }
        this.activeGameSession = new GameSession(plugin, playerManager, plugin.getItemManager()); // Create new session
        this.activeGameSession.startGame(playerUuids);
    }

    public void tick() {
        if (activeGameSession != null) {
            activeGameSession.tick();
        }
    }

    public void stopGame() {
        if (activeGameSession != null) {
            activeGameSession.stopGame();
            this.activeGameSession = null; // Clear the session
        }
    }

    public void handleTargetInheritance(UUID killerId, UUID victimId) {
        if (activeGameSession != null) {
            activeGameSession.handleTargetInheritance(killerId, victimId);
        }
    }

    public Location getRandomSafeLocation() {
        if (activeGameSession != null) {
            return activeGameSession.getRandomSafeLocation();
        }
        return null; // Or throw exception, or default safe location
    }

    public boolean isGameInProgress() {
        return activeGameSession != null && activeGameSession.isGameInProgress();
    }

    public void forceStartGame(UUID playerUuid) {
        if (activeGameSession == null || !activeGameSession.isGameInProgress()) {
            // If no game is running, start a new one with just this player
            List<UUID> playerUuids = new java.util.ArrayList<>();
            playerUuids.add(playerUuid);
            startGame(playerUuids);
        } else {
            // If a game is running, maybe add this player? Or log an error.
            // For now, consistent with original, just start new if none.
            // If you want to add to existing game, GameSession would need an addPlayer method.
            plugin.getLogger().warning("forceStartGame: Cannot force start, a game is already in progress. Consider adding player to active session logic.");
        }
    }

    public void handlePlayerDeath(GamePlayer victimGamePlayer, GamePlayer killerGamePlayer) {
        if (!isGameInProgress() || victimGamePlayer == null) {
            return;
        }

        GameSession activeSession = getActiveGameSession();
        if (activeSession == null) {
            plugin.getLogger().warning("handlePlayerDeath: Game is marked as in progress, but no active session found.");
            return;
        }

        // Natural Death or Non-Game-Player Killer
        if (killerGamePlayer == null) {
            Bukkit.broadcastMessage("§7[사망] §f" + victimGamePlayer.getBukkitPlayer().getName() + "님이 자연사했습니다.");
            applyItemPenalty(victimGamePlayer); // Clear all items and re-give starting kit
            return; // Early exit for natural death
        }


        // Player-on-Player Kill
        UUID hunterTargetId = activeSession.getTargetManager().getTarget(killerGamePlayer.getPlayerUuid());

        // Correct Kill
        if (victimGamePlayer.getPlayerUuid().equals(hunterTargetId)) {
            String killerName = killerGamePlayer.isOnline() ? killerGamePlayer.getBukkitPlayer().getName() : Bukkit.getOfflinePlayer(killerGamePlayer.getPlayerUuid()).getName();
            String victimName = victimGamePlayer.isOnline() ? victimGamePlayer.getBukkitPlayer().getName() : Bukkit.getOfflinePlayer(victimGamePlayer.getPlayerUuid()).getName();
            Bukkit.broadcastMessage("§a[사냥] §f" + killerName + "님이 타겟 " + victimName + " 님을 사냥했습니다!");
            activeSession.handleTargetInheritance(killerGamePlayer.getPlayerUuid(), victimGamePlayer.getPlayerUuid());
        }
        // Wrong Kill
        else {
            String killerName = killerGamePlayer.isOnline() ? killerGamePlayer.getBukkitPlayer().getName() : Bukkit.getOfflinePlayer(killerGamePlayer.getPlayerUuid()).getName();
            Bukkit.broadcastMessage("§c[범죄] §f" + killerName + "님이 엉뚱한 사람을 죽였습니다!");

            // Penalize Killer with debuffs and max health reduction
            if (killerGamePlayer.isOnline()) {
                Player bukkitKiller = killerGamePlayer.getBukkitPlayer();
                // Debuffs on the spot for 10 seconds
                bukkitKiller.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 20 * 10, 0)); // Blindness for 10s
                bukkitKiller.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20 * 10, 4)); // Slowness V for 10s

                // Reduce max health by 4.0
                AttributeInstance maxHealth = bukkitKiller.getAttribute(Attribute.MAX_HEALTH);
                if (maxHealth != null) {
                    double newHealth = Math.max(2.0, maxHealth.getBaseValue() - 4.0); // Min health 1 heart
                    maxHealth.setBaseValue(newHealth);
                    killerGamePlayer.sendMessage("§c[패널티] §f잘못된 살인으로 최대 체력이 4 감소했습니다.");
                }
                killerGamePlayer.sendMessage("§c[패널티] §f잘못된 살인으로 10초간 속박, 실명 효과를 받습니다!");
            }
            applyItemPenalty(killerGamePlayer); // This call remains for wrong kills.

            // Protect Victim
            victimGamePlayer.sendMessage("§e잘못된 살인을 당해 아이템이 보존되어 즉시 부활합니다.");
        }
    }

    public void useCompassOfHatred(GamePlayer hunterGamePlayer, boolean isSacrifice, ItemStack compassItem) {
        plugin.getLogger().info("useCompassOfHatred called for hunter: " + (hunterGamePlayer != null ? hunterGamePlayer.getBukkitPlayer().getName() : "N/A") + ", isSacrifice: " + isSacrifice);

        if (!isGameInProgress() || hunterGamePlayer == null || !hunterGamePlayer.isOnline()) {
            plugin.getLogger().info("  - Returning: Game not in progress or hunter is null/offline.");
            return;
        }

        // --- NEW: Reload enhancement states from the compass item ---
        plugin.getCompassEnhancementHandler().loadEnhancementsFromCompass(hunterGamePlayer, compassItem);

        plugin.getLogger().info("  - Hunter " + hunterGamePlayer.getBukkitPlayer().getName() + "'s Compass Level: " + hunterGamePlayer.getCompassLevel());
        // Level 0 check
        if (hunterGamePlayer.getCompassLevel() == 0) {
            hunterGamePlayer.sendMessage("§c나침반이 아직 활성화되지 않았습니다. 보급 상자를 열어 포인트를 획득하세요.");
            plugin.getLogger().info("  - Returning: Compass level is 0.");
            return;
        }

        UUID targetUUID = getTargetManager().getTarget(hunterGamePlayer.getPlayerUuid());
        if (targetUUID == null) {
            hunterGamePlayer.sendMessage("§e추적할 타겟이 없습니다.");
            plugin.getLogger().info("  - Returning: No target UUID found for hunter.");
            return;
        }

        GamePlayer targetGamePlayer = playerManager.getGamePlayer(targetUUID);
        Player bukkitHunter = hunterGamePlayer.getBukkitPlayer();
        if (targetGamePlayer == null || !targetGamePlayer.isOnline() || !bukkitHunter.getWorld().equals(targetGamePlayer.getBukkitPlayer().getWorld())) {
            hunterGamePlayer.sendMessage("§c타겟을 찾을 수 없거나 다른 차원에 있습니다.");
            plugin.getLogger().info("  - Returning: Target " + (targetGamePlayer != null ? targetGamePlayer.getBukkitPlayer().getName() : "N/A") + " is null, offline, or in a different world.");
            return;
        }
        Player bukkitTarget = targetGamePlayer.getBukkitPlayer();
        long currentTime = System.currentTimeMillis();

        if (isSacrifice) {
            plugin.getLogger().info("  - Performing sacrifice action.");
            bukkitTarget.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 200, 0)); // 10초
            compassItem.setAmount(compassItem.getAmount() - 1);
            bukkitHunter.playSound(bukkitHunter.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0f, 1.0f);
            hunterGamePlayer.sendMessage("§b[특수] §f나침반을 파괴하여 타겟(" + bukkitTarget.getName() + ")에게 10초간 발광 효과를 부여했습니다!");
            targetGamePlayer.sendMessage("§c[경고] §f추격자가 나침반을 파괴하여 당신의 위치를 10초간 드러냅니다!");
        } else {
            if (currentTime < hunterGamePlayer.getCompassCooldownEnd()) {
                long remainingSeconds = (hunterGamePlayer.getCompassCooldownEnd() - currentTime) / 1000;
                hunterGamePlayer.sendMessage("§e나침반 재사용 대기시간: " + remainingSeconds + "초");
                plugin.getLogger().info("  - Returning: Compass is on cooldown. Remaining: " + remainingSeconds + "s.");
                return;
            }

            bukkitHunter.setCompassTarget(bukkitTarget.getLocation());
            plugin.getLogger().info("  - Compass target set for " + bukkitHunter.getName() + " to " + bukkitTarget.getName() + " at " + bukkitTarget.getLocation().toVector().toString());

            long cooldownDurationMillis;
            String message;

            int compassLevel = hunterGamePlayer.getCompassLevel();
            switch (compassLevel) {
                case 1:
                    cooldownDurationMillis = 60 * 1000;
                    message = "§a나침반이 타겟(" + bukkitTarget.getName() + ")을 가리킵니다.";
                    break;
                case 2:
                    cooldownDurationMillis = 30 * 1000;
                    message = "§a나침반이 타겟(" + bukkitTarget.getName() + ")을 가리킵니다.";
                    break;
                case 3:
                default: // Handle levels above 3 as level 3
                    cooldownDurationMillis = 15 * 1000;
                    int distance = (int) bukkitHunter.getLocation().distance(bukkitTarget.getLocation());
                    message = "§a나침반이 타겟(" + bukkitTarget.getName() + ")을 가리킵니다. [거리: " + distance + "m]";
                    break;
            }

            // 재사용 대기시간 감소 모듈 적용
            long reductionAmountMillis = (long)hunterGamePlayer.getCompassCooldownReductionAmount() * 1000L; // 초를 밀리초로 변환
            cooldownDurationMillis = Math.max(1000L, cooldownDurationMillis - reductionAmountMillis); // 최소 1초 (1000ms) 쿨다운
            plugin.getLogger().info("  - Cooldown duration: " + (cooldownDurationMillis / 1000) + "s (after reduction).");

            if (targetGamePlayer.isJudged()) {
                hunterGamePlayer.sendMessage("§e[정보] §f타겟 " + bukkitTarget.getName() + "님은 현재 '심판' 상태이므로 추적 경고를 받지 않습니다.");
            } else {
                            hunterGamePlayer.sendMessage(message);
                            // 발광 모듈 로직 추가
                            if (hunterGamePlayer.hasCompassGlowingModule()) {
                                bukkitTarget.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 20 * 3, 0)); // 3초 (20틱 * 3초)
                            }
                            bukkitHunter.playSound(bukkitHunter.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);                if (!hunterGamePlayer.hasCompassStealthModule()) { // 잠행 모듈이 없으면 경고 메시지 전송
                    targetGamePlayer.sendMessage("§6[경고] §f누군가 당신을 추적했습니다!");
                }
            }
            
            hunterGamePlayer.setCompassCooldownEnd(currentTime + cooldownDurationMillis);
            plugin.getLogger().info("  - Compass cooldown set for " + (cooldownDurationMillis / 1000) + " seconds.");
        }
    }

    public void useLanceOfRetribution(GamePlayer userGamePlayer, ItemStack lanceItem) {
        if (!isGameInProgress() || userGamePlayer == null || !userGamePlayer.isOnline()) {
            return;
        }

        long currentTime = System.currentTimeMillis();
        if (currentTime < userGamePlayer.getLanceCooldownEnd()) {
            long remainingSeconds = (userGamePlayer.getLanceCooldownEnd() - currentTime) / 1000;
            userGamePlayer.sendMessage("§e'심판의 창' 재사용 대기시간: " + remainingSeconds + "초");
            return;
        }

        UUID targetUUID = getTargetManager().getTarget(userGamePlayer.getPlayerUuid());
        if (targetUUID == null) {
            userGamePlayer.sendMessage("§c추적할 타겟이 없습니다.");
            return;
        }

        GamePlayer targetGamePlayer = playerManager.getGamePlayer(targetUUID);
        Player bukkitUser = userGamePlayer.getBukkitPlayer();
        if (targetGamePlayer == null || !targetGamePlayer.isOnline() || !bukkitUser.getWorld().equals(targetGamePlayer.getBukkitPlayer().getWorld())) {
            userGamePlayer.sendMessage("§c타겟을 찾을 수 없거나 다른 차원에 있습니다.");
            return;
        }
        Player bukkitTarget = targetGamePlayer.getBukkitPlayer();

        targetGamePlayer.setJudged(true);
        bukkitTarget.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 200, 1));
        bukkitTarget.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 200, 0));

        userGamePlayer.sendMessage("§b[심판] §f타겟 " + bukkitTarget.getName() + "님에게 10초간 '심판' 효과를 부여했습니다!");
        targetGamePlayer.sendMessage("§c[경고] §f당신은 " + bukkitUser.getName() + "님의 '심판'을 받아 10초간 추적당하지 않습니다!");

        final double dedicatedHP = 10.0;
        AttributeInstance maxHealth = bukkitUser.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            double newMaxHealth = Math.max(2.0, maxHealth.getBaseValue() - dedicatedHP);
            maxHealth.setBaseValue(newMaxHealth);
            bukkitUser.setHealth(Math.min(bukkitUser.getHealth(), newMaxHealth));

            addPactOfLifePlayer(userGamePlayer.getPlayerUuid(), targetUUID, dedicatedHP, targetGamePlayer.getPlayerUuid());

            bukkitUser.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0));
            bukkitUser.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, Integer.MAX_VALUE, 0));

            userGamePlayer.sendMessage("§d[생명의 계약] §f최대 체력이 " + (dedicatedHP / 2.0) + "칸 감소하고 '" + bukkitTarget.getName() + "'님과 '생명의 계약'을 맺었습니다.");
            bukkitUser.playSound(bukkitUser.getLocation(), Sound.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, 1.0f, 0.5f);
        } else {
            userGamePlayer.sendMessage("§c[오류] §f최대 체력 속성을 찾을 수 없어 '생명의 계약'을 맺을 수 없습니다.");
        }

        userGamePlayer.setLanceCooldownEnd(currentTime + 5 * 1000);
        lanceItem.setAmount(lanceItem.getAmount() - 1);
    }



    private void applyItemPenalty(GamePlayer gamePlayer) {
        if (!gamePlayer.isOnline()) {
            plugin.getLogger().info("applyItemPenalty: Player " + gamePlayer.getPlayerUuid() + " is offline, cannot apply item penalty.");
            return;
        }
        Player player = gamePlayer.getBukkitPlayer();
        player.getInventory().clear();
        activeGameSession.giveStartingKit(gamePlayer); // Now giveStartingKit is public in GameSession
        gamePlayer.sendMessage("§c[패널티] §f모든 아이템이 소멸되었으며, 새 키트가 지급되었습니다.");
    }

    public void addPactOfLifePlayer(UUID playerUuid, UUID pactTargetUuid, double dedicatedHp, UUID judgedPlayerUuid) {
        if (activeGameSession != null) {
            activeGameSession.addPactOfLifePlayer(playerUuid, pactTargetUuid, dedicatedHp, judgedPlayerUuid);
        }
    }

    public void removePactOfLifePlayer(UUID playerUuid) {
        if (activeGameSession != null) {
            activeGameSession.removePactOfLifePlayer(playerUuid);
        }
    }

    public GameSession.PactOfLifeData getPactOfLifeData(UUID playerUuid) { // Note: PactOfLifeData is now GameSession.PactOfLifeData
        if (activeGameSession != null) {
            return activeGameSession.getPactOfLifeData(playerUuid);
        }
        return null;
    }

    public boolean isPlayerUnderPact(UUID playerUuid) {
        if (activeGameSession != null) {
            return activeGameSession.isPlayerUnderPact(playerUuid);
        }
        return false;
    }

    public void handleRespawnForNaturalDeathOrWrongKill(GamePlayer gamePlayer) {
        if (!gamePlayer.isOnline()) {
            plugin.getLogger().warning("handleRespawnForNaturalDeathOrWrongKill: Player " + gamePlayer.getPlayerUuid() + " is offline, cannot respawn.");
            return;
        }
        if (!isGameInProgress()) {
            plugin.getLogger().warning("handleRespawnForNaturalDeathOrWrongKill: Game is not in progress, cannot respawn " + gamePlayer.getBukkitPlayer().getName());
            return;
        }

        Location safeLocation = getRandomSafeLocation();
        if (safeLocation != null) {
            gamePlayer.teleport(safeLocation);
            gamePlayer.setGameMode(org.bukkit.GameMode.SURVIVAL); // Ensure they are in survival
            gamePlayer.sendMessage("§a[리스폰] §f안전한 위치에서 리스폰되었습니다!");
        } else {
            Location worldSpawn = Bukkit.getWorlds().get(0).getSpawnLocation();
            plugin.getLogger().warning("랜덤 스폰 위치를 찾을 수 없어 " + gamePlayer.getBukkitPlayer().getName() + "님을 월드 기본 스폰으로 이동시킵니다.");
            gamePlayer.teleport(worldSpawn);
            gamePlayer.setGameMode(org.bukkit.GameMode.SURVIVAL);
            gamePlayer.sendMessage("§a[리스폰] §f월드 기본 스폰에서 리스폰되었습니다!");
        }
    }
    public TargetManager getTargetManager() {
        if (activeGameSession != null) {
            return activeGameSession.getTargetManager();
        }
        return null;
    }

    // Getter for activeGameSession to allow other components to interact directly
    public GameSession getActiveGameSession() {
        return activeGameSession;
    }
}
