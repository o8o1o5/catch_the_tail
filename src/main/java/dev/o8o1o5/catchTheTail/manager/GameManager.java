package dev.o8o1o5.catchTheTail.manager;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.task.BorderSyncTask;
import dev.o8o1o5.catchTheTail.task.ProximityWarningTask;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.attribute.AttributeInstance;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Random;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;
import java.util.stream.Collectors;

public class GameManager {
    private final CatchTheTail plugin;
    private final TargetManager targetManager;
    private final PrisonManager prisonManager;
    private final Random random = new Random();
    private boolean isShowdownActive = false;
    private int initialPlayerCount = 0;

    // 심판 효과를 받은 플레이어들을 추적하는 Set
    private final Set<UUID> judgedPlayers = new HashSet<>();

    // "생명의 계약" 데이터를 위한 내부 클래스
    public static class PactOfLifeData {
        private final UUID pactTargetUUID;
        private final double dedicatedHP;
        private final UUID judgedPlayerUUID; // New field to store the UUID of the player who was judged by this pact user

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

    private BukkitTask borderTask;
    private BukkitTask proximityWarningTask;

    public GameManager(CatchTheTail plugin) {
        this.plugin = plugin;
        this.targetManager = new TargetManager();
        this.prisonManager = new PrisonManager(plugin);
    }

    public void startGame(List<Player> players) {
        if (isGameInProgress()) {
            stopGame(); // Ensures previous game states are cleared
        }

        // --- Reset states for new game ---
        judgedPlayers.clear(); // Clear judged players
        pactOfLifePlayers.clear(); // Clear pact of life players
        // 모든 보급 상자 구조물 제거
        new HashSet<>(supplyCrateLocations).forEach(this::removeSupplyCrateStructure);


        this.initialPlayerCount = players.size();
        targetManager.setupTargets(players);

        for (Player player : players) {
            player.getInventory().clear();
            player.setHealth(player.getMaxHealth()); // Full health
            player.setFoodLevel(20); // Full hunger
            player.setExp(0);
            player.setLevel(0);
            player.setGameMode(GameMode.SURVIVAL);
            player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
            player.setCompassTarget(player.getLocation());
            player.setFireTicks(0);
            player.setFallDistance(0);

            // Restore MAX_HEALTH to default 20.0 for a new game
            AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
            if (maxHealth != null && maxHealth.getBaseValue() != 20.0) {
                maxHealth.setBaseValue(20.0);
            }

            UUID targetUuid = targetManager.getTarget(player.getUniqueId());
            if (targetUuid != null) {
                Player target = Bukkit.getPlayer(targetUuid);
                if (target != null) {
                    player.sendMessage("§b[알림] §f당신의 타겟은 §c" + target.getName() + "§f 입니다. 추격을 시작하세요!");
                }
            }
        }

        World world = Bukkit.getWorld("world");
        if (world != null) {
            world.getWorldBorder().setCenter(0, 0);
            world.getWorldBorder().setSize(10000.0);
            world.getWorldBorder().setDamageAmount(0.2);
            world.getWorldBorder().setWarningDistance(10);

            this.borderTask = new BorderSyncTask(plugin, world).runTaskTimer(plugin, 0L, 5L);
            this.proximityWarningTask = new ProximityWarningTask(plugin).runTaskTimer(plugin, 0L, 10L);
        } else {
            Bukkit.getLogger().severe("월드 'world'를 찾을 수 없어 게임 태스크를 스케줄링할 수 없습니다!");
        }

        for (Player player : players) {
            Location randomLoc = getRandomSafeLocation();
            if (randomLoc != null) {
                player.teleport(randomLoc);
                player.sendMessage("§6[알림] §f꼬리잡기 게임이 시작되어 랜덤한 장소로 이동되었습니다.");
            } else {
                Bukkit.getLogger().warning("랜덤 스폰 위치를 찾을 수 없어 " + player.getName() + "님을 이동시키지 못했습니다.");
                player.sendMessage("§c[오류] §f랜덤 스폰 위치를 찾지 못했습니다.");
            }
        }
    }

    public void stopGame() {
        if (this.borderTask != null && !this.borderTask.isCancelled()) {
            this.borderTask.cancel();
        }
        if (this.proximityWarningTask != null && !this.proximityWarningTask.isCancelled()) {
            this.proximityWarningTask.cancel();
        }
        this.initialPlayerCount = 0;
        this.isShowdownActive = false;

        // Clear all custom effects and restore MAX_HEALTH
        // Remove 'judged' status for all players associated with ending Pacts of Life
        pactOfLifePlayers.values().forEach(data -> {
            if (data.getJudgedPlayerUUID() != null) {
                removeJudgedPlayer(data.getJudgedPlayerUUID());
            }
        });
        judgedPlayers.clear();
        pactOfLifePlayers.forEach((uuid, data) -> {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && p.isOnline()) {
                removePactEffects(p); // 계약 효과 제거
                AttributeInstance maxHealth = p.getAttribute(Attribute.MAX_HEALTH);
                if (maxHealth != null && maxHealth.getBaseValue() != 20.0) {
                    maxHealth.setBaseValue(20.0);
                    p.sendMessage("§d[생명의 계약] §f게임 종료로 최대 체력이 원래대로 돌아왔습니다.");
                }
            }
        });
        pactOfLifePlayers.clear();
        // 모든 보급 상자 구조물 제거
        new HashSet<>(supplyCrateLocations).forEach(this::removeSupplyCrateStructure);


        World world = Bukkit.getWorld("world");
        if (world != null) {
            world.getWorldBorder().reset();
        }

        targetManager.setupTargets(new java.util.ArrayList<>());
        Bukkit.broadcastMessage("§e[알림] §f꼬리잡기 게임이 종료되었습니다.");
    }

    public void handleTargetInheritance(Player killer, Player victim) {
        UUID killerId = killer.getUniqueId();
        UUID victimId = victim.getUniqueId();
        UUID victimsTargetId = targetManager.getTarget(victimId);

        // --- NEW: Check for Pact of Life recovery ---
        if (pactOfLifePlayers.containsKey(killerId)) {
            PactOfLifeData pactData = pactOfLifePlayers.get(killerId);
            if (pactData.getPactTargetUUID().equals(victimId)) {
                AttributeInstance maxHealth = killer.getAttribute(Attribute.MAX_HEALTH);
                if (maxHealth != null) {
                    double currentMaxHealth = maxHealth.getBaseValue();
                    double recoveredHP = pactData.getDedicatedHP();
                    maxHealth.setBaseValue(currentMaxHealth + recoveredHP);
                    killer.setHealth(Math.min(killer.getHealth(), maxHealth.getBaseValue()));
                    killer.sendMessage("§d[생명의 계약] §f타겟 처치로 바쳤던 체력 " + (recoveredHP / 2.0) + "칸을 회수했습니다!");
                }
                removePactOfLifePlayer(killerId);
            }
        }

        if (victimsTargetId != null && victimsTargetId.equals(killerId)) {
            Bukkit.broadcastMessage("§a[게임 종료] §f" + killer.getName() + " 님이 최종 승리했습니다!");
            stopGame();
            return;
        }

        UUID hunterOfVictimId = targetManager.getHunter(victimId);
        if (hunterOfVictimId != null) {
            targetManager.updateTarget(hunterOfVictimId, killerId);
            Player hunterOfVictim = Bukkit.getPlayer(hunterOfVictimId);
            if (hunterOfVictim != null) {
                hunterOfVictim.sendMessage("§e[알림] §f당신의 타겟이 사망하여 새로운 타겟 §c" + killer.getName() + "§f(으)로 변경되었습니다.");
            }
        }

        if (victimsTargetId != null) {
            targetManager.updateTarget(killerId, victimsTargetId);
            Player nextTarget = Bukkit.getPlayer(victimsTargetId);
            String nextName = (nextTarget != null) ? nextTarget.getName() : "알 수 없음";
            killer.sendMessage("§a[성공] §f타겟 처치! 이제 새로운 타겟 §c" + nextName + "§f 님을 추격하세요.");
        } else {
            targetManager.removeTarget(killerId);
        }

        // --- NEW: Check for Pact of Life loss on victim death ---
        if (isPlayerUnderPact(victimId)) {
            Bukkit.broadcastMessage("§d[생명의 계약] §f" + victim.getName() + "님이 계약을 이행하지 못하고 사망하여 바쳤던 체력을 회수할 수 없습니다!");
            removePactOfLifePlayer(victimId);
        }

        victim.setGameMode(GameMode.SPECTATOR);
        victim.sendMessage("§c당신은 탈락했습니다. 이제부터 관전 모드입니다.");
    }

    public void startShowdown() {
        if (isShowdownActive) return;
        this.isShowdownActive = true;

        Bukkit.broadcastMessage("§c§l[쇼다운] §e최후의 3인! 쇼다운이 시작됩니다!");

        World world = Bukkit.getWorld("world");
        if (world == null) return;

        WorldBorder worldBorder = world.getWorldBorder();
        long shrinkTime = 60;
        worldBorder.setSize(100, shrinkTime);
        Bukkit.broadcastMessage("§6[알림] §f월드 보더가 100x100 크기로 빠르게 줄어듭니다!");

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            Bukkit.broadcastMessage("§c§l[쇼다운] §e모든 플레이어의 위치가 드러납니다!");
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getGameMode() == GameMode.SURVIVAL) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, Integer.MAX_VALUE, 0));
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

    public double getCurrentBorderSize() {
        World world = Bukkit.getWorld("world");
        return (world != null) ? world.getWorldBorder().getSize() : 10000.0;
    }

    public TargetManager getTargetManager() { return targetManager; }
    public PrisonManager getPrisonManager() { return prisonManager; }
    public boolean isShowdownActive() { return isShowdownActive; }
    public int getInitialPlayerCount() { return initialPlayerCount; }
    public boolean isGameInProgress() { return initialPlayerCount > 0; }

    public void forceStartGame(Player player) {
        List<Player> players = new java.util.ArrayList<>();
        players.add(player);
        startGame(players);
    }

    public void addJudgedPlayer(UUID playerUuid) { judgedPlayers.add(playerUuid); }
    public void removeJudgedPlayer(UUID playerUuid) { judgedPlayers.remove(playerUuid); }
    public boolean isPlayerJudged(UUID playerUuid) { return judgedPlayers.contains(playerUuid); }

    public void addPactOfLifePlayer(UUID playerUuid, UUID pactTargetUuid, double dedicatedHp, UUID judgedPlayerUuid) {
        pactOfLifePlayers.put(playerUuid, new PactOfLifeData(pactTargetUuid, dedicatedHp, judgedPlayerUuid));
    }

    public void removePactOfLifePlayer(UUID playerUuid) {
        PactOfLifeData data = pactOfLifePlayers.remove(playerUuid);
        if (data != null) {
            Player player = Bukkit.getPlayer(playerUuid);
            if (player != null) {
                removePactEffects(player);
            }
            if (data.getJudgedPlayerUUID() != null) {
                removeJudgedPlayer(data.getJudgedPlayerUUID());
                Player judgedP = Bukkit.getPlayer(data.getJudgedPlayerUUID());
                if (judgedP != null && judgedP.isOnline()) {
                    judgedP.sendMessage("§a[심판] §f당신에 대한 '심판' 효과가 해제되었습니다.");
                }
            }
        }
    }
    public PactOfLifeData getPactOfLifeData(UUID playerUuid) { return pactOfLifePlayers.get(playerUuid); }
    public boolean isPlayerUnderPact(UUID playerUuid) { return pactOfLifePlayers.containsKey(playerUuid); }

    private void removePactEffects(Player player) {
        player.removePotionEffect(PotionEffectType.SPEED);
        player.removePotionEffect(PotionEffectType.STRENGTH);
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
}