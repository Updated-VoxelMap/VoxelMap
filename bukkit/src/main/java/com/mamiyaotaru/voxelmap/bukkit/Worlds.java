package com.mamiyaotaru.voxelmap.bukkit;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

final class Worlds {
    private Worlds() {
    }

    static String worldId(World world) {
        List<World> worlds = Bukkit.getWorlds();
        String main = worlds.isEmpty() ? "world" : worlds.get(0).getName();
        String name = world.getName();
        if (name.equals(main)) {
            return "minecraft:overworld";
        }
        if (name.equals(main + "_nether")) {
            return "minecraft:the_nether";
        }
        if (name.equals(main + "_the_end")) {
            return "minecraft:the_end";
        }
        return "minecraft:" + name.toLowerCase(Locale.ROOT);
    }

    static List<Player> onlinePlayers() {
        List<Player> players = new ArrayList<>();
        for (World world : Bukkit.getWorlds()) {
            players.addAll(world.getPlayers());
        }
        return players;
    }
}
