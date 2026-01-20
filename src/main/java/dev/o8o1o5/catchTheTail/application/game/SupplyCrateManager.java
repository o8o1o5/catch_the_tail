package dev.o8o1o5.catchTheTail.application.game;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.item.CustomGameItem;
import dev.o8o1o5.catchTheTail.application.item.GameItemRegistry;
import dev.o8o1o5.catchTheTail.application.item.ItemManager;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.application.gameTarget.TargetManager;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public class SupplyCrateManager {

    private final CatchTheTail plugin;
    private final GameSession gameSession;

    private final ItemManager itemManager;

    private final PlayerManager playerManager;

    private final TargetManager targetManager;



    private final Random random = new Random();

    private long crateSpawnTimer = 0;

    private static final long CRATE_SPAWN_INTERVAL_TICKS = 240; // 1분 (240 calls, 5틱마다 호출되므로 240 * 5 = 1200틱)



    // --- Crate Data Management ---

    private static class CrateData {

        final CrateTier tier;

        final long despawnTime;

        final Set<UUID> lootedBy = new HashSet<>();



        CrateData(CrateTier tier, long despawnTime) {

            this.tier = tier;

            this.despawnTime = despawnTime;

        }

    }

    private final Map<Location, CrateData> activeCrates = new HashMap<>();





    // --- Crate Tier Configuration ---

    public enum CrateTier {

        MEDIUM(0.15, 1), // 15% chance per slot, 1 point

        HIGH(0.35, 2),   // 35% chance per slot, 2 points

        EPIC(0.65, 3);   // 65% chance per slot, 3 points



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



    // Probabilities for each tier to be selected

    private static final double HIGH_TIER_CHANCE = 0.30; // 30%

    private static final double EPIC_TIER_CHANCE = 0.10; // 10%

    // Medium tier chance is the remainder (60%)



    public SupplyCrateManager(CatchTheTail plugin, GameSession gameSession, ItemManager itemManager, PlayerManager playerManager, TargetManager targetManager) {

        this.plugin = plugin;

        this.gameSession = gameSession;

        this.itemManager = itemManager;

        this.playerManager = playerManager;

        this.targetManager = targetManager;

    }



                public void tick() {



        



        //            plugin.getLogger().info("SupplyCrateManager tick called. crateSpawnTimer: " + crateSpawnTimer + "/" + CRATE_SPAWN_INTERVAL_TICKS);



        



                    crateSpawnTimer++;



        



                    if (crateSpawnTimer >= CRATE_SPAWN_INTERVAL_TICKS) {



        



                        spawnCrates();



        



                        crateSpawnTimer = 0;



        



                    }



        //            long currentTime = System.currentTimeMillis();



                    // Use an iterator to safely remove elements during iteration



                    activeCrates.entrySet().removeIf(entry -> {



                        Location loc = entry.getKey();



                        CrateData data = entry.getValue();



                        if (System.currentTimeMillis() >= data.despawnTime) {



        //                    plugin.getLogger().info("  - Despawning crate at " + loc.toVector().toString() + " (Tier: " + data.tier.name() + ")");



                            loc.getBlock().setType(Material.AIR);



                            return true;



                        }



                        return false;



                    });



        //            if (!activeCrates.isEmpty()) {



        //                plugin.getLogger().info("  - Currently active crates: " + activeCrates.size());



        //            }



                }



    



                private void spawnCrates() {



    



        



    



        //            plugin.getLogger().info("Attempting to spawn crates.");



    



        



    



                    int numberOfCrates = random.nextInt(3) + 1; // Spawn 1, 2, or 3 crates with equal probability



    



        



    



        //            plugin.getLogger().info("  - Number of crates to spawn: " + numberOfCrates);



    



        



    



                    for (int i = 0; i < numberOfCrates; i++) {



    



        



    



                        Location spawnLoc = gameSession.getRandomSafeLocation();



    



        



    



                        if (spawnLoc != null) {



    



        



    



                            // 1. Determine Crate Tier here



    



        



    



                            double tierRoll = random.nextDouble();



    



        



    



                            CrateTier tier;



    



        



    



                            if (tierRoll < EPIC_TIER_CHANCE) {



    



        



    



                                tier = CrateTier.EPIC;



    



        



    



                            } else if (tierRoll < EPIC_TIER_CHANCE + HIGH_TIER_CHANCE) {



    



        



    



                                tier = CrateTier.HIGH;



    



        



    



                            } else {



    



        



    



                                tier = CrateTier.MEDIUM;



    



        



    



                            }



    



        



    



                            // 2. Spawn the crate with the determined tier



    



        



    



                            spawnCrateAtLocation(spawnLoc, tier);



    



        



    



                            // 3. Broadcast the message with the tier info



    



        



    



                            Bukkit.broadcastMessage(ChatColor.YELLOW + "[보급품] " + tier.getDisplayName() + "§e 보급 상자가 §b" +



    



        



    



                                    spawnLoc.getBlockX() + ", " + spawnLoc.getBlockY() + ", " + spawnLoc.getBlockZ() + "§e 에 착륙했습니다!");



    



        



    



        //                    plugin.getLogger().info("  - Spawned " + tier.name() + " crate at " + spawnLoc.toVector().toString());



    



        



    



                        } /*else {



    



        



    



                            plugin.getLogger().warning("  - Failed to find a safe spawn location for a crate.");



    



        



    



                        }*/



    



        



    



                    }



    



        



    



                }



    



        



    



            private void spawnCrateAtLocation(Location loc, CrateTier tier) {



    



                World world = loc.getWorld();



    



                if (world == null) return;



    



                Block block = world.getBlockAt(loc);



    



                block.setType(Material.CHEST);



    



                if (block.getState() instanceof Chest) {



    



                                Chest chest = (Chest) block.getState();



    



                                populateChest(chest.getInventory(), tier); // Pass the tier down



    



                                CrateData crateData = new CrateData(tier, System.currentTimeMillis() + (5 * 60 * 1000));



    



                                activeCrates.put(chest.getLocation(), crateData); // Store the actual block location of the chest



    



                }



    



            }



    



        



    



            public void handleCrateOpen(Player player, Location crateLocation) {



    



        //        plugin.getLogger().info("handleCrateOpen called for player: " + player.getName() + " at location: " + crateLocation.toString());



    



                CrateData crateData = activeCrates.get(crateLocation);



    



                if (crateData == null) {



    



        //            plugin.getLogger().info("handleCrateOpen: CrateData is null for " + crateLocation.toString() + ". Returning.");



    



                    return;



    



                }



    



        //        plugin.getLogger().info("handleCrateOpen: Crate tier: " + crateData.tier.name());



    



        



    



                // Prevent farming points from the same crate



    



                if (crateData.lootedBy.contains(player.getUniqueId())) {



    



        //            plugin.getLogger().info("handleCrateOpen: Player " + player.getName() + " already looted this crate. Returning.");



    



                    return;



    



                }



    



                crateData.lootedBy.add(player.getUniqueId());



    



        //        plugin.getLogger().info("handleCrateOpen: Player " + player.getName() + " added to lootedBy list.");



    



        



    



                GamePlayer gamePlayer = playerManager.getGamePlayer(player.getUniqueId());



    



                if (gamePlayer == null) {



    



        //            plugin.getLogger().info("handleCrateOpen: gamePlayer is null for " + player.getName() + ". Returning.");



    



                    return;



    



                }



    



                if (!gameSession.isGameInProgress()) {



    



        //            plugin.getLogger().info("handleCrateOpen: Game is not in progress. Returning.");



    



                    return;



    



                }



    



        //        plugin.getLogger().info("handleCrateOpen: Current compass points for " + player.getName() + ": " + gamePlayer.getCompassPoints());



    



        



    



                int oldLevel = gamePlayer.getCompassLevel();



    



                int pointsToAdd = crateData.tier.getPoints();



    



                gamePlayer.setCompassPoints(gamePlayer.getCompassPoints() + pointsToAdd);



    



                int newTotalPoints = gamePlayer.getCompassPoints();



    



        //        plugin.getLogger().info("handleCrateOpen: pointsToAdd: " + pointsToAdd + ", newTotalPoints: " + newTotalPoints);



    



        



    



                // Send detailed feedback message



    



                String message = String.format("%s§f 상자를 열어 §b%d§f 나침반 포인트를 획득했습니다! (§a%d§f/§a5§f)",



    



                        crateData.tier.getDisplayName(),



    



                        pointsToAdd,



    



                        newTotalPoints % 5);



    



                player.sendMessage(ChatColor.AQUA + "[나침반] " + message);



    



        //        plugin.getLogger().info("handleCrateOpen: Sent feedback message to " + player.getName());



    



        



    



                int newLevel = newTotalPoints / 5;



    



                if (newLevel > oldLevel) {



    



                    gamePlayer.setCompassLevel(newLevel);



    



                    player.sendMessage(ChatColor.AQUA + "[나침반] " + ChatColor.GREEN + "레벨 업! 나침반이 강화되었습니다! [레벨 " + newLevel + "]");



    



        //            plugin.getLogger().info("handleCrateOpen: Compass leveled up for " + player.getName() + " to level " + newLevel);



    



                }



    



        



    



                // Update the compass item's lore



    



                itemManager.updateCompassLore(player);



    



        //        plugin.getLogger().info("handleCrateOpen: updateCompassLore called for " + player.getName());



    



            }



    private void populateChest(Inventory inventory, CrateTier tier) {

        inventory.clear();



        // Tier is now determined before this method is called



        // Pre-calculate weighted items list

        List<CustomGameItem> weightedItems = new ArrayList<>();

        int totalWeight = 0;

        for (CustomGameItem item : GameItemRegistry.getAllItems().values()) {

            if (item.getSupplyWeight() > 0) {

                weightedItems.add(item);

                totalWeight += item.getSupplyWeight();

            }

        }

        // Also add vanilla items to the loot table

        Map<ItemStack, Integer> vanillaWeightedItems = new HashMap<>();

        vanillaWeightedItems.put(new ItemStack(Material.GOLDEN_APPLE), 1); // Example weight

        vanillaWeightedItems.put(new ItemStack(Material.ARROW, 16), 12); // Example weight for arrows
        vanillaWeightedItems.put(new ItemStack(Material.BOW, 1), 3);
        vanillaWeightedItems.put(new ItemStack(Material.BREAD, 2), 10);
        vanillaWeightedItems.put(new ItemStack(Material.SPECTRAL_ARROW, 2), 4);



        for (Integer weight : vanillaWeightedItems.values()) {

            totalWeight += weight;

        }





        // Iterate through slots and try to populate

        for (int i = 0; i < inventory.getSize(); i++) {

            if (random.nextDouble() < tier.getSlotFillChance()) {

                // If successful, select an item based on weight

                ItemStack itemToPlace = selectWeightedRandomItem(weightedItems, vanillaWeightedItems, totalWeight);

                if (itemToPlace != null) {

                    inventory.setItem(i, itemToPlace);

                }

            }

        }

    }



    private ItemStack selectWeightedRandomItem(List<CustomGameItem> customItems, Map<ItemStack, Integer> vanillaItems, int totalWeight) {

        if (totalWeight <= 0) return null;



        int randomWeight = random.nextInt(totalWeight);



        // Check custom items first

        for (CustomGameItem customItem : customItems) {

            randomWeight -= customItem.getSupplyWeight();

            if (randomWeight < 0) {

                return itemManager.createItem(customItem.getId(), 1);

            }

        }



        // Check vanilla items

        for (Map.Entry<ItemStack, Integer> entry : vanillaItems.entrySet()) {

            randomWeight -= entry.getValue();

            if (randomWeight < 0) {

                return entry.getKey().clone();

            }

        }



        return null; // Should not happen if totalWeight > 0

    }





    public void onCrateClosed(Location loc) {

        if (activeCrates.containsKey(loc)) {

            activeCrates.remove(loc);

            loc.getBlock().setType(Material.AIR);

        }

    }



                public void clearAllCrates() {



        



        //            plugin.getLogger().info("clearAllCrates called. Clearing " + activeCrates.size() + " active crates.");



        



        



        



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



                return findClosestCrate(playerLocation, data -> true); // Find any tier



            }



        



            public Location findClosestActiveCrateLocation(Location playerLocation, CrateTier tier) {



                return findClosestCrate(playerLocation, data -> data.tier == tier); // Find specific tier



            }



        



            private Location findClosestCrate(Location playerLocation, java.util.function.Predicate<CrateData> predicate) {



                if (activeCrates.isEmpty()) {



                    return null;



                }



        



                Location closestCrate = null;



                double minDistance = Double.MAX_VALUE;



        



                for (Map.Entry<Location, CrateData> entry : activeCrates.entrySet()) {



                    Location crateLocation = entry.getKey();



                    CrateData crateData = entry.getValue();



        



                    // Check if the crate matches the predicate (e.g., is of the correct tier)



                    if (!predicate.test(crateData)) {



                        continue;



                    }



        



                    if (!crateLocation.getWorld().equals(playerLocation.getWorld())) {



                        continue; // Only consider crates in the same world



                    }



        



                    double distance = playerLocation.distanceSquared(crateLocation); // distanceSquared is faster



                    if (distance < minDistance) {



                        minDistance = distance;



                        closestCrate = crateLocation;



                    }



                }



                return closestCrate;



            }



    }
