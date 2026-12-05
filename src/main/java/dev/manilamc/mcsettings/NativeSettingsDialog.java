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
                commandButton(plugin, "Private Messages", "msgtoggle", true),
                commandButton(plugin, "Public Chat", "chattoggle", true),
                commandButton(plugin, "Coinflip Notifications", "cf toggle", true),
                commandButton(plugin, "Night Vision", "nv", false),
                commandButton(plugin, "TP Auto", "tpauto", false),
                commandButton(plugin, "TPA Toggle", "tpatoggle", false),
                commandButton(plugin, "TPA Here Toggle", "tpaheretoggle", false),
                commandButton(plugin, "Mob Toggle", "mobtoggle", false)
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

    private static ActionButton commandButton(McSettingsPlugin plugin, String label,
                                              String command, boolean enabledByDefault) {
        NamedTextColor color = enabledByDefault ? NamedTextColor.GREEN : NamedTextColor.RED;
        Component buttonLabel = Component.text(label, color);
        return ActionButton.builder(buttonLabel)
                .width(250)
                .action(DialogAction.customClick((view, audience) -> {
                    if (audience instanceof Player target && target.isOnline()) {
                        plugin.executeSettingCommand(target, command);
                    }
                }, ClickCallback.Options.builder().uses(1).build()))
                .build();
    }
}
