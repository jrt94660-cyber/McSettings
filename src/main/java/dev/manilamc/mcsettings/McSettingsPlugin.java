package dev.manilamc.mcsettings;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class McSettingsPlugin extends org.bukkit.plugin.java.JavaPlugin implements Listener, CommandExecutor {
    private static final List<SettingButton> BUTTONS = List.of(
            new SettingButton("Private Messages", "msgtoggle", "private-messages", 10, true),
            new SettingButton("Public Chat", "chattoggle", "public-chat", 12, true),
            new SettingButton("Coinflip Notifications", "cf toggle", "coinflip-notifications", 14, true),
            new SettingButton("Night Vision", "nv", "night-vision", 16, false),
            new SettingButton("TP Auto", "tpauto", "tp-auto", 22, false),
            new SettingButton("TPA Toggle", "tpatoggle", "tpa-toggle", 20, false),
            new SettingButton("TPA Here Toggle", "tpaheretoggle", "tpa-here-toggle", 24, false),
            new SettingButton("Mob Toggle", "mobtoggle", "mob-toggle", 26, false)
    );

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getCommand("settings") != null) {
            getCommand("settings").setExecutor(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("McSettings enabled.");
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
        if (Bukkit.getPluginManager().isPluginEnabled("floodgate")) {
            try {
                Class<?> api = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
                Object instance = api.getMethod("getInstance").invoke(null);
                Object result = api.getMethod("isFloodgatePlayer", java.util.UUID.class)
                        .invoke(instance, player.getUniqueId());
                if (Boolean.TRUE.equals(result)) {
                    return true;
                }
            } catch (ReflectiveOperationException ignored) {
                // Use the client brand fallback.
            }
        }
        try {
            String brand = player.getClientBrandName();
            return brand != null && brand.toLowerCase(java.util.Locale.ROOT).contains("geyser");
        } catch (NoSuchMethodError ignored) {
            return false;
        }
    }

    public boolean executeSettingCommand(Player player, String command) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        player.closeInventory();
        player.closeDialog();
        // Let the target plugin handle all toggle feedback. McSettings only dispatches the command.
        return player.performCommand(command);
    }

    public boolean isSettingEnabled(Player player, String stateKey, boolean defaultEnabled) {
        return getConfig().getBoolean("player-states." + player.getUniqueId() + "." + stateKey,
                defaultEnabled);
    }

    public void toggleSettingState(Player player, String stateKey, boolean defaultEnabled) {
        String path = "player-states." + player.getUniqueId() + "." + stateKey;
        getConfig().set(path, !isSettingEnabled(player, stateKey, defaultEnabled));
        saveConfig();
    }

    public void reopenSettings(Player player) {
        Bukkit.getScheduler().runTask(this, () -> {
            if (player.isOnline()) {
                openSettings(player);
            }
        });
    }

    private void openChestSettings(Player player) {
        int rows = Math.max(2, Math.min(6, getConfig().getInt("gui.rows", 3)));
        String title = color(getConfig().getString("gui.title", "&8Settings"));
        SettingsHolder holder = new SettingsHolder();
        Inventory inventory = Bukkit.createInventory(holder, rows * 9, title);
        holder.setInventory(inventory);

        if (getConfig().getBoolean("gui.filler.enabled", true)) {
            Material fillerType = Material.matchMaterial(getConfig().getString("gui.filler.material", "GRAY_STAINED_GLASS_PANE"));
            if (fillerType == null || fillerType.isAir()) {
                fillerType = Material.GRAY_STAINED_GLASS_PANE;
            }
            ItemStack filler = new ItemStack(fillerType);
            ItemMeta fillerMeta = filler.getItemMeta();
            if (fillerMeta != null) {
                fillerMeta.setDisplayName(color(getConfig().getString("gui.filler.name", " ")));
                filler.setItemMeta(fillerMeta);
            }
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                inventory.setItem(slot, filler);
            }
        }

        for (SettingButton button : BUTTONS) {
            if (button.slot() < inventory.getSize()) {
                boolean enabled = isSettingEnabled(player, button.stateKey(), button.defaultEnabled());
                ItemStack item = new ItemStack(enabled ? Material.LIME_CANDLE : Material.RED_CANDLE);
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    meta.setDisplayName(color((enabled ? "&a" : "&c") + button.label()));
                    meta.setLore(List.of(
                            color("&7Status: " + (enabled ? "&aON" : "&cOFF")),
                            color("&8Click to toggle")
                    ));
                    item.setItemMeta(meta);
                }
                inventory.setItem(button.slot(), item);
            }
        }
        player.openInventory(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)
                || !(event.getView().getTopInventory().getHolder() instanceof SettingsHolder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() == null
                || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }
        for (SettingButton button : BUTTONS) {
            if (event.getRawSlot() == button.slot()) {
                if (executeSettingCommand(player, button.command())) {
                    toggleSettingState(player, button.stateKey(), button.defaultEnabled());
                    reopenSettings(player);
                }
                return;
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof SettingsHolder) {
            event.setCancelled(true);
        }
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }

    private record SettingButton(String label, String command, String stateKey, int slot,
                                 boolean defaultEnabled) {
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
