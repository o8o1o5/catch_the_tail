package dev.o8o1o5.catchTheTail.application.game;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.item.ItemManager;
import dev.o8o1o5.catchTheTail.domain.item.GameItemInfo;
import dev.o8o1o5.catchTheTail.application.item.GameItemRegistry;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.application.target.TargetManager;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public class SupplyCrateManager {

    private final CatchTheTail plugin;
    private final GameSession gameSession;
    private final ItemManager itemManager;
    private final PlayerManager playerManager;
    private final TargetManager targetManager;
    private final Random random = new Random();

    private long crateSpawnTimer = 0;
    private static final long CRATE_SPAWN_INTERVAL_TICKS = 240;
    private final Map<Location, CrateData> activeCrates = new HashMap<>();

    // --- Probabilities for each tier ---
    private static final double HIGH_TIER_CHANCE = 0.30;
    private static final double EPIC_TIER_CHANCE = 0.10;

    public enum CrateTier {
        MEDIUM(0.15, 1),
        HIGH(0.35, 2),
        EPIC(0.65, 3);

        private final double slotFillChance;
        private final int points;

        CrateTier(double slotFillChance, int points) {
            this.slotFillChance = slotFillChance;
            this.points = points;
        }

        public double getSlotFillChance() { return slotFillChance; }
        public int getPoints() { return points; }

        public String getDisplayName() {
            return switch (this) {
                case MEDIUM -> ChatColor.GRAY + "중급";
                case HIGH -> ChatColor.AQUA + "상급";
                case EPIC -> ChatColor.GOLD + "최상급";
            };
        }
    }

    private static class CrateData {
        final CrateTier tier;
        final long despawnTime;
        final Set<UUID> lootedBy = new HashSet<>();

        CrateData(CrateTier tier, long despawnTime) {
            this.tier = tier;
            this.despawnTime = despawnTime;
        }
    }

    public SupplyCrateManager(CatchTheTail plugin, GameSession gameSession, TargetManager targetManager) {
        this.plugin = plugin;
        this.gameSession = gameSession;
        this.itemManager = plugin.getItemManager();
        this.playerManager = plugin.getPlayerManager();
        this.targetManager = targetManager;
    }

    public void tick() {
        crateSpawnTimer++;
        if (crateSpawnTimer >= CRATE_SPAWN_INTERVAL_TICKS) {
            spawnCrates();
            crateSpawnTimer = 0;
        }

        activeCrates.entrySet().removeIf(entry -> {
            Location loc = entry.getKey();
            CrateData data = entry.getValue();

            if (System.currentTimeMillis() >= data.despawnTime) {
                loc.getBlock().setType(Material.AIR);
                return true;
            }
            return false;
        });
    }

    private void spawnCrates() {
        int numberOfCrates = random.nextInt(3) + 1;

        for (int i = 0; i < numberOfCrates; i++) {
            Location spawnLoc = gameSession.getRandomSafeLocation();
            if (spawnLoc != null) {
                double tierRoll = random.nextDouble();
                CrateTier tier;

                if (tierRoll < EPIC_TIER_CHANCE) {
                    tier = CrateTier.EPIC;
                } else if (tierRoll < EPIC_TIER_CHANCE + HIGH_TIER_CHANCE) {
                    tier = CrateTier.HIGH;
                } else {
                    tier = CrateTier.MEDIUM;
                }

                spawnCrateAtLocation(spawnLoc, tier);
                Bukkit.broadcastMessage(ChatColor.YELLOW + "[보급품] " + tier.getDisplayName() + "§e 보급 상자가 §b" +
                        spawnLoc.getBlockX() + ", " + spawnLoc.getBlockY() + ", " + spawnLoc.getBlockZ() + "§e 에 착륙했습니다!");
            }
        }
    }

    private void spawnCrateAtLocation(Location loc, CrateTier tier) {
        World world = loc.getWorld();
        if (world == null) return;

        Block block = world.getBlockAt(loc);
        block.setType(Material.CHEST);

        if (block.getState() instanceof Chest chest) {
            populateChest(chest.getInventory(), tier);
            CrateData crateData = new CrateData(tier, System.currentTimeMillis() + (5 * 60 * 1000));
            activeCrates.put(chest.getLocation(), crateData);
        }
    }

    public void handleCrateOpen(Player player, Location crateLocation) {
        CrateData crateData = activeCrates.get(crateLocation);
        if (crateData == null) return;

        if (crateData.lootedBy.contains(player.getUniqueId())) return;
        crateData.lootedBy.add(player.getUniqueId());

        GamePlayer gamePlayer = playerManager.getGamePlayer(player.getUniqueId());
        if (gamePlayer == null || !gameSession.isGameInProgress()) return;

        int oldLevel = gamePlayer.getCompassLevel();
        int pointsToAdd = crateData.tier.getPoints();
        gamePlayer.setCompassPoints(gamePlayer.getCompassPoints() + pointsToAdd);
        int newTotalPoints = gamePlayer.getCompassPoints();

        String message = String.format("%s§f 상자를 열어 §b%d§f 나침반 포인트를 획득했습니다! (§a%d§f/§a5§f)",
                crateData.tier.getDisplayName(), pointsToAdd, newTotalPoints % 5);
        player.sendMessage(ChatColor.AQUA + "[나침반] " + message);

        int newLevel = newTotalPoints / 5;
        if (newLevel > oldLevel) {
            gamePlayer.setCompassLevel(newLevel);
            player.sendMessage(ChatColor.AQUA + "[나침반] " + ChatColor.GREEN + "레벨 업! 나침반이 강화되었습니다! [레벨 " + newLevel + "]");
        }
        itemManager.updateCompassLore(gamePlayer);
    }

    private void populateChest(Inventory inventory, CrateTier tier) {
        inventory.clear();
        List<GameItemInfo> weightedItems = new ArrayList<>();
        int totalWeight = 0;

        for (GameItemInfo item : GameItemRegistry.getAllItems().values()) {
            if (item.getSupplyWeight() > 0) {
                weightedItems.add(item);
                totalWeight += item.getSupplyWeight();
            }
        }

        Map<ItemStack, Integer> vanillaWeightedItems = new HashMap<>();
        vanillaWeightedItems.put(new ItemStack(Material.GOLDEN_APPLE), 1);
        vanillaWeightedItems.put(new ItemStack(Material.ARROW, 16), 12);
        vanillaWeightedItems.put(new ItemStack(Material.BOW, 1), 3);
        vanillaWeightedItems.put(new ItemStack(Material.BREAD, 2), 10);
        vanillaWeightedItems.put(new ItemStack(Material.SPECTRAL_ARROW, 2), 4);

        for (Integer weight : vanillaWeightedItems.values()) {
            totalWeight += weight;
        }

        for (int i = 0; i < inventory.getSize(); i++) {
            if (random.nextDouble() < tier.getSlotFillChance()) {
                ItemStack itemToPlace = selectWeightedRandomItem(weightedItems, vanillaWeightedItems, totalWeight);
                if (itemToPlace != null) {
                    inventory.setItem(i, itemToPlace);
                }
            }
        }
    }

    private ItemStack selectWeightedRandomItem(List<GameItemInfo> customItems, Map<ItemStack, Integer> vanillaItems, int totalWeight) {
        if (totalWeight <= 0) return null;
        int randomWeight = random.nextInt(totalWeight);

        for (GameItemInfo customItem : customItems) {
            randomWeight -= customItem.getSupplyWeight();
            if (randomWeight < 0) {
                return itemManager.createItem(customItem.getId(), 1);
            }
        }

        for (Map.Entry<ItemStack, Integer> entry : vanillaItems.entrySet()) {
            randomWeight -= entry.getValue();
            if (randomWeight < 0) {
                return entry.getKey().clone();
            }
        }
        return null;
    }

    public void onCrateClosed(Location loc) {
        if (activeCrates.containsKey(loc)) {
            activeCrates.remove(loc);
            loc.getBlock().setType(Material.AIR);
        }
    }

    public void clearAllCrates() {
        for (Location loc : activeCrates.keySet()) {
            loc.getBlock().setType(Material.AIR);
        }
        activeCrates.clear();
        crateSpawnTimer = 0;
    }

    public boolean isSupplyCrate(Location location) {
        return activeCrates.containsKey(location);
    }

    public Location findClosestActiveCrateLocation(Location playerLocation) {
        return findClosestCrate(playerLocation, data -> true);
    }

    public Location findClosestActiveCrateLocation(Location playerLocation, CrateTier tier) {
        return findClosestCrate(playerLocation, data -> data.tier == tier);
    }

    private Location findClosestCrate(Location playerLocation, java.util.function.Predicate<CrateData> predicate) {
        if (activeCrates.isEmpty()) return null;

        Location closestCrate = null;
        double minDistance = Double.MAX_VALUE;

        for (Map.Entry<Location, CrateData> entry : activeCrates.entrySet()) {
            Location crateLocation = entry.getKey();
            CrateData crateData = entry.getValue();

            if (!predicate.test(crateData) || !crateLocation.getWorld().equals(playerLocation.getWorld())) {
                continue;
            }

            double distance = playerLocation.distanceSquared(crateLocation);
            if (distance < minDistance) {
                minDistance = distance;
                closestCrate = crateLocation;
            }
        }
        return closestCrate;
    }
}