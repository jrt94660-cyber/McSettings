package dev.manilamc.mcsettings;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class NativeSettingsDialog {
    private NativeSettingsDialog() {
    }

    public static void open(McSettingsPlugin plugin, Player player) {
        ConfigurationSection settings = plugin.getConfig().getConfigurationSection("settings");
        if (settings == null) {
            plugin.openChestFallback(player);
            return;
        }

        List<ActionButton> buttons = new ArrayList<>();
        for (String key : settings.getKeys(false)) {
            ConfigurationSection section = settings.getConfigurationSection(key);
            if (section == null || !section.getBoolean("enabled", true)) {
                continue;
            }

            boolean enabled = plugin.isSettingEnabled(player, key);
            String configuredName = ChatColor.translateAlternateColorCodes('&',
                    section.getString("name", key));
            String name = ChatColor.stripColor(configuredName);
            Component label = Component.text(name + ": " + (enabled ? "ON" : "OFF"),
                    enabled ? NamedTextColor.GREEN : NamedTextColor.RED);

            buttons.add(ActionButton.builder(label)
                    .width(250)
                    .action(DialogAction.customClick((view, audience) -> {
                        if (!(audience instanceof Player target) || !target.isOnline()) {
                            return;
                        }
                        plugin.applyDialogSettings(target, Map.of(key, !enabled));
                        plugin.openSettings(target);
                    }, ClickCallback.Options.builder().uses(1).build()))
                    .build());
        }

        ActionButton closeButton = ActionButton.builder(Component.text("Close"))
                .width(250)
                .build();

        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(Component.text("Settings"))
                        .body(List.of(DialogBody.plainMessage(
                                Component.text("Select a setting to switch it ON or OFF. Changes apply immediately.")
                        )))
                        .canCloseWithEscape(true)
                        .build())
                .type(DialogType.multiAction(buttons, closeButton, 1))
        );

        player.showDialog(dialog);
    }
}
