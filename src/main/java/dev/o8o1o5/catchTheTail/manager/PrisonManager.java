package dev.o8o1o5.catchTheTail.manager;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class PrisonManager {
    private final CatchTheTail plugin;
    private final Map<UUID, Integer> prisoners = new HashMap<>();
    private final Map<UUID, GameMode> originalGameModes = new HashMap<>();
    private World prisonWorld;

    public PrisonManager(CatchTheTail plugin) {
        this.plugin = plugin;
        // 플러그인 시작 시 감옥 월드 준비
        ensurePrisonWorldExists();
    }

    public void addPrisoner(Player player, int seconds) {
        // 월드가 존재하는지 다시 한번 확인
        if (!ensurePrisonWorldExists()) {
            player.sendMessage("§c[오류] 감옥 월드를 생성하거나 불러올 수 없습니다. 서버 관리자에게 문의하세요.");
            plugin.getLogger().severe("Could not create or load the prison world.");
            return;
        }

        prisoners.put(player.getUniqueId(), seconds);
        originalGameModes.put(player.getUniqueId(), player.getGameMode()); // 현재 게임모드 저장

        player.setGameMode(GameMode.ADVENTURE); // 모험 모드로 변경
        player.teleport(prisonWorld.getSpawnLocation());
        player.sendMessage("§c규정에 따라 " + seconds + "초간 격리됩니다.");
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

        plugin.getLogger().info("Prison world not found. Creating a new one...");

        WorldCreator wc = new WorldCreator("prison");
        wc.environment(World.Environment.NORMAL); // 오버월드 기반으로 변경
        wc.generator(new ChunkGenerator() {
            @NotNull
            @Override
            public ChunkData generateChunkData(@NotNull World world, @NotNull Random random, int x, int z, @NotNull BiomeGrid biome) {
                ChunkData chunk = Bukkit.createChunkData(world);
                if (x == 0 && z == 0) { // 중앙 청크(0,0)에만 기반암 상자 생성
                    // 바닥 (y=60)
                    for (int i = 0; i < 16; i++) {
                        for (int j = 0; j < 16; j++) {
                            chunk.setBlock(i, 60, j, Material.BEDROCK);
                        }
                    }
                    // 4면의 벽 (y=61 to 65)
                    for (int y = 61; y <= 65; y++) {
                        for (int i = 0; i < 16; i++) {
                            chunk.setBlock(i, y, 0, Material.BEDROCK);  // -z 방향 벽
                            chunk.setBlock(i, y, 15, Material.BEDROCK); // +z 방향 벽
                            chunk.setBlock(0, y, i, Material.BEDROCK);  // -x 방향 벽
                            chunk.setBlock(15, y, i, Material.BEDROCK); // +x 방향 벽
                        }
                    }
                    // 천장 (y=66)
                    for (int i = 0; i < 16; i++) {
                        for (int j = 0; j < 16; j++) {
                            chunk.setBlock(i, 66, j, Material.BEDROCK);
                        }
                    }
                }
                return chunk;
            }

            @Override public boolean shouldGenerateNoise() { return false; }
            @Override public boolean shouldGenerateSurface() { return false; }
            @Override public boolean shouldGenerateBedrock() { return false; }
            @Override public boolean shouldGenerateCaves() { return false; }
            @Override public boolean shouldGenerateDecorations() { return false; }
            @Override public boolean shouldGenerateMobs() { return false; }
            @Override public boolean shouldGenerateStructures() { return false; }
        });

        this.prisonWorld = wc.createWorld();

        if (this.prisonWorld != null) {
            this.prisonWorld.setSpawnLocation(8, 61, 8); // 상자 안쪽으로 스폰 위치 변경
            plugin.getLogger().info("Prison world created successfully.");
            return true;
        } else {
            return false;
        }
    }

    public void tick() {
        if (prisoners.isEmpty()) return;

        Iterator<Map.Entry<UUID, Integer>> it = prisoners.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> entry = it.next();
            UUID uuid = entry.getKey();
            int timeLeft = entry.getValue() - 1;

            Player player = Bukkit.getPlayer(uuid);
            // 플레이어가 오프라인이면 목록에서 제거
            if (player == null || !player.isOnline()) {
                it.remove();
                originalGameModes.remove(uuid);
                continue;
            }

            if (timeLeft <= 0) {
                it.remove();
                releasePlayer(player);
            } else {
                entry.setValue(timeLeft);
                player.sendActionBar("§c격리 해제까지: " + timeLeft + "초");
            }
        }
    }

    private void releasePlayer(Player player) {
        Location safeLoc = plugin.getGameManager().getRandomSafeLocation();
        if (safeLoc == null) {
            safeLoc = Bukkit.getWorlds().get(0).getSpawnLocation(); // 랜덤 위치 못찾으면 기본 월드 스폰으로
            player.sendMessage("§c안전한 위치를 찾지 못해 기본 스폰으로 이동합니다.");
        }

        player.setGameMode(GameMode.SURVIVAL);

        player.teleport(safeLoc);
        player.sendMessage("§a격리가 해제되어 전장으로 복귀합니다!");
    }
}
