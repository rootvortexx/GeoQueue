package me.aaravroy.geoQueue;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class GeoQueueGUI {
    private final GeoQueue plugin;
    private final QueueManager queueManager;

    public GeoQueueGUI(GeoQueue plugin, QueueManager queueManager) {
        this.plugin = plugin;
        this.queueManager = queueManager;
    }

    public void open(Player player) {
        player.openInventory(getGUI(player));
    }

    public Inventory getGUI(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text("§8RTP Queue"));

        inv.setItem(11, createItem(Material.GRASS_BLOCK, "§aPlains", queueManager.getQueueSize("plains")));
        inv.setItem(13, createItem(Material.SAND, "§eDesert", queueManager.getQueueSize("desert")));
        inv.setItem(15, createItem(Material.RED_SANDSTONE, "§cBadlands", queueManager.getQueueSize("badlands")));

        return inv;
    }

    private ItemStack createItem(Material material, String name, int queueSize) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(name));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("§7In Queue: §f" + queueSize));
            lore.add(Component.text("§eClick to join!"));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    public void handleClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player player)) return;
        if (e.getCurrentItem() == null) return;

        e.setCancelled(true);
        String world = switch (e.getSlot()) {
            case 11 -> "plains";
            case 13 -> "desert";
            case 15 -> "badlands";
            default -> null;
        };

        if (world != null) {
            queueManager.joinQueue(player, world);
            player.closeInventory();
        }
    }

    public void updateAllViewers() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTitle().equals("§8RTP Queue")) {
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
