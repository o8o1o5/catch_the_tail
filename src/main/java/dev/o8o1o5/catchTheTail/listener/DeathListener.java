package dev.o8o1o5.catchTheTail.listener;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class DeathListener implements Listener {

    private final CatchTheTail plugin;

    public DeathListener(CatchTheTail plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();

        // Check for "natural death" (not killed by another player)
        if (player.getKiller() == null) {
            List<ItemStack> drops = event.getDrops();
            List<ItemStack> itemsToDrop = new ArrayList<>();

            for (ItemStack item : drops) {
                if (item == null || item.getType() == Material.AIR) {
                    continue;
                }
                String typeName = item.getType().name();
                if (typeName.endsWith("_SWORD") ||
                    typeName.endsWith("_AXE") ||
                    typeName.endsWith("_HELMET") ||
                    typeName.endsWith("_CHESTPLATE") ||
                    typeName.endsWith("_LEGGINGS") ||
                    typeName.endsWith("_BOOTS") ||
                    typeName.equals("SHIELD")) {
                    itemsToDrop.add(item);
                }
            }

            // Clear original drops and add back only the specified items
            drops.clear();
            drops.addAll(itemsToDrop);
        }
    }
}
