package dev.o8o1o5.catchTheTail.application.item;

import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import dev.o8o1o5.myTextures.api.MyTexturesAPI;
import dev.o8o1o5.myTextures.api.TexturesModule;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import dev.o8o1o5.catchTheTail.CatchTheTail; // Add import for CatchTheTail

public class ItemManager extends TexturesModule {

    private final CatchTheTail plugin; // Add plugin field
    private PlayerManager playerManager;

    public ItemManager(CatchTheTail plugin) { // Modify constructor
        super("CatchTheTail");
        this.plugin = plugin;
    }

    @Override
    public void onRegister() {
        // This is called after all managers are initialized
        this.playerManager = plugin.getPlayerManager();

        // Iterate through the registry and register all custom items
        GameItemRegistry.getAllItems().values().forEach(customItem -> {
            register(customItem.toTexturesItemBuilder());
        });
    }

    public void updateCompassLore(Player player) {
        if (playerManager == null) {
            this.playerManager = plugin.getPlayerManager();
        }
        GamePlayer gamePlayer = playerManager.getGamePlayer(player.getUniqueId());
        if (gamePlayer == null) {
            return;
        }

        ItemStack compassRef = createItem(ItemConstants.COMPASS_OF_HATRED_ID, 1);
        if (compassRef == null) return;

        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && ItemConstants.COMPASS_OF_HATRED_ID.equals(getItemId(item))) {
                ItemMeta meta = item.getItemMeta();
                if (meta == null) continue;

                List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();

                // Remove the old level line
                lore.removeIf(line -> line.startsWith("§7레벨:"));

                // Add the new level line
                int level = gamePlayer.getCompassLevel();
                int pointsInLevel = gamePlayer.getCompassPoints() % 5;
                lore.add("§7레벨: §bLv." + level + " [" + pointsInLevel + "/5]");

                meta.setLore(lore);
                item.setItemMeta(meta);
            }
        }
    }

    public ItemStack createItem(String id, int amount) {
        // Retrieve CustomGameItem definition
        CustomGameItem customItem = GameItemRegistry.getItem(id);
        if (customItem == null) {
            plugin.getLogger().warning("Attempted to create unknown item ID: " + id); // plugin is accessible from TexturesModule
            return null;
        }

        ItemStack item = MyTexturesAPI.createItem(id); // MyTexturesAPI still uses the ID
        if (item == null) {
            plugin.getLogger().warning("MyTexturesAPI failed to create item with ID: " + id);
            return null;
        }

        item.setAmount(amount);

        return item;
    }

    // Update this to reflect the new ItemConstants
    public String getItemId(ItemStack item) {
        if (item == null) {
            return null;
        }
        return MyTexturesAPI.getItemId(item);
    }
}

