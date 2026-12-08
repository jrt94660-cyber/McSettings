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
import org.bukkit.entity.Player;

import java.util.List;

public final class NativeSettingsDialog {
    private NativeSettingsDialog() {
    }

    public static void open(McSettingsPlugin plugin, Player player) {
        List<ActionButton> buttons = List.of(
                commandButton(plugin, player, "Private Messages", "msgtoggle", "private-messages", true),
                commandButton(plugin, player, "Public Chat", "chattoggle", "public-chat", true),
                commandButton(plugin, player, "Coinflip Notifications", "cf toggle", "coinflip-notifications", true),
                commandButton(plugin, player, "Night Vision", "nv", "night-vision", false),
                commandButton(plugin, player, "TP Auto", "tpauto", "tp-auto", false),
                commandButton(plugin, player, "TPA Toggle", "tpatoggle", "tpa-toggle", false),
                commandButton(plugin, player, "TPA Here Toggle", "tpaheretoggle", "tpa-here-toggle", false),
                commandButton(plugin, player, "Mob Toggle", "mobtoggle", "mob-toggle", false)
        );

        ActionButton closeButton = ActionButton.builder(
                        Component.text("Close", NamedTextColor.GRAY))
                .width(250)
                .build();

        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(Component.text("Settings", NamedTextColor.AQUA))
                        .body(List.of(DialogBody.plainMessage(
                                Component.text("Green = ON  |  Red = OFF", NamedTextColor.GRAY)
                        )))
                        .canCloseWithEscape(true)
                        .build())
                .type(DialogType.multiAction(buttons, closeButton, 1))
        );

        player.showDialog(dialog);
    }

    private static ActionButton commandButton(McSettingsPlugin plugin, Player player, String label,
                                              String command, String stateKey, boolean enabledByDefault) {
        boolean enabled = plugin.isSettingEnabled(player, stateKey, enabledByDefault);
        NamedTextColor color = enabled ? NamedTextColor.GREEN : NamedTextColor.RED;
        Component buttonLabel = Component.text(label, color);
        return ActionButton.builder(buttonLabel)
                .width(250)
                .action(DialogAction.customClick((view, audience) -> {
                    if (audience instanceof Player target && target.isOnline()) {
                        if (plugin.executeSettingCommand(target, command)) {
                            plugin.toggleSettingState(target, stateKey, enabledByDefault);
                            plugin.reopenSettings(target);
                        }
                    }
                }, ClickCallback.Options.builder().uses(1).build()))
                .build();
    }
}
