package dev.o8o1o5.catchTheTail.adapter.listener;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.game.GameManager;
import dev.o8o1o5.catchTheTail.application.game.SupplyCrateManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class SupplyCrateListener implements Listener {

    private final CatchTheTail plugin;

    public SupplyCrateListener(CatchTheTail plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent event) {
        GameManager gameManager = plugin.getGameManager();
        if (!gameManager.isGameInProgress() || !(event.getInventory().getHolder() instanceof Chest)) {
            return;
        }

        Player player = (Player) event.getPlayer();
        Location loc = ((Chest) event.getInventory().getHolder()).getLocation();
        SupplyCrateManager supplyCrateManager = gameManager.getActiveGameSession().getSupplyCrateManager();

        if (supplyCrateManager != null && supplyCrateManager.isSupplyCrate(loc)) {
            supplyCrateManager.handleCrateOpen(player, loc);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        GameManager gameManager = plugin.getGameManager();
        if (!gameManager.isGameInProgress() || !(event.getInventory().getHolder() instanceof Chest)) {
            return;
        }

        Location loc = ((Chest) event.getInventory().getHolder()).getLocation();
        SupplyCrateManager supplyCrateManager = gameManager.getActiveGameSession().getSupplyCrateManager();

        // Only handle chests that are actual supply crates
        if (supplyCrateManager == null || !supplyCrateManager.isSupplyCrate(loc)) {
            return;
        }

        // Check if the inventory is empty
        boolean isEmpty = true;
        for (ItemStack item : event.getInventory().getContents()) {
            if (item != null && item.getType() != Material.AIR) {
                isEmpty = false;
                break;
            }
        }

        if (isEmpty) {
            supplyCrateManager.onCrateClosed(loc);
        }
    }
}