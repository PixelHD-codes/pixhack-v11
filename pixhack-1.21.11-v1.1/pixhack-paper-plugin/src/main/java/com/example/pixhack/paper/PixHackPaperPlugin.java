package com.example.pixhack.paper;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class PixHackPaperPlugin extends JavaPlugin implements PluginMessageListener, Listener {
    private static final String CHANNEL = "pixhack:action";
    private final Set<UUID> godPlayers = new HashSet<>();

    @Override
    public void onEnable() {
        getServer().getMessenger().registerIncomingPluginChannel(this, CHANNEL, this);
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("PixHackPaper v1.1.0 aktiviert!");
    }

    @Override
    public void onDisable() {
        getServer().getMessenger().unregisterIncomingPluginChannel(this, CHANNEL, this);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!CHANNEL.equals(channel)) return;

        String data = readMinecraftString(message);
        if (data == null || data.isEmpty()) return;

        Bukkit.getScheduler().runTask(this, () -> handleAction(player, data));
    }

    private void handleAction(Player player, String data) {
        if ("fly_on".equals(data)) {
            player.setAllowFlight(true);
            player.setFlying(true);
            player.setFallDistance(0.0f);
        } else if ("fly_off".equals(data)) {
            if (player.getGameMode() != GameMode.CREATIVE && player.getGameMode() != GameMode.SPECTATOR) {
                player.setFlying(false);
                player.setAllowFlight(false);
            }
        } else if ("toggle_creative".equals(data)) {
            GameMode next = (player.getGameMode() == GameMode.CREATIVE) ? GameMode.SURVIVAL : GameMode.CREATIVE;
            player.setGameMode(next);
            player.sendMessage("§d[PixHack] §fSpielmodus: §b" + next.name());
        } else if ("god_on".equals(data)) {
            godPlayers.add(player.getUniqueId());
            player.setInvulnerable(true);
            player.setFoodLevel(20);
            player.setSaturation(20.0f);
            player.setFireTicks(0);
            player.setFallDistance(0.0f);
        } else if ("god_off".equals(data)) {
            godPlayers.remove(player.getUniqueId());
            player.setInvulnerable(false);
        } else if (data.startsWith("tp_player:")) {
            String targetName = data.substring("tp_player:".length()).trim();
            Player target = Bukkit.getPlayerExact(targetName);
            if (target == null) {
                target = Bukkit.getPlayer(targetName);
            }
            if (target != null && target.isOnline()) {
                player.setFallDistance(0.0f);
                player.teleport(target.getLocation());
                player.sendMessage("§d[PixHack] §aTeleportiert zu §f" + target.getName());
            } else {
                player.sendMessage("§d[PixHack] §cSpieler '" + targetName + "' nicht gefunden.");
            }
        } else if (data.startsWith("tp_coords:")) {
            String[] parts = data.substring("tp_coords:".length()).split(",");
            if (parts.length == 3) {
                try {
                    double x = Double.parseDouble(parts[0]);
                    double y = Double.parseDouble(parts[1]);
                    double z = Double.parseDouble(parts[2]);
                    Location loc = new Location(player.getWorld(), x, y, z, player.getLocation().getYaw(), player.getLocation().getPitch());
                    player.setFallDistance(0.0f);
                    player.teleport(loc);
                } catch (NumberFormatException ignored) {
                }
            }
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && godPlayers.contains(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFoodChange(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player && godPlayers.contains(player.getUniqueId())) {
            event.setCancelled(true);
            player.setFoodLevel(20);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        godPlayers.remove(event.getPlayer().getUniqueId());
    }

    private static String readMinecraftString(byte[] bytes) {
        try {
            int numRead = 0;
            int length = 0;
            byte read;
            do {
                if (numRead >= bytes.length || numRead >= 5) return null;
                read = bytes[numRead];
                int value = (read & 0b01111111);
                length |= (value << (7 * numRead));
                numRead++;
            } while ((read & 0b10000000) != 0);

            if (length < 0 || numRead + length > bytes.length) return null;
            return new String(bytes, numRead, length, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }
}
