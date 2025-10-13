package me.aaravroy.geoQueue;

import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class GeoQueueCommand implements CommandExecutor {

    private final QueueManager queueManager;
    private final GeoQueueGUI gui;

    public GeoQueueCommand(QueueManager queueManager, GeoQueueGUI gui) {
        this.queueManager = queueManager;
        this.gui = gui;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("§cOnly players can use this command."));
            return true;
        }

        // No args → open GUI
        if (args.length == 0) {
            gui.open(player);
            return true;
        }

        // /rtpqueue leave
        if (args[0].equalsIgnoreCase("leave")) {
            if (queueManager.leaveQueue(player)) {
                player.sendMessage(Component.text("§cYou left the RTP queue."));
            } else {
                player.sendMessage(Component.text("§eYou are not in any queue."));
            }
            return true;
        }

        // /rtpqueue <biome>
        String biome = args[0].toLowerCase();
        switch (biome) {
            case "plains":
            case "desert":
            case "badlands":
                queueManager.joinQueue(player, biome);
                player.sendMessage(Component.text("§aYou joined the RTP queue for §e" + biome + "§a!"));
                return true;
            default:
                player.sendMessage(Component.text("§cUnknown biome! Use: plains, desert, badlands, or /rtpqueue leave"));
                return true;
        }
    }
}
