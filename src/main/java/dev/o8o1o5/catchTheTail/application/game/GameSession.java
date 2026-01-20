package dev.o8o1o5.catchTheTail.application.game;

import dev.o8o1o5.catchTheTail.application.item.ItemConstants;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.application.gameTarget.TargetManager;
import dev.o8o1o5.catchTheTail.domain.game.GameState;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import dev.o8o1o5.catchTheTail.domain.player.PlayerRole;
import dev.o8o1o5.catchTheTail.domain.player.CrateTrackingMode;
import dev.o8o1o5.catchTheTail.application.item.ItemManager;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;

import java.util.*;

public class GameSession {
    private final CatchTheTail plugin;
    private final PlayerManager playerManager;
    private final TargetManager targetManager;
    private final ItemManager itemManager;
    private final SupplyCrateManager supplyCrateManager; // Added SupplyCrateManager
    private final Random random = new Random();

    private GameState state;
    private boolean isShowdownActive = false;
    private int initialPlayerCount = 0;

    // --- Master Tick Fields ---
    private long masterTickCounter = 0;

    // --- Proximity Warning constants ---
    private static final int MAX_DISTANCE = 150;
    private static final int MAX_INTERVAL_TICKS = 40;
    private static final int MIN_INTERVAL_TICKS = 5;

    private static final double WORLDBORDER_RADIUS = 4000.0;

    // "생명의 계약" 데이터를 위한 내부 클래스
    public static class PactOfLifeData {
        private final UUID pactTargetUUID;
        private final double dedicatedHP;
        private final UUID judgedPlayerUUID;

        public PactOfLifeData(UUID pactTargetUUID, double dedicatedHP, UUID judgedPlayerUUID) {
            this.pactTargetUUID = pactTargetUUID;
            this.dedicatedHP = dedicatedHP;
            this.judgedPlayerUUID = judgedPlayerUUID;
        }

        public UUID getPactTargetUUID() {
            return pactTargetUUID;
        }

        public double getDedicatedHP() {
            return dedicatedHP;
        }

        public UUID getJudgedPlayerUUID() {
            return judgedPlayerUUID;
        }
    }

    // "생명의 계약" 효과를 받은 플레이어들을 추적하는 Map
    private final Map<UUID, PactOfLifeData> pactOfLifePlayers = new HashMap<>();

    public GameSession(CatchTheTail plugin, PlayerManager playerManager, ItemManager itemManager) {
        this.plugin = plugin;
        this.playerManager = playerManager;
        this.targetManager = new TargetManager(plugin, playerManager); // Pass plugin here
        this.itemManager = itemManager;
        this.supplyCrateManager = new SupplyCrateManager(plugin, this, itemManager, playerManager, targetManager); // Initialize SupplyCrateManager
        this.state = GameState.WAITING;
    }

    public void giveStartingKit(GamePlayer gamePlayer) {
        if (!gamePlayer.isOnline()) return;

        Player player = gamePlayer.getBukkitPlayer();
        player.getInventory().clear(); // Clear inventory first

        // Full Iron Armor
        player.getInventory().addItem(new ItemStack(Material.IRON_HELMET));
        player.getInventory().addItem(new ItemStack(Material.IRON_CHESTPLATE));
        player.getInventory().addItem(new ItemStack(Material.IRON_LEGGINGS));
        player.getInventory().addItem(new ItemStack(Material.IRON_BOOTS));

        // Iron Sword
        player.getInventory().addItem(new ItemStack(Material.IRON_SWORD));

        // Food
        player.getInventory().addItem(new ItemStack(Material.BREAD, 15));

        // Compass of Hatred (custom item)
        ItemStack compass = itemManager.createItem(ItemConstants.COMPASS_OF_HATRED_ID, 1);
        if (compass != null) {
            // NEW: Load enhancements from the compass item into the GamePlayer object
            plugin.getCompassEnhancementHandler().loadEnhancementsFromCompass(gamePlayer, compass);

            player.getInventory().addItem(compass);
        } else {
            plugin.getLogger().warning("Failed to create Compass of Hatred for " + player.getName());
        }

        // Supply Signal Converter
        ItemStack converter = itemManager.createItem(ItemConstants.SUPPLY_SIGNAL_CONVERTER_ID, 1);
        if (converter != null) {
            player.getInventory().addItem(converter);
        } /* else {
            plugin.getLogger().warning("Failed to create Supply Signal Converter for " + player.getName());
        }*/



        // Restore full health and food
        player.setHealth(player.getAttribute(Attribute.MAX_HEALTH).getValue());
        player.setFoodLevel(20);

        // Set initial compass lore
        itemManager.updateCompassLore(player);
    }

    public void tick() {
        masterTickCounter++;

        // Every 10 ticks (master tick % 2 == 0)
        if (masterTickCounter % 2 == 0) {
            checkProximityWarnings();
        }

        if (isGameInProgress()) {
            supplyCrateManager.tick(); // Tick the supply crate manager

            // Every 2 ticks (0.1 seconds) display crate distance
            if (masterTickCounter % 2 == 0) {
                displayCrateDistanceToActionbar();
            }
        }
    }

    private void displayCrateDistanceToActionbar() {
        for (dev.o8o1o5.catchTheTail.domain.player.GamePlayer gamePlayer : playerManager.getAllGamePlayers()) {
            if (!gamePlayer.isOnline()) {
                continue;
            }

            Player player = gamePlayer.getBukkitPlayer();
            Location playerLocation = player.getLocation();
            Location closestCrateLocation = null;
            SupplyCrateManager.CrateTier targetTier = null;

            // Determine which type of crate to track based on player's preference
            switch (gamePlayer.getCrateTrackingMode()) {
                case NEAREST_ALL:
                    closestCrateLocation = supplyCrateManager.findClosestActiveCrateLocation(playerLocation);
                    break;
                case NEAREST_MEDIUM:
                    targetTier = SupplyCrateManager.CrateTier.MEDIUM;
                    closestCrateLocation = supplyCrateManager.findClosestActiveCrateLocation(playerLocation, targetTier);
                    break;
                case NEAREST_HIGH:
                    targetTier = SupplyCrateManager.CrateTier.HIGH;
                    closestCrateLocation = supplyCrateManager.findClosestActiveCrateLocation(playerLocation, targetTier);
                    break;
                case NEAREST_EPIC:
                    targetTier = SupplyCrateManager.CrateTier.EPIC;
                    closestCrateLocation = supplyCrateManager.findClosestActiveCrateLocation(playerLocation, targetTier);
                    break;
            }

            String message;
            String modePrefix = ChatColor.AQUA + "[" + gamePlayer.getCrateTrackingMode().getDisplayName() + "] ";

            if (closestCrateLocation != null) {
                double distance = playerLocation.distance(closestCrateLocation);
                String direction = getDirection(playerLocation, closestCrateLocation);
                message = modePrefix + ChatColor.YELLOW + "가장 가까운 보급상자: " + ChatColor.GOLD + direction + " " + String.format("%.0f", distance) + "m";
            } else {
                message = modePrefix + ChatColor.GRAY + "활성화된 보급상자가 없습니다.";
            }

            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(message));
        }
    }

    private String getDirection(Location from, Location to) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        double angle = Math.toDegrees(Math.atan2(-dx, dz));

        angle = (angle + 360) % 360;

        if (angle >= 337.5 || angle < 22.5) return "S";
        if (angle < 67.5) return "SW";
        if (angle < 112.5) return "W";
        if (angle < 157.5) return "NW";
        if (angle < 202.5) return "N";
        if (angle < 247.5) return "NE";
        if (angle < 292.5) return "E";
        if (angle < 337.5) return "SE";
        return "?";
    }

    public void startGame(List<UUID> playerUuids) {
        if (this.state == GameState.RUNNING || this.state == GameState.SHOWDOWN) {
            stopGame(); // Ensures previous game states are cleared
        }
        this.state = GameState.RUNNING; // Set state to running

        // --- Reset states for new game ---
        pactOfLifePlayers.clear(); // Clear pact of life players

        this.initialPlayerCount = playerUuids.size(); // Use playerUuids.size()
        targetManager.setupTargets(playerUuids); // Pass UUID list

        World world = Bukkit.getWorld("world"); // Assuming "world" is the main game world
        if (world != null) {
            world.getWorldBorder().setCenter(0, 0);
            world.getWorldBorder().setSize(WORLDBORDER_RADIUS); // Set to 10000x10000
            world.getWorldBorder().setDamageAmount(0.2); // Small damage outside border
            world.getWorldBorder().setWarningDistance(50); // Warning 50 blocks from border
            world.getWorldBorder().setWarningTime(15); // 15 seconds warning time
        } else {
            Bukkit.getLogger().severe("월드 'world'를 찾을 수 없어 월드 보더를 설정할 수 없습니다!");
        }

        for (UUID uuid : playerUuids) { // Iterate through UUIDs again for teleport
            GamePlayer gamePlayer = playerManager.getGamePlayer(uuid);
            if (gamePlayer != null && gamePlayer.isOnline()) { // Check online again
                Location randomLoc = getRandomSafeLocation();
                if (randomLoc != null) {
                    gamePlayer.teleport(randomLoc);
                    giveStartingKit(gamePlayer); // Give starting kit
                    gamePlayer.sendMessage("§6[알림] §f꼬리잡기 게임이 시작되어 랜덤한 장소로 이동되었습니다.");
                } else {
                    Bukkit.getLogger().warning("랜덤 스폰 위치를 찾을 수 없어 " + gamePlayer.getBukkitPlayer().getName() + "님을 이동시키지 못했습니다.");
                    gamePlayer.sendMessage("§c[오류] §f랜덤 스폰 위치를 찾지 못했습니다.");
                }
            }
        }
    }

    public void stopGame() {
        // Reset Master Tick and related states
        this.masterTickCounter = 0;

        this.initialPlayerCount = 0;
        this.isShowdownActive = false;
        this.state = GameState.ENDED; // Set state to ended

        supplyCrateManager.clearAllCrates(); // Clear any remaining supply crates

        // Clear all custom effects and restore MAX_HEALTH for all GamePlayers
        playerManager.getAllGamePlayers().forEach(gamePlayer -> {
            gamePlayer.setRole(PlayerRole.LOBBY); // Reset role to lobby
            gamePlayer.setJudged(false); // Clear judged status
            gamePlayer.setHasPactOfLife(false); // Clear pact of life status
            // Removed prison related status clearing
            gamePlayer.setCompassCooldownEnd(0); // Clear cooldowns
            gamePlayer.setLanceCooldownEnd(0);
            gamePlayer.setProximityWarningCooldownEnd(0);
            gamePlayer.setCompassPoints(0); // Reset compass points
            gamePlayer.setCompassLevel(0);  // Reset compass level

            // NEW: Reset compass enhancement states
            gamePlayer.setCompassCooldownReductionAmount(0);
            gamePlayer.setHasCompassStealthModule(false);
            gamePlayer.setHasCompassGlowingModule(false);

            if (gamePlayer.isOnline()) {
                Player p = gamePlayer.getBukkitPlayer();
                removePactEffects(gamePlayer); // Remove pact effects for this GamePlayer
                AttributeInstance maxHealth = p.getAttribute(Attribute.MAX_HEALTH);
                if (maxHealth != null && maxHealth.getBaseValue() != 20.0) {
                    maxHealth.setBaseValue(20.0);
                    gamePlayer.sendMessage("§d[생명의 계약] §f게임 종료로 최대 체력이 원래대로 돌아왔습니다.");
                }
                // Original game mode restoration logic removed as per user's request.
            }
        });
        pactOfLifePlayers.clear(); // Clear the map of PactOfLifeData, as GamePlayer now holds the basic flags

        World world = Bukkit.getWorld("world");
        if (world != null) {
            world.getWorldBorder().reset(); // Resets to default server border
        }

        targetManager.setupTargets(new java.util.ArrayList<>()); // No active players, clears targets
        Bukkit.broadcastMessage("§e[알림] §f꼬리잡기 게임이 종료되었습니다.");
    }
     public SupplyCrateManager getSupplyCrateManager() {
        return supplyCrateManager;
    }

    public void handleTargetInheritance(UUID killerId, UUID victimId) {
        GamePlayer killerGamePlayer = playerManager.getGamePlayer(killerId);
        GamePlayer victimGamePlayer = playerManager.getGamePlayer(victimId);

        if (killerGamePlayer == null || victimGamePlayer == null) {
            Bukkit.getLogger().warning("GameSession.handleTargetInheritance: GamePlayer not found for killer or victim. Killer: " + killerId + ", Victim: " + victimId);
            return;
        }

        UUID victimsTargetId = targetManager.getTarget(victimId);

        // --- NEW: Check for Pact of Life recovery ---
        if (pactOfLifePlayers.containsKey(killerId)) { // Pact data still in GameManager for now
            PactOfLifeData pactData = pactOfLifePlayers.get(killerId);
            if (pactData.getPactTargetUUID().equals(victimId)) {
                if (killerGamePlayer.isOnline()) {
                    Player killerBukkitPlayer = killerGamePlayer.getBukkitPlayer();
                    AttributeInstance maxHealth = killerBukkitPlayer.getAttribute(Attribute.MAX_HEALTH);
                    if (maxHealth != null) {
                        double currentMaxHealth = maxHealth.getBaseValue();
                        double recoveredHP = pactData.getDedicatedHP();
                        maxHealth.setBaseValue(currentMaxHealth + recoveredHP);
                        killerBukkitPlayer.setHealth(Math.min(killerBukkitPlayer.getHealth(), maxHealth.getBaseValue()));
                        killerGamePlayer.sendMessage("§d[생명의 계약] §f타겟 처치로 바쳤던 체력 " + (recoveredHP / 2.0) + "칸을 회수했습니다!");
                    }
                } else {
                    Bukkit.getLogger().warning("GameSession.handleTargetInheritance: Killer " + killerGamePlayer.getPlayerUuid() + " is offline, cannot recover HP.");
                }
                removePactOfLifePlayer(killerId);
            }
        }

        if (victimsTargetId != null && victimsTargetId.equals(killerId)) {
            if (killerGamePlayer.isOnline()) {
                Bukkit.broadcastMessage("§a[게임 종료] §f" + killerGamePlayer.getBukkitPlayer().getName() + " 님이 최종 승리했습니다!");
            } else {
                Bukkit.broadcastMessage("§a[게임 종료] §f게임이 종료되었습니다! 승자: " + Bukkit.getOfflinePlayer(killerId).getName());
            }
            stopGame();
            return;
        }

        UUID hunterOfVictimId = targetManager.getHunter(victimId);
        if (hunterOfVictimId != null) {
            targetManager.updateTarget(hunterOfVictimId, killerId);
            GamePlayer hunterOfVictimGamePlayer = playerManager.getGamePlayer(hunterOfVictimId);
            if (hunterOfVictimGamePlayer != null && hunterOfVictimGamePlayer.isOnline()) {
                hunterOfVictimGamePlayer.sendMessage("§e[알림] §f당신의 타겟이 사망하여 새로운 타겟 §c" + killerGamePlayer.getBukkitPlayer().getName() + "§f(으)로 변경되었습니다.");
            }
        }

        if (victimsTargetId != null) {
            targetManager.updateTarget(killerId, victimsTargetId);
            GamePlayer nextTargetGamePlayer = playerManager.getGamePlayer(victimsTargetId);
            String nextName = (nextTargetGamePlayer != null && nextTargetGamePlayer.isOnline()) ? nextTargetGamePlayer.getBukkitPlayer().getName() : "알 수 없음";
            killerGamePlayer.sendMessage("§a[성공] §f타겟 처치! 이제 새로운 타겟 §c" + nextName + "§f 님을 추격하세요.");
        } else {
            targetManager.removeTarget(killerId);
            killerGamePlayer.sendMessage("§a[성공] §f타겟 처치! 더 이상 타겟이 없습니다. (사냥 종료)");
        }

        // --- NEW: Check for Pact of Life loss on victim death ---
        if (pactOfLifePlayers.containsKey(victimId)) { // Still using pactOfLifePlayers map directly
            if (victimGamePlayer.isOnline()) {
                Bukkit.broadcastMessage("§d[생명의 계약] §f" + victimGamePlayer.getBukkitPlayer().getName() + "님이 계약을 이행하지 못하고 사망하여 바쳤던 체력을 회수할 수 없습니다!");
            } else {
                Bukkit.broadcastMessage("§d[생명의 계약] §f" + Bukkit.getOfflinePlayer(victimId).getName() + "님이 계약을 이행하지 못하고 사망하여 바쳤던 체력을 회수할 수 없습니다!");
            }
            removePactOfLifePlayer(victimId);
        }

        victimGamePlayer.setGameMode(GameMode.SPECTATOR);
        victimGamePlayer.setRole(PlayerRole.DEAD); // Set victim's role to DEAD
        victimGamePlayer.sendMessage("§c당신은 탈락했습니다. 이제부터 관전 모드입니다.");
    }

    public Location getRandomSafeLocation() {
        World world = Bukkit.getWorld("world");
        if (world == null) return null;

        Location center = new Location(world, 0, 0, 0);
        double radius = WORLDBORDER_RADIUS / 2 - 100; // (10000 / 2) - small margin

        for (int i = 0; i < 100; i++) {
            double offsetX = (random.nextDouble() * 2 - 1) * radius;
            double offsetZ = (random.nextDouble() * 2 - 1) * radius;

            double finalX = center.getX() + offsetX;
            double finalZ = center.getZ() + offsetZ;

            Block highestBlock = world.getHighestBlockAt((int) finalX, (int) finalZ);
            Material blockType = highestBlock.getType();

            if (blockType != Material.WATER && blockType != Material.LAVA) {
                return highestBlock.getLocation().add(0.5, 1.0, 0.5);
            }
        }
        return null;
    }

    public boolean isGameInProgress() {
        return this.state == GameState.RUNNING || this.state == GameState.SHOWDOWN;
    }

    public void forceStartGame(UUID playerUuid) {
        List<UUID> playerUuids = new java.util.ArrayList<>();
        playerUuids.add(playerUuid);
        startGame(playerUuids);
    }

    public void addPactOfLifePlayer(UUID playerUuid, UUID pactTargetUuid, double dedicatedHp, UUID judgedPlayerUuid) {
        pactOfLifePlayers.put(playerUuid, new PactOfLifeData(pactTargetUuid, dedicatedHp, judgedPlayerUuid));
        GamePlayer gamePlayer = playerManager.getGamePlayer(playerUuid);
        if (gamePlayer != null) {
            gamePlayer.setHasPactOfLife(true);
            // If judgedPlayerUuid is present, set their judged status too
            if (judgedPlayerUuid != null) {
                GamePlayer judgedGamePlayer = playerManager.getGamePlayer(judgedPlayerUuid);
                if (judgedGamePlayer != null) {
                    judgedGamePlayer.setJudged(true);
                }
            }
        }
    }

    public void removePactOfLifePlayer(UUID playerUuid) {
        PactOfLifeData data = pactOfLifePlayers.remove(playerUuid);
        if (data != null) {
            GamePlayer gamePlayer = playerManager.getGamePlayer(playerUuid);
            if (gamePlayer != null) {
                gamePlayer.setHasPactOfLife(false); // Clear hasPactOfLife status
                removePactEffects(gamePlayer); // Use updated method
            }

            if (data.getJudgedPlayerUUID() != null) {
                GamePlayer judgedGamePlayer = playerManager.getGamePlayer(data.getJudgedPlayerUUID());
                if (judgedGamePlayer != null) {
                    judgedGamePlayer.setJudged(false); // Clear judged status
                    if (judgedGamePlayer.isOnline()) {
                        judgedGamePlayer.sendMessage("§a[심판] §f당신에 대한 '심판' 효과가 해제되었습니다.");
                    }
                }
            }
        }
    }

    public PactOfLifeData getPactOfLifeData(UUID playerUuid) {
        return pactOfLifePlayers.get(playerUuid);
    }

    public boolean isPlayerUnderPact(UUID playerUuid) {
        GamePlayer gamePlayer = playerManager.getGamePlayer(playerUuid);
        return gamePlayer != null && gamePlayer.hasPactOfLife();
    }

    private void removePactEffects(GamePlayer gamePlayer) {
        if (gamePlayer.isOnline()) {
            Player player = gamePlayer.getBukkitPlayer();
            player.removePotionEffect(PotionEffectType.SPEED);
            player.removePotionEffect(PotionEffectType.STRENGTH);
        }
    }

    // Getters for managers
    public TargetManager getTargetManager() {
        return targetManager;
    }

    public boolean isShowdownActive() {
        return isShowdownActive;
    }

    // --- All private helper methods for timed tasks ---
    private void checkProximityWarnings() {
        long currentTime = System.currentTimeMillis();

        for (GamePlayer targetGamePlayer : playerManager.getAllGamePlayers()) {
            if (!targetGamePlayer.isOnline() || targetGamePlayer.getRole() != PlayerRole.TARGET || targetGamePlayer.isJudged()) {
                continue;
            }

            UUID hunterId = targetManager.getHunter(targetGamePlayer.getPlayerUuid());
            if (hunterId == null) continue;

            GamePlayer hunterGamePlayer = playerManager.getGamePlayer(hunterId);
            if (hunterGamePlayer == null || !hunterGamePlayer.isOnline() || hunterGamePlayer.getRole() != PlayerRole.HUNTER) {
                continue;
            }

            if (!hunterGamePlayer.getBukkitPlayer().getWorld().equals(targetGamePlayer.getBukkitPlayer().getWorld())) {
                continue;
            }

            if (currentTime < targetGamePlayer.getProximityWarningCooldownEnd()) {
                continue;
            }

            double distance = hunterGamePlayer.getBukkitPlayer().getLocation().distance(targetGamePlayer.getBukkitPlayer().getLocation());
            if (distance <= MAX_DISTANCE) {
                double progress = distance / MAX_DISTANCE;
                int intervalMillis = (MIN_INTERVAL_TICKS + (int) ((MAX_INTERVAL_TICKS - MIN_INTERVAL_TICKS) * progress)) * 50;
                targetGamePlayer.getBukkitPlayer().playSound(targetGamePlayer.getBukkitPlayer().getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.5f, 1.5f);
                targetGamePlayer.setProximityWarningCooldownEnd(currentTime + intervalMillis);
            }
        }
    }
}