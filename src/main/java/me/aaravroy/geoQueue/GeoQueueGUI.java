package me.aaravroy.geoQueue;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class GeoQueueGUI {
    private final GeoQueue plugin;
    private final QueueManager queueManager;
    private final Map<UUID, Long> lastClickMap = new HashMap<>();

    private static final Component GUI_TITLE = Component.text("§8RTP Queue");

    public GeoQueueGUI(GeoQueue plugin, QueueManager queueManager) {
        this.plugin = plugin;
        this.queueManager = queueManager;
    }

    public void open(Player player) {
        player.openInventory(getGUI(player));
    }

    public Inventory getGUI(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text("§8RTP Queue"));

        inv.setItem(11, createItem(player, Material.GRASS_BLOCK, "§aPlains", "plains"));
        inv.setItem(13, createItem(player, Material.SAND, "§eDesert", "desert"));
        inv.setItem(15, createItem(player, Material.RED_SANDSTONE, "§cBadlands", "badlands"));

        return inv;
    }

    private ItemStack createItem(Player player, Material material, String name, String biome) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(name));

            List<Component> lore = new ArrayList<>();
            int queueSize = queueManager.getQueueSize(biome);

            lore.add(Component.text("§7Players in queue: §f" + queueSize));
            lore.add(Component.text("§8────────────"));

            if (!queueManager.isInQueue(player)) {
                lore.add(Component.text("§eClick to join this queue!"));
            } else {
                String currentBiome = queueManager.getPlayerBiome(player);
                if (biome.equalsIgnoreCase(currentBiome)) {
                    lore.add(Component.text("§aYou are already in this queue!"));
                } else {
                    lore.add(Component.text("§eDouble-click to switch from"));
                    lore.add(Component.text("§7→ §f" + currentBiome + " §7to §f" + biome));
                }
            }

            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    public void handleClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player player)) return;
        if (e.getCurrentItem() == null) return;
        if (!e.getView().title().equals(GUI_TITLE)) return;

        e.setCancelled(true);

        String biome = switch (e.getSlot()) {
            case 11 -> "plains";
            case 13 -> "desert";
            case 15 -> "badlands";
            default -> null;
        };

        if (biome == null) return;

        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        long lastClick = lastClickMap.getOrDefault(uuid, 0L);
        lastClickMap.put(uuid, now);

        boolean doubleClick = now - lastClick < 400;

        // --- CASE 1: Player not in queue (single click joins) ---
        if (!queueManager.isInQueue(player)) {
            queueManager.joinQueue(player, biome);
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
            player.sendMessage(Component.text("§aYou joined the §e" + biome + " §aqueue!"));
            player.closeInventory();
            return;
        }

        // --- CASE 2: Player already in queue (double-click to switch) ---
        if (doubleClick) {
            queueManager.leaveQueue(player);
            queueManager.joinQueue(player, biome);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            player.sendMessage(Component.text("§aYou switched to the §e" + biome + " §aqueue!"));
            player.closeInventory();
        } else {
            player.sendActionBar(Component.text("§7(Double-click to switch to " + biome + " queue)"));
        }
    }


    public void updateAllViewers() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().title().equals(GUI_TITLE)) {
                Inventory top = p.getOpenInventory().getTopInventory();
                top.setContents(getGUI(p).getContents());
            }
        }
    }

    // Static helper to open GUI from command
    public static void openQueueGUI(Player player, QueueManager queueManager) {
        new GeoQueueGUI(GeoQueue.getInstance(), queueManager).open(player);
    }
}
