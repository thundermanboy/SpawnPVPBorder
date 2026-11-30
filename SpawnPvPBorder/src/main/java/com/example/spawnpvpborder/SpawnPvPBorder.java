package com.example.spawnpvpborder;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;

public final class SpawnPvPBorder extends JavaPlugin implements Listener {
    private double radius;
    private double radiusSquared;
    private String outsideMessage;
    private String victimMessage;
    private boolean purgeActive = false;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("Spawn PvP border enabled. Radius: " + radius + " blocks.");
    }

    private void loadSettings() {
        radius = Math.max(0.0, getConfig().getDouble("radius", 150000.0));
        radiusSquared = radius * radius;
        outsideMessage = color(getConfig().getString(
                "outside-message", "&cPvP is disabled outside the spawn radius."));
        victimMessage = color(getConfig().getString(
                "victim-message", "&cPvP is disabled in this area."));
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }


    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("purge")) {
            return false;
        }

        if (!sender.isOp() && !sender.hasPermission("spawnpvpborder.purge")) {
            sender.sendMessage(color("&cYou do not have permission to use this command."));
            return true;
        }

        if (args.length == 0) {
            if (purgeActive) {
                sender.sendMessage(color("&cPurge is already active. Use /purge disable to end it."));
                return true;
            }
            purgeActive = true;
            getServer().broadcastMessage(color("&4&lPURGE &cPvP is now enabled EVERYWHERE! &7An admin has activated Purge."));
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("disable")) {
            if (!purgeActive) {
                sender.sendMessage(color("&cPurge is not currently active."));
                return true;
            }
            purgeActive = false;
            getServer().broadcastMessage(color("&a&lPURGE ENDED &7The normal spawn PvP border is back. PvP is enabled within " +
                    (int) radius + " blocks of spawn."));
            return true;
        }

        sender.sendMessage(color("&eUsage: /purge or /purge disable"));
        return true;
    }

    private boolean isInsideSpawnRadius(Player player) {
        World world = player.getWorld();
        Location spawn = world.getSpawnLocation();
        Location playerLocation = player.getLocation();

        // Horizontal distance only: height/Y does not affect the safe-zone border.
        double dx = playerLocation.getX() - spawn.getX();
        double dz = playerLocation.getZ() - spawn.getZ();
        return (dx * dx + dz * dz) <= radiusSquared;
    }

    private Player getAttackingPlayer(Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }

        if (damager instanceof Projectile projectile) {
            ProjectileSource shooter = projectile.getShooter();
            if (shooter instanceof Player player) {
                return player;
            }
        }

        return null;
    }

    @EventHandler
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }

        Player attacker = getAttackingPlayer(event.getDamager());
        if (attacker == null || attacker.equals(victim)) {
            return;
        }

        // During Purge, PvP is permitted everywhere. Otherwise, both players must be inside the radius.
        if (!purgeActive && (!isInsideSpawnRadius(attacker) || !isInsideSpawnRadius(victim))) {
            event.setCancelled(true);

            if (!isInsideSpawnRadius(attacker)) {
                attacker.sendMessage(outsideMessage);
            } else {
                attacker.sendMessage(victimMessage);
            }

            if (!isInsideSpawnRadius(victim)) {
                victim.sendMessage(victimMessage);
            }
        }
    }
}
