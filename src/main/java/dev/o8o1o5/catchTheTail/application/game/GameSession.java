package dev.o8o1o5.catchTheTail.application.game;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.application.prison.PrisonManager;
import dev.o8o1o5.catchTheTail.application.target.TargetManager;
import dev.o8o1o5.catchTheTail.domain.game.GameState;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import dev.o8o1o5.catchTheTail.domain.player.PlayerRole;
import dev.o8o1o5.catchTheTail.application.item.Textures_CatchTheTail;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;
import java.util.stream.Collectors;

public class GameSession {
    private final CatchTheTail plugin;
    private final PlayerManager playerManager;
    private final TargetManager targetManager;
    private final PrisonManager prisonManager;
    private final Textures_CatchTheTail itemManager; // New field for Textures_CatchTheTail
    private final Random random = new Random();

    private GameState state;
    private boolean isShowdownActive = false;
    private int initialPlayerCount = 0;

    // --- Master Tick Fields ---
    private long masterTickCounter = 0;

    // --- Border Fields (from BorderSyncTask) ---
    private int borderPhase = 0;
    private long borderTimer = 0; // In ticks
    private boolean isBorderWaitingPhase = true;
    private int gracePeriodTimer = -1;
    private Location oldCenter, targetCenter;
    private double targetSize;
    private int shrinkTimeInSeconds;
    private int shrinkProgressTicks = 0;
    private static final int[][] PHASE_CONFIG = {
            {600, 7500, 600}, {180, 5000, 480}, {180, 3000, 360},
            {120, 2000, 300}, {120, 1000, 240}, {90, 500, 180},
            {60, 200, 120}
    };

    // --- Proximity Warning constants ---
    private static final int MAX_DISTANCE = 150;
    private static final int MAX_INTERVAL_TICKS = 40;
    private static final int MIN_INTERVAL_TICKS = 5;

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

    // 보급 상자 위치를 추적하는 Set
    private final Set<Location> supplyCrateLocations = new HashSet<>();

    public GameSession(CatchTheTail plugin, PlayerManager playerManager, Textures_CatchTheTail itemManager) {
        this.plugin = plugin;
        this.playerManager = playerManager;
        this.targetManager = new TargetManager(playerManager);
        this.prisonManager = new PrisonManager(playerManager);
        this.itemManager = itemManager; // Initialize new field
        this.state = GameState.WAITING;
    }

    public void tick() {
        masterTickCounter++;

        // Every 5 ticks (as master tick is 5 ticks)
        updateWorldBorder();

        // Every 10 ticks (master tick % 2 == 0)
        if (masterTickCounter % 2 == 0) {
            checkProximityWarnings();
        }

        // Every 20 ticks (master tick % 4 == 0)
        if (masterTickCounter % 4 == 0) {
            handlePrisonerReleases();
        }
    }

    private void handlePrisonerReleases() {
        List<UUID> playersToRelease = prisonManager.tick();
        for (UUID playerUuid : playersToRelease) {
            GamePlayer gamePlayer = playerManager.getGamePlayer(playerUuid);
            if (gamePlayer == null) continue;

            Location safeLoc = getRandomSafeLocation();
            if (safeLoc == null) {
                safeLoc = Bukkit.getWorlds().get(0).getSpawnLocation();
                if (gamePlayer.isOnline()) {
                    gamePlayer.sendMessage("§c안전한 위치를 찾지 못해 기본 스폰으로 이동합니다.");
                }
            }
            prisonManager.releasePrisoner(gamePlayer, safeLoc);
        }
    }

    public void startGame(List<UUID> playerUuids) {
        if (this.state == GameState.RUNNING || this.state == GameState.SHOWDOWN) {
            stopGame(); // Ensures previous game states are cleared
        }
        this.state = GameState.RUNNING; // Set state to running

        // --- Reset states for new game ---
        pactOfLifePlayers.clear(); // Clear pact of life players
        // 모든 보급 상자 구조물 제거
        new HashSet<>(supplyCrateLocations).forEach(this::removeSupplyCrateStructure);

        this.initialPlayerCount = playerUuids.size(); // Use playerUuids.size()
        targetManager.setupTargets(playerUuids); // Pass UUID list

        // Initialize border state
        this.borderPhase = 0;
        this.isBorderWaitingPhase = true;
        this.gracePeriodTimer = -1;
        this.shrinkProgressTicks = 0;
        this.borderTimer = (long)PHASE_CONFIG[0][0] * 20L; // timer in ticks
        Bukkit.broadcastMessage("§e[자기장] §f게임이 시작되었습니다! 자기장은 §c10분§f 후에 축소됩니다.");

        World world = Bukkit.getWorld("world");
        if (world != null) {
            world.getWorldBorder().setCenter(0, 0);
            world.getWorldBorder().setSize(10000.0);
            world.getWorldBorder().setDamageAmount(0.2);
            world.getWorldBorder().setWarningDistance(10);
        } else {
            Bukkit.getLogger().severe("월드 'world'를 찾을 수 없어 게임 태스크를 스케줄링할 수 없습니다!");
        }

        for (UUID uuid : playerUuids) { // Iterate through UUIDs again for teleport
            GamePlayer gamePlayer = playerManager.getGamePlayer(uuid);
            if (gamePlayer != null && gamePlayer.isOnline()) { // Check online again
                Location randomLoc = getRandomSafeLocation();
                if (randomLoc != null) {
                    gamePlayer.teleport(randomLoc);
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
        this.borderTimer = 0;
        this.gracePeriodTimer = -1;
        this.isBorderWaitingPhase = true;
        this.borderPhase = 0;

        this.initialPlayerCount = 0;
        this.isShowdownActive = false;
        this.state = GameState.ENDED; // Set state to ended

        // Clear all custom effects and restore MAX_HEALTH for all GamePlayers
        playerManager.getAllGamePlayers().forEach(gamePlayer -> {
            gamePlayer.setRole(PlayerRole.LOBBY); // Reset role to lobby
            gamePlayer.setJudged(false); // Clear judged status
            gamePlayer.setHasPactOfLife(false); // Clear pact of life status
            gamePlayer.setInPrison(false); // Clear prison status
            gamePlayer.setPrisonEndTime(0); // Clear prison end time
            gamePlayer.setCompassCooldownEnd(0); // Clear cooldowns
            gamePlayer.setLanceCooldownEnd(0);
            gamePlayer.setProximityWarningCooldownEnd(0);

            if (gamePlayer.isOnline()) {
                Player p = gamePlayer.getBukkitPlayer();
                removePactEffects(gamePlayer); // Remove pact effects for this GamePlayer
                AttributeInstance maxHealth = p.getAttribute(Attribute.MAX_HEALTH);
                if (maxHealth != null && maxHealth.getBaseValue() != 20.0) {
                    maxHealth.setBaseValue(20.0);
                    gamePlayer.sendMessage("§d[생명의 계약] §f게임 종료로 최대 체력이 원래대로 돌아왔습니다.");
                }
            }
        });
        pactOfLifePlayers.clear(); // Clear the map of PactOfLifeData, as GamePlayer now holds the basic flags

        // 모든 보급 상자 구조물 제거
        new HashSet<>(supplyCrateLocations).forEach(this::removeSupplyCrateStructure);

        World world = Bukkit.getWorld("world");
        if (world != null) {
            world.getWorldBorder().reset();
        }

        targetManager.setupTargets(new java.util.ArrayList<>()); // No active players, clears targets
        Bukkit.broadcastMessage("§e[알림] §f꼬리잡기 게임이 종료되었습니다.");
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

    public void startShowdown() {
        if (isShowdownActive) return;
        this.isShowdownActive = true;
        this.state = GameState.SHOWDOWN; // Set state to showdown

        Bukkit.broadcastMessage("§c§l[쇼다운] §e최후의 3인! 쇼다운이 시작됩니다!");

        World world = Bukkit.getWorld("world");
        if (world == null) return;

        WorldBorder worldBorder = world.getWorldBorder();
        long shrinkTime = 60;
        worldBorder.setSize(100, shrinkTime);
        Bukkit.broadcastMessage("§6[알림] §f월드 보더가 100x100 크기로 빠르게 줄어듭니다!");

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            Bukkit.broadcastMessage("§c§l[쇼다운] §e모든 플레이어의 위치가 드러납니다!");
            for (GamePlayer gamePlayer : playerManager.getAllGamePlayers()) { // Iterate through GamePlayers
                if (gamePlayer.isOnline() && (gamePlayer.getRole() == PlayerRole.HUNTER || gamePlayer.getRole() == PlayerRole.TARGET)) { // Check role
                    gamePlayer.getBukkitPlayer().addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, Integer.MAX_VALUE, 0));
                }
            }
        }, shrinkTime * 20L);
    }

    public Location getRandomSafeLocation() {
        World world = Bukkit.getWorld("world");
        if (world == null) return null;

        WorldBorder border = world.getWorldBorder();
        Location center = border.getCenter();
        double radius = (border.getSize() * 0.9) / 2.0;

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

    private Location getRandomLocationAroundCenter(Location center, int minRadius, int maxRadius) {
        World world = center.getWorld();
        if (world == null) return null;

        for (int i = 0; i < 100; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double radius = minRadius + (random.nextDouble() * (maxRadius - minRadius));

            double offsetX = Math.cos(angle) * radius;
            double offsetZ = Math.sin(angle) * radius;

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

    public double getCurrentBorderSize() {
        World world = Bukkit.getWorld("world");
        return (world != null) ? world.getWorldBorder().getSize() : 10000.0;
    }

    // New method for GameSession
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

    public PactOfLifeData getPactOfLifeData(UUID playerUuid) { return pactOfLifePlayers.get(playerUuid); }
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

    // --- Supply Crate Methods ---
    public void addSupplyCrate(Location loc) {
        supplyCrateLocations.add(loc);
    }

    public boolean isSupplyCrate(Location loc) {
        return supplyCrateLocations.contains(loc);
    }

    public void removeSupplyCrateStructure(Location loc) {
        if (supplyCrateLocations.remove(loc)) {
            // Remove chest
            loc.getBlock().setType(Material.AIR);

            // Remove beacon
            loc.clone().subtract(0, 2, 0).getBlock().setType(Material.AIR);

            // Remove diamond platform
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    loc.clone().subtract(0, 3, 0).add(x, 0, z).getBlock().setType(Material.AIR);
                }
            }
        }
    }

    // Getters for managers
    public TargetManager getTargetManager() { return targetManager; }
    public PrisonManager getPrisonManager() { return prisonManager; }
    public boolean isShowdownActive() { return isShowdownActive; }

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

    private void updateWorldBorder() {
        if (gracePeriodTimer > 0) {
            gracePeriodTimer--;
            if (gracePeriodTimer == 0) {
                startShowdown();
            }
            return;
        }

        if (!isBorderWaitingPhase) {
            updatePlayerActionBar();
            interpolateBorderCenter();
        }

        borderTimer -= 5L;

        if (borderTimer <= 0) {
            advanceToNextPhase();
        }
    }

    private void advanceToNextPhase() {
        isBorderWaitingPhase = !isBorderWaitingPhase;
        World world = Bukkit.getWorld("world");
        if (world == null) return;

        if (isBorderWaitingPhase) {
            playerManager.getAllGamePlayers().stream()
                    .filter(GamePlayer::isOnline)
                    .filter(gp -> gp.getBukkitPlayer().getGameMode() == GameMode.SURVIVAL)
                    .forEach(gp -> gp.getBukkitPlayer().spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent("")));

            borderPhase++;
            if (borderPhase >= PHASE_CONFIG.length) {
                Bukkit.broadcastMessage("§e[자기장] §f모든 자기장이 축소되었습니다. §c2분§f 후에 쇼다운이 시작됩니다!");
                this.gracePeriodTimer = 120 * 4; // 120 seconds * (20/5) ticks per second
                return;
            }

            int waitTime = PHASE_CONFIG[borderPhase][0];
            this.borderTimer = (long)waitTime * 20L;
            int nextShrinkSize = PHASE_CONFIG[borderPhase][1];
            Bukkit.broadcastMessage(String.format("§e[자기장] §f다음 자기장은 §c%d분 %d초§f 후에 §a%d§f 크기로 축소됩니다.",
                    waitTime / 60, waitTime % 60, nextShrinkSize));

        } else {
            WorldBorder border = world.getWorldBorder();
            this.oldCenter = border.getCenter();
            this.targetSize = PHASE_CONFIG[borderPhase][1];
            this.shrinkTimeInSeconds = PHASE_CONFIG[borderPhase][2];
            this.borderTimer = (long)this.shrinkTimeInSeconds * 20L;
            this.shrinkProgressTicks = 0;

            double maxCenterShift = (border.getSize() - this.targetSize) / 2.0;
            Location finalCenter = this.oldCenter;
            if (maxCenterShift > 0) {
                double shiftX = (random.nextDouble() * 2 - 1) * maxCenterShift;
                double shiftZ = (random.nextDouble() * 2 - 1) * maxCenterShift;
                finalCenter = new Location(world, this.oldCenter.getX() + shiftX, this.oldCenter.getY(), this.oldCenter.getZ() + shiftZ);
            }
            this.targetCenter = finalCenter;

            for (int i = 0; i < 2; i++) {
                Location randomSpawnLoc = getRandomLocationAroundCenter(this.targetCenter, 50, 100);
                spawnSupplyCrate(randomSpawnLoc, this.borderPhase);
            }

            border.setSize(this.targetSize, this.shrinkTimeInSeconds);
            Bukkit.broadcastMessage(String.format("§e[자기장] §c자기장이 §a%d분 %d초§c에 걸쳐 §a%d§c 크기로 축소됩니다! (새 중심: X:%d, Z:%d)",
                    shrinkTimeInSeconds / 60, shrinkTimeInSeconds % 60, (int)this.targetSize, (int) this.targetCenter.getX(), (int) this.targetCenter.getZ()));
        }
    }

    private void interpolateBorderCenter() {
        int totalShrinkTicks = shrinkTimeInSeconds * 20;
        if (shrinkProgressTicks < totalShrinkTicks) {
            shrinkProgressTicks++;
            double progressRatio = (double) shrinkProgressTicks / (double) totalShrinkTicks;
            double currentX = oldCenter.getX() + (targetCenter.getX() - oldCenter.getX()) * progressRatio;
            double currentZ = oldCenter.getZ() + (targetCenter.getZ() - oldCenter.getZ()) * progressRatio;
            World world = Bukkit.getWorld("world");
            if (world != null) {
                world.getWorldBorder().setCenter(currentX, currentZ);
            }
        }
    }

    private void updatePlayerActionBar() {
        World world = Bukkit.getWorld("world");
        if (world == null) return;
        WorldBorder border = world.getWorldBorder();
        Location currentCenter = border.getCenter();
        double currentSize = border.getSize();
        double halfCurrentSize = currentSize / 2.0;

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() != GameMode.SURVIVAL) continue;

            Location playerLoc = player.getLocation();

            if (!border.isInside(playerLoc)) {
                double nearestX = currentCenter.getX() + Math.max(-halfCurrentSize, Math.min(halfCurrentSize, playerLoc.getX() - currentCenter.getX()));
                double nearestZ = currentCenter.getZ() + Math.max(-halfCurrentSize, Math.min(halfCurrentSize, playerLoc.getZ() - currentCenter.getZ()));
                Location nearestSafePoint = new Location(world, nearestX, playerLoc.getY(), nearestZ);
                double distanceToSafeZone = playerLoc.distance(nearestSafePoint);
                String direction = getRelativeDirectionArrow(player, currentCenter);
                player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent("§c" + direction + " 안전지대까지 약 " + String.format("%.0f", distanceToSafeZone) + "m"));
            } else {
                if (targetCenter != null) {
                    double halfFinalSize = targetSize / 2.0;
                    Location currentInterpolatedCenter = targetCenter;
                    int totalShrinkTicks = shrinkTimeInSeconds * 20;
                    if (shrinkProgressTicks > 0 && shrinkProgressTicks < totalShrinkTicks) {
                        double progressRatio = (double) shrinkProgressTicks / (double) totalShrinkTicks;
                        double currentInterpolatedX = oldCenter.getX() + (targetCenter.getX() - oldCenter.getX()) * progressRatio;
                        double currentInterpolatedZ = oldCenter.getZ() + (targetCenter.getZ() - oldCenter.getZ()) * progressRatio;
                        currentInterpolatedCenter = new Location(world, currentInterpolatedX, targetCenter.getY(), currentInterpolatedZ);
                    }

                    boolean isOutsideFinal = Math.abs(playerLoc.getX() - currentInterpolatedCenter.getX()) > halfFinalSize ||
                                             Math.abs(playerLoc.getZ() - currentInterpolatedCenter.getZ()) > halfFinalSize;

                    if (isOutsideFinal) {
                        double nearestX = currentInterpolatedCenter.getX() + Math.max(-halfFinalSize, Math.min(halfFinalSize, playerLoc.getX() - currentInterpolatedCenter.getX()));
                        double nearestZ = currentInterpolatedCenter.getZ() + Math.max(-halfFinalSize, Math.min(halfFinalSize, playerLoc.getZ() - currentInterpolatedCenter.getZ()));
                        Location nearestFinalSafePoint = new Location(world, nearestX, playerLoc.getY(), nearestZ);
                        double distanceToFinalSafeZone = playerLoc.distance(nearestFinalSafePoint);
                        String direction = getRelativeDirectionArrow(player, currentInterpolatedCenter);
                        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent("§e" + direction + " 다음 안전지대까지 약 " + String.format("%.0f", distanceToFinalSafeZone) + "m"));
                    } else {
                        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent("§a안전지대"));
                    }
                } else {
                    player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent("§a안전지대"));
                }
            }
        }
    }

    private String getRelativeDirectionArrow(Player player, Location to) {
        if (player == null || to == null) return "";
        Location from = player.getLocation();
        double targetAngle = Math.toDegrees(Math.atan2(to.getZ() - from.getZ(), to.getX() - from.getX()));
        double playerAngle = -player.getLocation().getYaw() - 90;
        double relativeAngle = targetAngle - playerAngle;
        while (relativeAngle <= -180) relativeAngle += 360;
        while (relativeAngle > 180) relativeAngle -= 360;

        if (relativeAngle >= -22.5 && relativeAngle < 22.5) return "↑";
        else if (relativeAngle >= 22.5 && relativeAngle < 67.5) return "↗";
        else if (relativeAngle >= 67.5 && relativeAngle < 112.5) return "→";
        else if (relativeAngle >= 112.5 && relativeAngle < 157.5) return "↘";
        else if (relativeAngle >= 157.5 || relativeAngle < -157.5) return "↓";
        else if (relativeAngle >= -157.5 && relativeAngle < -112.5) return "↙";
        else if (relativeAngle >= -112.5 && relativeAngle < -67.5) return "←";
        else if (relativeAngle >= -67.5 && relativeAngle < -22.5) return "↖";
        else return " ";
    }

    private void spawnSupplyCrate(Location centerLocation, int currentPhase) {
        World world = Bukkit.getWorld("world");
        if (world == null) return;
        Location chestLoc = world.getHighestBlockAt(centerLocation.getBlockX(), centerLocation.getBlockZ()).getLocation().add(0, 1, 0);
        Block chestBlock = chestLoc.getBlock();
        chestBlock.setType(Material.CHEST);

        if (chestBlock.getState() instanceof Chest) {
            Chest chest = (Chest) chestBlock.getState();
            chest.setCustomName("§e보급 상자");
            chest.update();
            Inventory inv = chest.getInventory();

            if (currentPhase == 0) {
                ItemStack lance = itemManager.createItem(Textures_CatchTheTail.LANCE_OF_RETRIBUTION, 1);
                if (lance != null) inv.setItem(random.nextInt(inv.getSize()), lance);
                fillBasicLoot(inv);
                Bukkit.broadcastMessage(String.format("§b[보급] §f새로운 안전 구역 주변에 §e보급 상자§f가 생성되었습니다! (X: %d, Y: %d, Z: %d)",
                        chestLoc.getBlockX(), chestLoc.getBlockY(), chestLoc.getBlockZ()));
            } else {
                if (random.nextDouble() < 0.3) {
                    fillAdvancedLoot(inv);
                    Bukkit.broadcastMessage(String.format("§b[보급] §6§l고급 보급 상자§f가 생성되었습니다! (X: %d, Y: %d, Z: %d)",
                            chestLoc.getBlockX(), chestLoc.getBlockY(), chestLoc.getBlockZ()));
                } else {
                    fillBasicLoot(inv);
                    Bukkit.broadcastMessage(String.format("§b[보급] §f새로운 안전 구역 주변에 §e보급 상자§f가 생성되었습니다! (X: %d, Y: %d, Z: %d)",
                            chestLoc.getBlockX(), chestLoc.getBlockY(), chestLoc.getBlockZ()));
                }
            }

            Location beaconLoc = chestLoc.clone().subtract(0, 2, 0);
            beaconLoc.getBlock().setType(Material.BEACON);
            Location platformLoc = chestLoc.clone().subtract(0, 3, 0);
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    platformLoc.clone().add(x, 0, z).getBlock().setType(Material.DIAMOND_BLOCK);
                }
            }
            this.addSupplyCrate(chestLoc);
        }
    }

    private void fillBasicLoot(Inventory inv) {
        inv.setItem(random.nextInt(inv.getSize()), new ItemStack(Material.ARROW, 16 + random.nextInt(17)));
        inv.setItem(random.nextInt(inv.getSize()), new ItemStack(Material.BREAD, 8 + random.nextInt(9)));
        inv.setItem(random.nextInt(inv.getSize()), new ItemStack(Material.IRON_INGOT, 5 + random.nextInt(6)));
    }

    private void fillAdvancedLoot(Inventory inv) {
        inv.setItem(random.nextInt(inv.getSize()), new ItemStack(Material.DIAMOND, 2 + random.nextInt(3)));
        inv.setItem(random.nextInt(inv.getSize()), new ItemStack(Material.GOLDEN_APPLE, 1 + random.nextInt(3)));
        ItemStack compass = itemManager.createItem(Textures_CatchTheTail.COMPASS_OF_HATRED, 1);
        if (compass != null) inv.setItem(random.nextInt(inv.getSize()), compass);
    }
}