package me.aaravroy.geoQueue;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class GeoQueueTabCompleter implements TabCompleter {

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            List<String> suggestions = new ArrayList<>();
            suggestions.add("leave");
            suggestions.add("plains");
            suggestions.add("desert");
            suggestions.add("badlands");

            String input = args[0].toLowerCase();
            return suggestions.stream()
                    .filter(suggestion -> suggestion.startsWith(input))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
