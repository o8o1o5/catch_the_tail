package dev.o8o1o5.catchTheTail.application.game;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.item.ItemManager;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.application.target.TargetManager;
import dev.o8o1o5.catchTheTail.domain.item.ItemConstants;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import dev.o8o1o5.catchTheTail.domain.player.PlayerRole;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class GameManager {
    private final CatchTheTail plugin;
    private final PlayerManager playerManager;
    private final ItemManager itemManager;
    private GameSession activeGameSession; // Manage active game session

    public enum StartGameResult {
        SUCCESS,
        NOT_ENOUGH_PLAYERS,
        ALREADY_IN_PROGRESS
    }

    public GameManager(CatchTheTail plugin) {
        this.plugin = plugin;
        this.playerManager = plugin.getPlayerManager();
        this.itemManager = plugin.getItemManager();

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
        this.activeGameSession = new GameSession(plugin, playerManager, itemManager, plugin.getTexturesModule()); // Create new session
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

    // Getter for activeGameSession to allow other components to interact directly
    public GameSession getActiveGameSession() {
        return activeGameSession;
    }
}
