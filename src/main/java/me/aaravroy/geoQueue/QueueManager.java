package me.aaravroy.geoQueue;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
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
        queues.putIfAbsent(world, new ArrayList<>());
        List<UUID> queue = queues.get(world);

        if (!queue.contains(player.getUniqueId())) {
            queue.add(player.getUniqueId());

            // Start repeating action bar message while waiting
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (queue.contains(player.getUniqueId())) {
                        player.sendActionBar(Component.text("§aYou are in the RTP queue for §e" + world));
                    } else {
                        this.cancel();
                    }
                }
            }.runTaskTimer(plugin, 0L, 10L); // every 0.5 seconds

            // Check if at least 2 players are in queue
            if (queue.size() >= 2) {
                UUID uuid1 = queue.remove(0);
                UUID uuid2 = queue.remove(0);

                Player player1 = Bukkit.getPlayer(uuid1);
                Player player2 = Bukkit.getPlayer(uuid2);

                if (player1 != null && player2 != null) {
                    String colorCode = getBiomeColorCode(world);

                    player1.sendActionBar(Component.text("You were paired with " + colorCode + player2.getName()));
                    player2.sendActionBar(Component.text("You were paired with " + colorCode + player1.getName()));

                    startCountdown(player1, player2, world);
                }
            }
        }
    }

    private void startCountdown(Player p1, Player p2, String world) {
        new BukkitRunnable() {
            int count = 5;

            @Override
            public void run() {
                if (count <= 0) {
                    teleportPlayersTogether(p1, p2, world);
                    this.cancel();
                    return;
                }

                p1.sendActionBar(Component.text("§eTeleporting in §f" + count + "..."));
                p2.sendActionBar(Component.text("§eTeleporting in §f" + count + "..."));
                count--;
            }
        }.runTaskTimer(plugin, 0L, 20L); // every 1 second
    }

    private String getBiomeColorCode(String world) {
        return switch (world.toLowerCase()) {
            case "plains" -> "§a";   // green
            case "desert" -> "§e";   // yellow
            case "badlands" -> "§c"; // red
            default -> "§7";          // gray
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

    private void teleportPlayersTogether(Player p1, Player p2, String worldName) {
        World world = Bukkit.getWorld(worldName);
        if (world == null) return;

        int x = random.nextInt(500) - 250;
        int z = random.nextInt(500) - 250;
        int y = world.getHighestBlockYAt(x, z) + 1;
        Location center = new Location(world, x + 0.5, y, z + 0.5);

        double gap = 2.5;
        Location loc1 = center.clone().add(-gap / 2.0, 0, 0);
        Location loc2 = center.clone().add(gap / 2.0, 0, 0);

        loc1.setDirection(loc2.toVector().subtract(loc1.toVector()).normalize());
        loc2.setDirection(loc1.toVector().subtract(loc2.toVector()).normalize());

        p1.teleport(loc1);
        p2.teleport(loc2);

        p1.showTitle(Title.title(Component.text("§aTeleported!"), Component.text("§7To " + worldName)));
        p2.showTitle(Title.title(Component.text("§aTeleported!"), Component.text("§7To " + worldName)));
        p1.playSound(loc1, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
        p2.playSound(loc2, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
    }
}
