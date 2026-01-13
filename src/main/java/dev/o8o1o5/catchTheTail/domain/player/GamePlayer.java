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

    // PrisonManager related states
    private boolean isInPrison;
    private long prisonEndTime; // Timestamp when prison ends
    private GameMode originalGameMode; // Add this field

    // ItemListener related cooldowns
    private long compassCooldownEnd; // Timestamp when compass cooldown ends
    private long lanceCooldownEnd;   // Timestamp when lance cooldown ends

    // ProximityWarningTask related cooldowns
    private long proximityWarningCooldownEnd; // Timestamp when proximity warning cooldown ends

    public GamePlayer(UUID playerUuid, Player bukkitPlayer) {
        this.playerUuid = playerUuid;
        this.bukkitPlayer = bukkitPlayer;
        this.role = PlayerRole.LOBBY; // Default role
        this.isJudged = false;
        this.hasPactOfLife = false;
        this.isInPrison = false;
        this.prisonEndTime = 0;
        this.compassCooldownEnd = 0;
        this.lanceCooldownEnd = 0;
        this.proximityWarningCooldownEnd = 0;
        this.originalGameMode = (bukkitPlayer != null) ? bukkitPlayer.getGameMode() : GameMode.SURVIVAL; // Initialize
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

    public boolean isInPrison() {
        return isInPrison;
    }

    public void setInPrison(boolean inPrison) {
        isInPrison = inPrison;
    }

    public long getPrisonEndTime() {
        return prisonEndTime;
    }

    public void setPrisonEndTime(long prisonEndTime) {
        this.prisonEndTime = prisonEndTime;
    }

    public GameMode getOriginalGameMode() {
        return originalGameMode;
    }

    public void setOriginalGameMode(GameMode originalGameMode) {
        this.originalGameMode = originalGameMode;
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
