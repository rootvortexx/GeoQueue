package me.aaravroy.geoQueue;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Field;

public final class GeoQueue extends JavaPlugin {
    private static GeoQueue instance;
    private QueueManager queueManager;
    private GeoQueueGUI gui;

    @Override
    public void onEnable() {
        instance = this;
        this.queueManager = new QueueManager(this);
        this.gui = new GeoQueueGUI(this, queueManager);

        getServer().getPluginManager().registerEvents(new Listener() {
            @org.bukkit.event.EventHandler
            public void onInventoryClick(org.bukkit.event.inventory.InventoryClickEvent e) {
                gui.handleClick(e);
            }
        }, this);

        // --- Update GUI every 5 ticks ---
        Bukkit.getScheduler().runTaskTimer(this, gui::updateAllViewers, 0L, 5L);

        // --- COMMAND MAP REGISTRATION ---
        CommandMap commandMap = getCommandMap();
        if (commandMap != null) {
            Command geoCommand = new Command("rtpqueue") {
                @Override
                public boolean execute(CommandSender sender, String label, String[] args) {
                    if (sender instanceof Player player) {
                        return new GeoQueueCommand(queueManager, gui).onCommand(sender, this, label, args);
                    } else {
                        sender.sendMessage("§cOnly players can use this command!");
                        return true;
                    }
                }
            };

            // Set TabCompleter
            getCommand("rtpqueue").setExecutor(new GeoQueueCommand(queueManager, gui));
            getCommand("rtpqueue").setTabCompleter(new GeoQueueTabCompleter());

            // Register command
            commandMap.register("geoqueue", geoCommand);
        }
        // --- END COMMAND REGISTRATION ---

        getLogger().info("GeoQueue enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("GeoQueue disabled!");
    }

    public static GeoQueue getInstance() {
        return instance;
    }

    // --- Helper to get CommandMap via reflection ---
    private CommandMap getCommandMap() {
        try {
            Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            return (CommandMap) commandMapField.get(Bukkit.getServer());
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
