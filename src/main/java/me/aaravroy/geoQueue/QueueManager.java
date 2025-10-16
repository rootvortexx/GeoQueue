package me.aaravroy.geoQueue;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class QueueManager {
    private final Map<String, List<UUID>> queues = new HashMap<>();
    private final Plugin plugin;
    private final Random random = new Random();

    public QueueManager(Plugin plugin) {
        this.plugin = plugin;
    }

    public void joinQueue(Player player, String world) {
        if (isInQueue(player)) {
            player.sendMessage(Component.text("§cYou are already in a queue! Leave first with §e/rtpqueue leave"));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        queues.putIfAbsent(world, new ArrayList<>());
        List<UUID> queue = queues.get(world);
        queue.add(player.getUniqueId());

        // Action bar while waiting
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (queue.contains(player.getUniqueId())) {
                player.sendActionBar(Component.text("§aYou are in the RTP queue for §e" + world));
            }
        }, 0L, 10L);

        // Pair players when 2+ in queue
        if (queue.size() >= 2) {
            UUID uuid1 = queue.remove(0);
            UUID uuid2 = queue.remove(0);

            Player p1 = Bukkit.getPlayer(uuid1);
            Player p2 = Bukkit.getPlayer(uuid2);

            if (p1 != null && p2 != null) {
                String colorCode = getBiomeColorCode(world);
                p1.sendActionBar(Component.text("You were paired with " + colorCode + p2.getName()));
                p2.sendActionBar(Component.text("You were paired with " + colorCode + p1.getName()));
                startCountdown(p1, p2, world);
            }
        }
    }

    private void startCountdown(Player p1, Player p2, String world) {
        new BukkitRunnable() {
            int count = 5;
            @Override
            public void run() {
                if (count <= 0) {
                    teleportPlayersSafely(p1, p2, world);
                    cancel();
                    return;
                }
                p1.sendActionBar(Component.text("§eTeleporting in §f" + count + "..."));
                p2.sendActionBar(Component.text("§eTeleporting in §f" + count + "..."));
                count--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private String getBiomeColorCode(String world) {
        return switch (world.toLowerCase()) {
            case "plains" -> "§a";
            case "desert" -> "§e";
            case "badlands" -> "§c";
            default -> "§7";
        };
    }

    public boolean leaveQueue(Player player) {
        for (List<UUID> queue : queues.values()) {
            if (queue.remove(player.getUniqueId())) {
                player.sendActionBar(Component.text("§cYou left the RTP queue."));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
                return true;
            }
        }
        return false;
    }

    public boolean isInQueue(Player player) {
        return queues.values().stream().anyMatch(q -> q.contains(player.getUniqueId()));
    }

    public int getQueueSize(String world) {
        return queues.getOrDefault(world, Collections.emptyList()).size();
    }

    public String getPlayerBiome(Player player) {
        for (Map.Entry<String, List<UUID>> entry : queues.entrySet()) {
            if (entry.getValue().contains(player.getUniqueId())) return entry.getKey();
        }
        return null;
    }

    // --- SAFE TELEPORTATION ---
    private void teleportPlayersSafely(Player p1, Player p2, String worldName) {
        World world = Bukkit.getWorld(worldName);
        if (world == null) return;

        // Run async to reduce TPS impact
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            int attempts = 0;
            Location safeBase = null;

            while (attempts < 50 && safeBase == null) {
                attempts++;
                int x = random.nextInt(5000) - 2500;
                int z = random.nextInt(5000) - 2500;
                safeBase = findTopSafeLocation(world, x, z);
            }

            if (safeBase == null) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    p1.sendMessage(Component.text("§cFailed to find a safe RTP location."));
                    p2.sendMessage(Component.text("§cFailed to find a safe RTP location."));
                });
                return;
            }

            final Location finalSafeBase = safeBase;

            // Load chunk and teleport on main thread
            Bukkit.getScheduler().runTask(plugin, () -> {
                Chunk chunk = finalSafeBase.getChunk();
                if (!chunk.isLoaded()) chunk.load();

                double gap = 2.5;
                Location loc1 = finalSafeBase.clone().add(-gap / 2.0, 0, 0);
                Location loc2 = finalSafeBase.clone().add(gap / 2.0, 0, 0);

                if (!p1.isOnline() || !p2.isOnline()) return;

                p1.teleportAsync(loc1);
                p2.teleportAsync(loc2);

                p1.showTitle(Title.title(Component.text("§aTeleported!"), Component.text("§7To " + worldName)));
                p2.showTitle(Title.title(Component.text("§aTeleported!"), Component.text("§7To " + worldName)));

                p1.playSound(loc1, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
                p2.playSound(loc2, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);

                // Schedule chunk unload if unused
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (chunk.isLoaded() && !isPlayerNearby(chunk, 50)) {
                        chunk.unload(true);
                        plugin.getLogger().info("§7Unloaded unused RTP chunk at " + chunk.getX() + ", " + chunk.getZ());
                    }
                }, 20L * 30); // 30 seconds
            });
        });
    }

    private Location findTopSafeLocation(World world, int x, int z) {
        int highestY = world.getHighestBlockYAt(x, z);
        for (int y = highestY; y > 0; y--) {
            Location loc = new Location(world, x + 0.5, y, z + 0.5);
            if (isSafe(loc)) return loc.add(0, 1, 0); // teleport 1 block above surface
        }
        return null;
    }

    private boolean isSafe(Location loc) {
        if (loc == null) return false;
        Block block = loc.getBlock();
        if (!block.isPassable()) return false;

        Block below = loc.clone().subtract(0, 1, 0).getBlock();
        if (!below.getType().isSolid() || below.isLiquid()) return false;
        return switch (below.getType()) {
            case LAVA, MAGMA_BLOCK, CACTUS -> false;
            default -> true;
        };
    }

    private boolean isPlayerNearby(Chunk chunk, int radius) {
        int centerX = (chunk.getX() << 4) + 8;
        int centerZ = (chunk.getZ() << 4) + 8;

        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!p.getWorld().equals(chunk.getWorld())) continue;
            double dx = p.getLocation().getX() - centerX;
            double dz = p.getLocation().getZ() - centerZ;
            if (Math.sqrt(dx * dx + dz * dz) <= radius) return true;
        }
        return false;
    }
}
