package dev.manilamc.mcsettings;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class McSettingsPlugin extends org.bukkit.plugin.java.JavaPlugin implements Listener, CommandExecutor {

    private final Map<UUID, FileConfiguration> playerData = new HashMap<>();
    private final Map<UUID, File> playerFiles = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getCommand("settings") != null) {
            getCommand("settings").setExecutor(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        for (Player player : Bukkit.getOnlinePlayers()) {
            applyVisibility(player);
            applyNightVision(player);
        }
        getLogger().info("McSettings enabled.");
    }

    @Override
    public void onDisable() {
        for (UUID uuid : new ArrayList<>(playerData.keySet())) {
            savePlayerData(uuid);
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(color(getConfig().getString("messages.player-only", "&cPlayers only.")));
            return true;
        }
        if (!player.hasPermission("mcsettings.use")) {
            player.sendMessage(color(getConfig().getString("messages.no-permission", "&cNo permission.")));
            return true;
        }
        openSettings(player);
        return true;
    }

    public void openSettings(Player player) {
        if (getConfig().getBoolean("native-dialog.enabled", true)
                && (!isBedrockPlayer(player) || !getConfig().getBoolean("native-dialog.bedrock-fallback", true))
                && showNativeDialog(player)) {
            return;
        }
        openChestSettings(player);
    }

    private boolean showNativeDialog(Player player) {
        try {
            Class<?> dialogClass = Class.forName("dev.manilamc.mcsettings.NativeSettingsDialog");
            dialogClass.getMethod("open", McSettingsPlugin.class, Player.class).invoke(null, this, player);
            return true;
        } catch (ClassNotFoundException | NoClassDefFoundError exception) {
            return false;
        } catch (ReflectiveOperationException exception) {
            getLogger().warning("Could not open native settings dialog: " + exception.getMessage());
            return false;
        }
    }

    private boolean isBedrockPlayer(Player player) {
        // Floodgate is optional; reflection avoids a hard dependency.
        if (Bukkit.getPluginManager().isPluginEnabled("floodgate")) {
            try {
                Class<?> api = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
                Object instance = api.getMethod("getInstance").invoke(null);
                Object result = api.getMethod("isFloodgatePlayer", UUID.class)
                        .invoke(instance, player.getUniqueId());
                if (Boolean.TRUE.equals(result)) {
                    return true;
                }
            } catch (ReflectiveOperationException ignored) {
                // Fall back to the client brand check below.
            }
        }
        try {
            String brand = player.getClientBrandName();
            return brand != null && brand.toLowerCase().contains("geyser");
        } catch (NoSuchMethodError ignored) {
            return false;
        }
    }

    public void openChestFallback(Player player) {
        openChestSettings(player);
    }

    private void openChestSettings(Player player) {
        int rows = Math.max(1, Math.min(6, getConfig().getInt("gui.rows", 3)));
        String title = color(getConfig().getString("gui.title", "&8Player Settings"));
        SettingsHolder holder = new SettingsHolder();
        Inventory inventory = Bukkit.createInventory(holder, rows * 9, title);
        holder.setInventory(inventory);

        fillBackground(inventory);
        ConfigurationSection settings = getConfig().getConfigurationSection("settings");
        if (settings != null) {
            for (String key : settings.getKeys(false)) {
                ConfigurationSection section = settings.getConfigurationSection(key);
                if (section == null || !section.getBoolean("enabled", true)) {
                    continue;
                }
                int slot = section.getInt("slot", -1);
                if (slot < 0 || slot >= inventory.getSize()) {
                    getLogger().warning("Ignoring setting '" + key + "': slot " + slot + " is outside the GUI.");
                    continue;
                }
                inventory.setItem(slot, createSettingItem(player, key, section));
            }
        }
        player.openInventory(inventory);
    }

    private void fillBackground(Inventory inventory) {
        if (!getConfig().getBoolean("gui.filler.enabled", true)) {
            return;
        }
        Material material = Material.matchMaterial(getConfig().getString("gui.filler.material", "GRAY_STAINED_GLASS_PANE"));
        if (material == null || material.isAir()) {
            material = Material.GRAY_STAINED_GLASS_PANE;
        }
        ItemStack filler = new ItemStack(material);
        ItemMeta meta = filler.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(getConfig().getString("gui.filler.name", " ")));
            filler.setItemMeta(meta);
        }
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }
    }

    private ItemStack createSettingItem(Player player, String key, ConfigurationSection section) {
        boolean enabled = getSetting(player.getUniqueId(), key, section.getBoolean("enabled", true));
        Material material = Material.matchMaterial(section.getString("material", "PAPER"));
        if (material == null || material.isAir()) {
            material = Material.PAPER;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(section.getString("name", key)));
            List<String> lore = section.getStringList("lore");
            List<String> renderedLore = new ArrayList<>();
            for (String line : lore) {
                renderedLore.add(color(line.replace("{status}", enabled ? "&aEnabled" : "&cDisabled")));
            }
            meta.setLore(renderedLore);
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getView().getTopInventory().getHolder() instanceof SettingsHolder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        int slot = event.getRawSlot();
        ConfigurationSection settings = getConfig().getConfigurationSection("settings");
        if (settings == null) {
            return;
        }
        for (String key : settings.getKeys(false)) {
            ConfigurationSection section = settings.getConfigurationSection(key);
            if (section == null || !section.getBoolean("enabled", true) || section.getInt("slot", -1) != slot) {
                continue;
            }
            boolean current = getSetting(player.getUniqueId(), key, section.getBoolean("enabled", true));
            setSetting(player.getUniqueId(), key, !current);
            if (key.equalsIgnoreCase("player_visibility")) {
                applyVisibility(player);
            } else if (key.equalsIgnoreCase("nightvision")) {
                applyNightVision(player);
            }
            openSettings(player);
            String displayName = color(section.getString("name", key));
            String status = !current ? "&aEnabled" : "&cDisabled";
            player.sendMessage(color(getConfig().getString("messages.setting-updated",
                    "&a{setting} &7is now {status}&7.")
                    .replace("{setting}", ChatColor.stripColor(displayName))
                    .replace("{status}", status)));
            return;
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof SettingsHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Flush this player's preferences immediately when they leave.
        savePlayerData(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTask(this, () -> {
            applyVisibility(event.getPlayer());
            applyNightVision(event.getPlayer());
        });
    }

    private void applyNightVision(Player player) {
        if (getSetting(player.getUniqueId(), "nightvision", false)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION,
                    Integer.MAX_VALUE, 0, true, false, false));
        } else {
            player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }
    }

    /** Allows companion plugins to check a player's saved McSettings preference. */
    public boolean isSettingEnabled(Player player, String key) {
        ConfigurationSection section = getConfig().getConfigurationSection("settings." + key);
        boolean defaultValue = section == null || section.getBoolean("enabled", true);
        return getSetting(player.getUniqueId(), key.toLowerCase(), defaultValue);
    }

    private void applyVisibility(Player viewer) {
        boolean canSeePlayers = getSetting(viewer.getUniqueId(), "player_visibility", true);
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (target.equals(viewer)) {
                continue;
            }
            if (canSeePlayers) {
                viewer.showPlayer(this, target);
            } else {
                viewer.hidePlayer(this, target);
            }
        }
        // Respect the joining viewer's preference in both directions.
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.equals(viewer)) {
                continue;
            }
            if (getSetting(online.getUniqueId(), "player_visibility", true)) {
                online.showPlayer(this, viewer);
            } else {
                online.hidePlayer(this, viewer);
            }
        }
    }

    private boolean getSetting(UUID uuid, String key, boolean defaultValue) {
        return getPlayerData(uuid).getBoolean("settings." + key, defaultValue);
    }

    public void applyDialogSettings(Player player, Map<String, Boolean> values) {
        for (Map.Entry<String, Boolean> entry : values.entrySet()) {
            String key = entry.getKey();
            boolean value = entry.getValue();
            ConfigurationSection section = getConfig().getConfigurationSection("settings." + key);
            boolean defaultValue = section == null || section.getBoolean("enabled", true);
            boolean previous = getSetting(player.getUniqueId(), key, defaultValue);
            setSetting(player.getUniqueId(), key, value);
            if (key.equalsIgnoreCase("player_visibility")) {
                applyVisibility(player);
            } else if (key.equalsIgnoreCase("nightvision")) {
                applyNightVision(player);
            }
            if (previous != value) {
                String displayName = section == null ? key : ChatColor.stripColor(color(section.getString("name", key)));
                String status = value ? "&aEnabled" : "&cDisabled";
                player.sendMessage(color(getConfig().getString("messages.setting-updated",
                        "&a{setting} &7is now {status}&7.")
                        .replace("{setting}", displayName)
                        .replace("{status}", status)));
            }
        }
    }

    private void setSetting(UUID uuid, String key, boolean value) {
        getPlayerData(uuid).set("settings." + key, value);
        savePlayerData(uuid);
    }

    private FileConfiguration getPlayerData(UUID uuid) {
        return playerData.computeIfAbsent(uuid, id -> {
            File file = new File(getDataFolder(), "players/" + id + ".yml");
            playerFiles.put(id, file);
            return YamlConfiguration.loadConfiguration(file);
        });
    }

    private void savePlayerData(UUID uuid) {
        FileConfiguration data = playerData.get(uuid);
        File file = playerFiles.get(uuid);
        if (data == null || file == null) {
            return;
        }
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                getLogger().warning("Could not create player data directory.");
                return;
            }
            data.save(file);
        } catch (IOException exception) {
            getLogger().severe("Could not save settings for " + uuid + ": " + exception.getMessage());
        }
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }

    private static final class SettingsHolder implements InventoryHolder {
        private Inventory inventory;

        private void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }
}
