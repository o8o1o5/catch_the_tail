package dev.o8o1o5.catchTheTail.application.item;

import dev.o8o1o5.myTextures.api.MyTexturesAPI;
import dev.o8o1o5.myTextures.api.TexturesModule;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.stream.Collectors;

import dev.o8o1o5.catchTheTail.CatchTheTail; // Add import for CatchTheTail

public class ItemManager extends TexturesModule {

    private final CatchTheTail plugin; // Add plugin field

    public ItemManager(CatchTheTail plugin) { // Modify constructor
        super("CatchTheTail");
        this.plugin = plugin;
    }

    @Override
    public void onRegister() {
        // Iterate through the registry and register all custom items
        GameItemRegistry.getAllItems().values().forEach(customItem -> {
            register(customItem.toTexturesItemBuilder());
        });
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
    public List<String> getAllItemIds() {
        return GameItemRegistry.getAllItems().keySet().stream().collect(Collectors.toList());
    }
}
