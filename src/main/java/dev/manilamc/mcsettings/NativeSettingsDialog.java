package dev.manilamc.mcsettings;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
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

        List<io.papermc.paper.registry.data.dialog.input.DialogInput> inputs = new ArrayList<>();
        Map<String, Boolean> defaults = new LinkedHashMap<>();

        for (String key : settings.getKeys(false)) {
            ConfigurationSection section = settings.getConfigurationSection(key);
            if (section == null || !section.getBoolean("enabled", true)) {
                continue;
            }

            boolean current = plugin.isSettingEnabled(player, key);
            String label = ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&',
                    section.getString("name", key)));
            inputs.add(DialogInput.bool(key, Component.text(label), current, "Enabled", "Disabled"));
            defaults.put(key, current);
        }

        List<DialogBody> body = List.of(
                DialogBody.plainMessage(Component.text("Change your preferences, then select Save."))
        );

        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(Component.text("Settings"))
                        .body(body)
                        .inputs(inputs)
                        .canCloseWithEscape(true)
                        .build())
                .type(DialogType.confirmation(
                        ActionButton.builder(Component.text("Save"))
                                .width(120)
                                .action(DialogAction.customClick((view, audience) -> {
                                    if (!(audience instanceof Player target)) {
                                        return;
                                    }
                                    Map<String, Boolean> values = new LinkedHashMap<>();
                                    for (String key : defaults.keySet()) {
                                        Boolean value = view.getBoolean(key);
                                        values.put(key, value == null ? defaults.get(key) : value);
                                    }
                                    plugin.applyDialogSettings(target, values);
                                }, ClickCallback.Options.builder().uses(1).build()))
                                .build(),
                        ActionButton.builder(Component.text("Cancel"))
                                .width(120)
                                .build()
                ))
        );

        player.showDialog(dialog);
    }
}
