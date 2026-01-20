package dev.o8o1o5.catchTheTail.domain.player;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;

import java.util.UUID;

public class GamePlayer {
    private final UUID playerUuid;
    private Player bukkitPlayer; // Can be null if player is offline
    private PlayerRole role;

    // GameManager related states
    private boolean isJudged;
    private boolean hasPactOfLife;

    // ItemListener related cooldowns
    private long compassCooldownEnd; // Timestamp when compass cooldown ends
    private long lanceCooldownEnd;   // Timestamp when lance cooldown ends

    // ProximityWarningTask related cooldowns
    private long proximityWarningCooldownEnd; // Timestamp when proximity warning cooldown ends

    // Compass Growth System
    private int compassPoints;
    private int compassLevel;

    // Compass Enhancement Modules
    private int compassCooldownReductionAmount;
    private boolean hasCompassStealthModule;
    private boolean hasCompassGlowingModule;

    // Crate Tracking
    private CrateTrackingMode crateTrackingMode;

    public GamePlayer(UUID playerUuid, Player bukkitPlayer) {
        this.playerUuid = playerUuid;
        this.bukkitPlayer = bukkitPlayer;
        this.role = PlayerRole.LOBBY; // Default role
        this.isJudged = false;
        this.hasPactOfLife = false;
        this.compassCooldownEnd = 0;
        this.lanceCooldownEnd = 0;
        this.proximityWarningCooldownEnd = 0;
        this.compassPoints = 0; // Initialize points
        this.compassLevel = 0;  // Initialize level
        this.compassCooldownReductionAmount = 0; // Initialize module states
        this.hasCompassStealthModule = false;
        this.hasCompassGlowingModule = false;
        this.crateTrackingMode = CrateTrackingMode.NEAREST_ALL; // Default tracking mode
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }


    public Player getBukkitPlayer() {
        // Always try to get the current Player instance, as it might change on re-login
        if (this.bukkitPlayer == null || !this.bukkitPlayer.isOnline()) {
            this.bukkitPlayer = Bukkit.getPlayer(playerUuid);
        }
        return bukkitPlayer;
    }

    public boolean isOnline() {
        return getBukkitPlayer() != null && getBukkitPlayer().isOnline();
    }

    public PlayerRole getRole() {
        return role;
    }

    public void setRole(PlayerRole role) {
        this.role = role;
    }

    public boolean isJudged() {
        return isJudged;
    }

    public void setJudged(boolean judged) {
        isJudged = judged;
    }

    public boolean hasPactOfLife() {
        return hasPactOfLife;
    }

    public void setHasPactOfLife(boolean hasPactOfLife) {
        this.hasPactOfLife = hasPactOfLife;
    }

    public long getCompassCooldownEnd() {
        return compassCooldownEnd;
    }

    public void setCompassCooldownEnd(long compassCooldownEnd) {
        this.compassCooldownEnd = compassCooldownEnd;
    }

    public long getLanceCooldownEnd() {
        return lanceCooldownEnd;
    }

    public void setLanceCooldownEnd(long lanceCooldownEnd) {
        this.lanceCooldownEnd = lanceCooldownEnd;
    }

    public long getProximityWarningCooldownEnd() {
        return proximityWarningCooldownEnd;
    }

    public void setProximityWarningCooldownEnd(long proximityWarningCooldownEnd) {
        this.proximityWarningCooldownEnd = proximityWarningCooldownEnd;
    }

    public int getCompassPoints() {
        return compassPoints;
    }

    public void setCompassPoints(int compassPoints) {
        this.compassPoints = compassPoints;
    }

    public int getCompassLevel() {
        return compassLevel;
    }

    public void setCompassLevel(int compassLevel) {
        this.compassLevel = compassLevel;
    }

    public int getCompassCooldownReductionAmount() {
        return compassCooldownReductionAmount;
    }

    public void setCompassCooldownReductionAmount(int compassCooldownReductionAmount) {
        this.compassCooldownReductionAmount = compassCooldownReductionAmount;
    }

    public boolean hasCompassStealthModule() {
        return hasCompassStealthModule;
    }

    public void setHasCompassStealthModule(boolean hasCompassStealthModule) {
        this.hasCompassStealthModule = hasCompassStealthModule;
    }

    public boolean hasCompassGlowingModule() {
        return hasCompassGlowingModule;
    }

    public void setHasCompassGlowingModule(boolean hasCompassGlowingModule) {
        this.hasCompassGlowingModule = hasCompassGlowingModule;
    }

    public CrateTrackingMode getCrateTrackingMode() {
        return crateTrackingMode;
    }

    public void setCrateTrackingMode(CrateTrackingMode crateTrackingMode) {
        this.crateTrackingMode = crateTrackingMode;
    }

    // Helper methods for safe interaction
    public void sendMessage(String message) {
        if (isOnline()) {
            getBukkitPlayer().sendMessage(message);
        }
    }

    public void applyPotionEffect(PotionEffect effect) {
        if (isOnline()) {
            getBukkitPlayer().addPotionEffect(effect);
        }
    }

    public void teleport(Location location) {
        if (isOnline()) {
            getBukkitPlayer().teleport(location);
        }
    }

    public void setGameMode(GameMode gameMode) {
        if (isOnline()) {
            getBukkitPlayer().setGameMode(gameMode);
        }
    }

    public void setHealth(double health) {
        if (isOnline()) {
            getBukkitPlayer().setHealth(health);
        }
    }

    public void setFoodLevel(int foodLevel) {
        if (isOnline()) {
            getBukkitPlayer().setFoodLevel(foodLevel);
        }
    }

    public void giveItem(org.bukkit.inventory.ItemStack itemStack) {
        if (isOnline()) {
            getBukkitPlayer().getInventory().addItem(itemStack);
        }
    }

    /**
     * Updates the internal Bukkit Player reference.
     * This is useful when a player logs back in and their Player object might have changed.
     * @param newBukkitPlayer The new Player object.
     */
    public void updateBukkitPlayerReference(Player newBukkitPlayer) {
        if (newBukkitPlayer != null && newBukkitPlayer.getUniqueId().equals(this.playerUuid)) {
            this.bukkitPlayer = newBukkitPlayer;
        }
    }
}
