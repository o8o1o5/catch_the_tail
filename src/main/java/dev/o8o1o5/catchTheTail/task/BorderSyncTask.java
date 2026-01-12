package dev.o8o1o5.catchTheTail.task;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.Textures_CatchTheTail;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Random;

public class BorderSyncTask extends BukkitRunnable {
    private final CatchTheTail plugin;
    private final World world;
    private final Random random = new Random();

    private int phase = 0;
    private long timer = 0; // Changed to long
    private boolean isWaitingPhase = true;
    private int gracePeriodTimer = -1;

    // 수동 보간을 위한 변수
    private Location oldCenter, targetCenter;
    private double targetSize;
    private int shrinkTimeInSeconds;
    private int shrinkProgressTicks = 0;


    // 단계별 설정: {대기 시간, 축소 후 크기, 축소 시간}
    private static final int[][] PHASE_CONFIG = {
            {600, 7500, 600},  // Phase 0: 10분 대기, 10분에 걸쳐 7500으로 축소
            {180, 5000, 480},  // Phase 1: 3분 대기, 8분에 걸쳐 5000으로 축소
            {180, 3000, 360},  // Phase 2: 3분 대기, 6분에 걸쳐 3000으로 축소
            {120, 2000, 300},  // Phase 3: 2분 대기, 5분에 걸쳐 2000으로 축소
            {120, 1000, 240},  // Phase 4: 2분 대기, 4분에 걸쳐 1000으로 축소
            {90, 500, 180},    // Phase 5: 1.5분 대기, 3분에 걸쳐 500으로 축소
            {60, 200, 120}     // Phase 6: 1분 대기, 2분에 걸쳐 200으로 축소
    };

    public BorderSyncTask(CatchTheTail plugin, World world) {
        this.plugin = plugin;
        this.world = world;
        this.timer = (long)PHASE_CONFIG[0][0] * 20L; // Initialize timer in ticks
        Bukkit.broadcastMessage("§e[자기장] §f게임이 시작되었습니다! 자기장은 §c10분§f 후에 축소됩니다.");
    }

    @Override
    public void run() {
        if (gracePeriodTimer > 0) {
            gracePeriodTimer--;
            if (gracePeriodTimer == 0) {
                if (plugin.getGameManager().isGameInProgress()) {
                    plugin.getGameManager().startShowdown();
                }
                this.cancel();
            }
            return;
        }

        if (!isWaitingPhase) {
            updatePlayerActionBar();
            interpolateBorderCenter();
        }

        timer -= 5L; // Decrement by 5 ticks, as the task runs every 5 ticks

        if (timer <= 0) {
            advanceToNextPhase();
        }
    }

    private void interpolateBorderCenter() {
        int totalShrinkTicks = shrinkTimeInSeconds * 20;
        if (shrinkProgressTicks < totalShrinkTicks) {
            shrinkProgressTicks++;
            double progressRatio = (double) shrinkProgressTicks / (double) totalShrinkTicks;

            // 중심만 보간
            double currentX = oldCenter.getX() + (targetCenter.getX() - oldCenter.getX()) * progressRatio;
            double currentZ = oldCenter.getZ() + (targetCenter.getZ() - oldCenter.getZ()) * progressRatio;

            world.getWorldBorder().setCenter(currentX, currentZ);
        }
    }

    private void updatePlayerActionBar() {
        WorldBorder border = world.getWorldBorder();
        Location currentCenter = border.getCenter();
        double currentSize = border.getSize();
        double halfCurrentSize = currentSize / 2.0;

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() != GameMode.SURVIVAL) continue;

            Location playerLoc = player.getLocation();

            // 1. 현재 자기장(실시간 대미지를 주는) 밖에 있는지 확인
            if (!border.isInside(playerLoc)) {
                // 현재 자기장 밖에 있음 (대미지를 입는 상태)
                double nearestX = currentCenter.getX() + Math.max(-halfCurrentSize, Math.min(halfCurrentSize, playerLoc.getX() - currentCenter.getX()));
                double nearestZ = currentCenter.getZ() + Math.max(-halfCurrentSize, Math.min(halfCurrentSize, playerLoc.getZ() - currentCenter.getZ()));
                Location nearestSafePoint = new Location(world, nearestX, playerLoc.getY(), nearestZ);
                double distanceToSafeZone = playerLoc.distance(nearestSafePoint);
                String direction = getRelativeDirectionArrow(player, currentCenter);

                player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                        new TextComponent("§c" + direction + " 안전지대까지 약 " + String.format("%.0f", distanceToSafeZone) + "m"));
            } else {
                // 현재 자기장 안에는 있음 (대미지를 입지 않는 상태)
                // 2. 최종 자기장 밖에 있는지 확인
                if (targetCenter != null) {
                    double halfFinalSize = targetSize / 2.0;

                    // 현재 보간된 중심 계산
                    Location currentInterpolatedCenter = targetCenter;
                    int totalShrinkTicks = shrinkTimeInSeconds * 20;
                    if (shrinkProgressTicks > 0 && shrinkProgressTicks < totalShrinkTicks) { // Shrinking is in progress
                        double progressRatio = (double) shrinkProgressTicks / (double) totalShrinkTicks;
                        double currentInterpolatedX = oldCenter.getX() + (targetCenter.getX() - oldCenter.getX()) * progressRatio;
                        double currentInterpolatedZ = oldCenter.getZ() + (targetCenter.getZ() - oldCenter.getZ()) * progressRatio;
                        currentInterpolatedCenter = new Location(world, currentInterpolatedX, targetCenter.getY(), currentInterpolatedZ);
                    }

                    // 가상 WorldBorder를 사용하지 않고 직접 좌표 계산으로 변경 (더 효율적)
                    boolean isOutsideFinal = Math.abs(playerLoc.getX() - currentInterpolatedCenter.getX()) > halfFinalSize ||
                                             Math.abs(playerLoc.getZ() - currentInterpolatedCenter.getZ()) > halfFinalSize;

                    if (isOutsideFinal) {
                        // 최종 자기장 밖에 있음 (지금은 안전하지만 이동해야 함)
                        double nearestX = currentInterpolatedCenter.getX() + Math.max(-halfFinalSize, Math.min(halfFinalSize, playerLoc.getX() - currentInterpolatedCenter.getX()));
                        double nearestZ = currentInterpolatedCenter.getZ() + Math.max(-halfFinalSize, Math.min(halfFinalSize, playerLoc.getZ() - currentInterpolatedCenter.getZ()));
                        Location nearestFinalSafePoint = new Location(world, nearestX, playerLoc.getY(), nearestZ);
                        double distanceToFinalSafeZone = playerLoc.distance(nearestFinalSafePoint);
                        String direction = getRelativeDirectionArrow(player, currentInterpolatedCenter);

                        player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                                new TextComponent("§e" + direction + " 다음 안전지대까지 약 " + String.format("%.0f", distanceToFinalSafeZone) + "m"));
                    } else {
                        // 현재와 최종 자기장 모두에 포함 (완벽히 안전)
                        player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                                new TextComponent("§a안전지대"));
                    }
                } else {
                    // 대기 시간 등 targetCenter가 없는 경우
                    player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                            new TextComponent("§a안전지대"));
                }
            }
        }
    }

    private String getRelativeDirectionArrow(Player player, Location to) {
        if (player == null || to == null) return "";

        Location from = player.getLocation();

        // 1. Get angle from player to target
        double targetAngle = Math.toDegrees(Math.atan2(to.getZ() - from.getZ(), to.getX() - from.getX()));

        // 2. Get player's looking direction angle (yaw)
        // Minecraft yaw: 0=South, -90=East, 180=North, 90=West
        // We need to convert it to a standard mathematical angle where 0=East.
        double playerAngle = player.getLocation().getYaw();
        playerAngle = -playerAngle - 90; // Conversion formula

        // 3. Calculate relative angle
        double relativeAngle = targetAngle - playerAngle;

        // Normalize angle to -180 to 180
        while (relativeAngle <= -180) relativeAngle += 360;
        while (relativeAngle > 180) relativeAngle -= 360;

        // 4. Return arrow based on relative angle
        if (relativeAngle >= -22.5 && relativeAngle < 22.5) {
            return "↑"; // Forward
        } else if (relativeAngle >= 22.5 && relativeAngle < 67.5) {
            return "↗"; // Forward-Right
        } else if (relativeAngle >= 67.5 && relativeAngle < 112.5) {
            return "→"; // Right
        } else if (relativeAngle >= 112.5 && relativeAngle < 157.5) {
            return "↘"; // Back-Right
        } else if (relativeAngle >= 157.5 || relativeAngle < -157.5) {
            return "↓"; // Back
        } else if (relativeAngle >= -157.5 && relativeAngle < -112.5) {
            return "↙"; // Back-Left
        } else if (relativeAngle >= -112.5 && relativeAngle < -67.5) {
            return "←"; // Left
        } else if (relativeAngle >= -67.5 && relativeAngle < -22.5) {
            return "↖"; // Forward-Left
        } else {
            return " "; // Should not happen
        }
    }

    private void advanceToNextPhase() {
        isWaitingPhase = !isWaitingPhase;

        if (isWaitingPhase) { // 대기 단계로 전환
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getGameMode() == GameMode.SURVIVAL) {
                    player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(""));
                }
            }

            phase++;
            if (phase >= PHASE_CONFIG.length) {
                Bukkit.broadcastMessage("§e[자기장] §f모든 자기장이 축소되었습니다. §c2분§f 후에 쇼다운이 시작됩니다!");
                this.gracePeriodTimer = 120;
                return;
            }

            int waitTime = PHASE_CONFIG[phase][0];
            this.timer = (long)waitTime * 20L; // Set timer in ticks
            int nextShrinkSize = PHASE_CONFIG[phase][1];

            Bukkit.broadcastMessage(String.format("§e[자기장] §f다음 자기장은 §c%d분 %d초§f 후에 §a%d§f 크기로 축소됩니다.",
                    waitTime / 60, waitTime % 60, nextShrinkSize));

        } else { // 축소 단계로 전환
            WorldBorder border = world.getWorldBorder();
            this.oldCenter = border.getCenter();
            this.targetSize = PHASE_CONFIG[phase][1];
            this.shrinkTimeInSeconds = PHASE_CONFIG[phase][2];
            this.timer = (long)this.shrinkTimeInSeconds * 20L; // Set timer in ticks
            this.shrinkProgressTicks = 0;

            double maxCenterShift = (border.getSize() - this.targetSize) / 2.0;
            Location finalCenter = this.oldCenter;
            if (maxCenterShift > 0) {
                double shiftX = (random.nextDouble() * 2 - 1) * maxCenterShift;
                double shiftZ = (random.nextDouble() * 2 - 1) * maxCenterShift;
                finalCenter = new Location(world, this.oldCenter.getX() + shiftX, this.oldCenter.getY(), this.oldCenter.getZ() + shiftZ);
            }
            this.targetCenter = finalCenter;

            // 보급 상자 2개 생성
            for (int i = 0; i < 2; i++) {
                Location randomSpawnLoc = getRandomLocationAroundCenter(this.targetCenter, 50, 100); // 중앙에서 50~100블록 내 랜덤 위치
                spawnSupplyCrate(randomSpawnLoc, this.phase);
            }

            // 서버 네이티브 기능을 이용해 크기 축소 시작
            border.setSize(this.targetSize, this.shrinkTimeInSeconds);

            Bukkit.broadcastMessage(String.format("§e[자기장] §c자기장이 §a%d분 %d초§c에 걸쳐 §a%d§c 크기로 축소됩니다! (새 중심: X:%d, Z:%d)",
                    shrinkTimeInSeconds / 60, shrinkTimeInSeconds % 60, (int)this.targetSize, (int) this.targetCenter.getX(), (int) this.targetCenter.getZ()));
        }
    }

    private void spawnSupplyCrate(Location centerLocation, int currentPhase) {
        Location chestLoc = world.getHighestBlockAt(centerLocation.getBlockX(), centerLocation.getBlockZ()).getLocation().add(0, 1, 0);
        Block chestBlock = chestLoc.getBlock();
        chestBlock.setType(Material.CHEST);

        if (chestBlock.getState() instanceof Chest) {
            Chest chest = (Chest) chestBlock.getState();
            chest.setCustomName("§e보급 상자");
            chest.update();
            Inventory inv = chest.getInventory();

            // Loot logic
            if (currentPhase == 0) {
                // First crate guaranteed loot
                ItemStack lance = plugin.getItemManager().createItem(Textures_CatchTheTail.LANCE_OF_RETRIBUTION, 1);
                if (lance != null) {
                    inv.setItem(random.nextInt(inv.getSize()), lance);
                }
                fillBasicLoot(inv);
                Bukkit.broadcastMessage(String.format("§b[보급] §f새로운 안전 구역 주변에 §e보급 상자§f가 생성되었습니다! (X: %d, Y: %d, Z: %d)",
                        chestLoc.getBlockX(), chestLoc.getBlockY(), chestLoc.getBlockZ()));
            } else {
                if (random.nextDouble() < 0.3) { // 30% chance for advanced loot
                    fillAdvancedLoot(inv);
                    Bukkit.broadcastMessage(String.format("§b[보급] §6§l고급 보급 상자§f가 생성되었습니다! (X: %d, Y: %d, Z: %d)",
                            chestLoc.getBlockX(), chestLoc.getBlockY(), chestLoc.getBlockZ()));
                } else { // 70% chance for basic loot
                    fillBasicLoot(inv);
                    Bukkit.broadcastMessage(String.format("§b[보급] §f새로운 안전 구역 주변에 §e보급 상자§f가 생성되었습니다! (X: %d, Y: %d, Z: %d)",
                            chestLoc.getBlockX(), chestLoc.getBlockY(), chestLoc.getBlockZ()));
                }
            }


            // 신호기 구조물 생성
            Location beaconLoc = chestLoc.clone().subtract(0, 2, 0);
            beaconLoc.getBlock().setType(Material.BEACON);

            Location platformLoc = chestLoc.clone().subtract(0, 3, 0);
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    platformLoc.clone().add(x, 0, z).getBlock().setType(Material.DIAMOND_BLOCK);
                }
            }

            // GameManager에 보급 상자 위치 등록
            plugin.getGameManager().addSupplyCrate(chestLoc);
        }
    }

    private Location getRandomLocationAroundCenter(Location center, double minRadius, double maxRadius) {
        double angle = random.nextDouble() * 2 * Math.PI;
        double radius = minRadius + (random.nextDouble() * (maxRadius - minRadius));

        double x = center.getX() + radius * Math.cos(angle);
        double z = center.getZ() + radius * Math.sin(angle);

        // 높이는 나중에 highestBlockAt으로 결정될 것이므로, 여기서는 center.getY() 사용
        return new Location(world, x, center.getY(), z);
    }
    
    private void fillBasicLoot(Inventory inv) {
        inv.setItem(random.nextInt(inv.getSize()), new ItemStack(Material.ARROW, 16 + random.nextInt(17)));
        inv.setItem(random.nextInt(inv.getSize()), new ItemStack(Material.BREAD, 8 + random.nextInt(9)));
        inv.setItem(random.nextInt(inv.getSize()), new ItemStack(Material.IRON_INGOT, 5 + random.nextInt(6)));
    }

    private void fillAdvancedLoot(Inventory inv) {
        inv.setItem(random.nextInt(inv.getSize()), new ItemStack(Material.DIAMOND, 2 + random.nextInt(3)));
        inv.setItem(random.nextInt(inv.getSize()), new ItemStack(Material.GOLDEN_APPLE, 1 + random.nextInt(3)));

        ItemStack compass = plugin.getItemManager().createItem(Textures_CatchTheTail.COMPASS_OF_HATRED, 1);
        if (compass != null) {
            inv.setItem(random.nextInt(inv.getSize()), compass);
        }
    }
}