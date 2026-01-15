package dev.o8o1o5.catchTheTail.application.item;

import dev.o8o1o5.myTextures.api.TexturesItemBuilder;
import org.bukkit.Material;
import org.bukkit.inventory.ItemRarity;

import java.util.List;
import java.util.Collections;
import java.util.Set;
import java.util.HashSet; // Needed for default constructor

public class CustomGameItem {
    private final String id;
    private final Material material;
    private final String name;
    private final List<String> lore;
    private final ItemRarity rarity;
    private final Set<ItemCategory> categories;
    private final boolean hasCooldown;
    private final long cooldownDurationSeconds;
    private final boolean isDisposable;
    private final int supplyWeight; // Added supply weight

    // Main constructor with all fields
    public CustomGameItem(String id, Material material, String name, List<String> lore, ItemRarity rarity,
                          Set<ItemCategory> categories, boolean hasCooldown, long cooldownDurationSeconds, boolean isDisposable, int supplyWeight) {
        this.id = id;
        this.material = material;
        this.name = name;
        this.lore = Collections.unmodifiableList(lore);
        this.rarity = rarity;
        this.categories = Collections.unmodifiableSet(new HashSet<>(categories)); // Defensive copy
        this.hasCooldown = hasCooldown;
        this.cooldownDurationSeconds = cooldownDurationSeconds;
        this.isDisposable = isDisposable;
        this.supplyWeight = supplyWeight;
    }

    // Overloaded constructor for backward compatibility, defaulting supplyWeight to 0
    public CustomGameItem(String id, Material material, String name, List<String> lore, ItemRarity rarity,
                          Set<ItemCategory> categories, boolean hasCooldown, long cooldownDurationSeconds, boolean isDisposable) {
        this(id, material, name, lore, rarity, categories, hasCooldown, cooldownDurationSeconds, isDisposable, 0);
    }

    // Overloaded constructor for items without specific rarity, uses COMMON and defaults supplyWeight to 0
    public CustomGameItem(String id, Material material, String name, List<String> lore,
                          Set<ItemCategory> categories, boolean hasCooldown, long cooldownDurationSeconds, boolean isDisposable) {
        this(id, material, name, lore, ItemRarity.COMMON, categories, hasCooldown, cooldownDurationSeconds, isDisposable, 0);
    }

    // Minimal constructor, defaults rarity, cooldown, disposable, and supplyWeight
    public CustomGameItem(String id, Material material, String name, List<String> lore, Set<ItemCategory> categories) {
        this(id, material, name, lore, ItemRarity.COMMON, categories, false, 0, false, 0);
    }


    public String getId() { return id; }
    public Material getMaterial() { return material; }
    public String getName() { return name; }
    public List<String> getLore() { return lore; }
    public ItemRarity getRarity() { return rarity; }
    public Set<ItemCategory> getCategories() { return categories; }
    public boolean hasCooldown() { return hasCooldown; }
    public long getCooldownDurationSeconds() { return cooldownDurationSeconds; }
    public boolean isDisposable() { return isDisposable; }
    public int getSupplyWeight() { return supplyWeight; } // Getter for supply weight

    // Helper to build TexturesItemBuilder
    public TexturesItemBuilder toTexturesItemBuilder() {
        TexturesItemBuilder builder = new TexturesItemBuilder(id)
                .material(material)
                .name(name);
        if (lore != null && !lore.isEmpty()) {
            lore.forEach(builder::addLore);
        }
        if (rarity != null) {
            builder.rarity(rarity);
        }
        return builder;
    }
}
