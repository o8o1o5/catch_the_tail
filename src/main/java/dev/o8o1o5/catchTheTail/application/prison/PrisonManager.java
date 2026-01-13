package dev.o8o1o5.catchTheTail.application.prison;

import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import org.bukkit.*;
import org.bukkit.generator.ChunkGenerator;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

public class PrisonManager {
    private final PlayerManager playerManager;
    private World prisonWorld;

    public PrisonManager(PlayerManager playerManager) {
        this.playerManager = playerManager;
        // 플러그인 시작 시 감옥 월드 준비
        ensurePrisonWorldExists();
    }

    public void addPrisoner(UUID playerUuid, int seconds) {
        GamePlayer gamePlayer = playerManager.getGamePlayer(playerUuid);
        if (gamePlayer == null) {
            Bukkit.getLogger().warning("addPrisoner: GamePlayer not found for UUID: " + playerUuid);
            return;
        }

        // 월드가 존재하는지 다시 한번 확인
        if (!ensurePrisonWorldExists()) {
            gamePlayer.sendMessage("§c[오류] 감옥 월드를 생성하거나 불러올 수 없습니다. 서버 관리자에게 문의하세요.");
            Bukkit.getLogger().severe("Could not create or load the prison world.");
            return;
        }

        gamePlayer.setInPrison(true);
        gamePlayer.setPrisonEndTime(System.currentTimeMillis() + (long)seconds * 1000);
        
        if (gamePlayer.isOnline()) {
            gamePlayer.setOriginalGameMode(gamePlayer.getBukkitPlayer().getGameMode());
            gamePlayer.setGameMode(GameMode.ADVENTURE);
            gamePlayer.teleport(prisonWorld.getSpawnLocation());
            gamePlayer.sendMessage("§c규정에 따라 " + seconds + "초간 격리됩니다.");
        } else {
            Bukkit.getLogger().info("Player " + gamePlayer.getPlayerUuid() + " is offline, marking as in prison but skipping teleport/message.");
        }
    }

    private boolean ensurePrisonWorldExists() {
        if (this.prisonWorld != null) {
            return true;
        }

        World world = Bukkit.getWorld("prison");
        if (world != null) {
            this.prisonWorld = world;
            return true;
        }

        Bukkit.getLogger().info("Prison world not found. Creating a new one...");

        WorldCreator wc = new WorldCreator("prison");
        wc.environment(World.Environment.NORMAL);
        wc.generator(new ChunkGenerator() {
            @NotNull
            @Override
            public ChunkData generateChunkData(@NotNull World world, @NotNull Random random, int x, int z, @NotNull BiomeGrid biome) {
                ChunkData chunk = Bukkit.createChunkData(world);
                if (x == 0 && z == 0) {
                    for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) chunk.setBlock(i, 60, j, Material.BEDROCK);
                    for (int y = 61; y <= 65; y++) {
                        for (int i = 0; i < 16; i++) {
                            chunk.setBlock(i, y, 0, Material.BEDROCK);
                            chunk.setBlock(i, y, 15, Material.BEDROCK);
                            chunk.setBlock(0, y, i, Material.BEDROCK);
                            chunk.setBlock(15, y, i, Material.BEDROCK);
                        }
                    }
                    for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) chunk.setBlock(i, 66, j, Material.BEDROCK);
                }
                return chunk;
            }
            // Override other methods to return false
        });

        this.prisonWorld = wc.createWorld();

        if (this.prisonWorld != null) {
            this.prisonWorld.setSpawnLocation(8, 61, 8);
            Bukkit.getLogger().info("Prison world created successfully.");
            return true;
        } else {
            return false;
        }
    }

    public List<UUID> tick() {
        List<UUID> playersToRelease = new ArrayList<>();
        playerManager.getAllGamePlayers().forEach(gamePlayer -> {
            if (gamePlayer.isInPrison()) {
                long timeLeftSeconds = (gamePlayer.getPrisonEndTime() - System.currentTimeMillis()) / 1000;

                if (timeLeftSeconds <= 0) {
                    playersToRelease.add(gamePlayer.getPlayerUuid());
                } else {
                    if (gamePlayer.isOnline()) {
                        gamePlayer.getBukkitPlayer().sendActionBar("§c격리 해제까지: " + timeLeftSeconds + "초");
                    }
                }
            }
        });
        return playersToRelease;
    }

    public void releasePrisoner(GamePlayer gamePlayer, Location destination) {
        if (!gamePlayer.isOnline()) {
            Bukkit.getLogger().info("ReleasePrisoner: Player " + gamePlayer.getPlayerUuid() + " is offline. Marking as released.");
        } else {
            gamePlayer.setGameMode(gamePlayer.getOriginalGameMode());
            gamePlayer.teleport(destination);
            gamePlayer.sendMessage("§a격리가 해제되어 전장으로 복귀합니다!");
        }
        
        gamePlayer.setInPrison(false);
        gamePlayer.setPrisonEndTime(0);
    }

    public boolean isPrisoner(UUID playerUuid) {
        GamePlayer gamePlayer = playerManager.getGamePlayer(playerUuid);
        return gamePlayer != null && gamePlayer.isInPrison();
    }
}
