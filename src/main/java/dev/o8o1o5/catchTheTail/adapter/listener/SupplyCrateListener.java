package dev.o8o1o5.catchTheTail.adapter.listener;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.game.GameManager;
import org.bukkit.Location;
import org.bukkit.block.Chest;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;

public class SupplyCrateListener implements Listener {

    private final CatchTheTail plugin;

    public SupplyCrateListener(CatchTheTail plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        GameManager gameManager = plugin.getGameManager();
        if (!gameManager.isGameInProgress()) {
            return;
        }

        Inventory inv = event.getInventory();
        if (inv.getHolder() instanceof Chest) {
            Chest chest = (Chest) inv.getHolder();
            Location loc = chest.getLocation();

            // Check if this is a tracked supply crate
            if (gameManager.isSupplyCrate(loc)) {
                // Check if the inventory is empty
                if (inv.isEmpty()) {
                    gameManager.removeSupplyCrateStructure(loc);
                    event.getPlayer().sendMessage("§b[보급] §f보급 상자가 비어있어, 구조물이 해체됩니다.");
                }
            }
        }
    }
}
