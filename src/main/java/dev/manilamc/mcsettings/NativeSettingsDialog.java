package dev.manilamc.mcsettings;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.event.ClickCallback;

import java.util.List;

public final class NativeSettingsDialog {
    private NativeSettingsDialog() {
    }

    public static void open(McSettingsPlugin plugin, Player player) {
        List<ActionButton> buttons = List.of(
                commandButton(plugin, "Private Messages", "msgtoggle"),
                commandButton(plugin, "Public Chat", "chattoggle"),
                commandButton(plugin, "Notifications", "cf toggle"),
                commandButton(plugin, "Night Vision", "nv"),
                commandButton(plugin, "TP Auto", "tpauto")
        );

        ActionButton closeButton = ActionButton.builder(Component.text("Close"))
                .width(250)
                .build();

        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(Component.text("Settings"))
                        .body(List.of(DialogBody.plainMessage(
                                Component.text("Select a button to run its command.")
                        )))
                        .canCloseWithEscape(true)
                        .build())
                .type(DialogType.multiAction(buttons, closeButton, 1))
        );

        player.showDialog(dialog);
    }

    private static ActionButton commandButton(McSettingsPlugin plugin, String label, String command) {
        return ActionButton.builder(Component.text(label))
                .width(250)
                .action(DialogAction.customClick((view, audience) -> {
                    if (audience instanceof Player target && target.isOnline()) {
                        plugin.executeSettingCommand(target, command);
                    }
                }, ClickCallback.Options.builder().uses(1).build()))
                .build();
    }
}
