package dev.cwhead.GravesX.integration;

import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.Form;
import org.geysermc.cumulus.form.ModalForm;
import org.geysermc.cumulus.form.SimpleForm;

import java.util.List;
import java.util.UUID;

/**
 * Classloader-isolated bridge to Cumulus Bedrock forms.
 * Must only be touched after verifying Floodgate or Geyser-Spigot is enabled.
 */
final class CumulusBridge {
    private CumulusBridge() {}

    static boolean isUsable() {
        SimpleForm.builder();
        ModalForm.builder();
        return true;
    }

    static boolean sendSimpleForm(CrossplaySupport support,
                                  Player player,
                                  String title,
                                  String content,
                                  List<CrossplaySupport.FormButton> buttons,
                                  Runnable onClose) {
        SimpleForm.Builder builder = SimpleForm.builder()
                .title(title != null ? title : "")
                .content(content != null ? content : "");

        for (CrossplaySupport.FormButton button : buttons) {
            builder.button(CrossplaySupport.formatButtonLabel(button.label(), button.subtext()));
        }

        builder.validResultHandler(response -> {
            int idx = response.clickedButtonId();
            if (idx >= 0 && idx < buttons.size()) {
                Runnable action = buttons.get(idx).onClick();
                if (action != null) {
                    action.run();
                }
            }
        });

        if (onClose != null) {
            builder.closedOrInvalidResultHandler(onClose);
        }

        return dispatchForm(support, player, builder.build());
    }

    static boolean sendModalForm(CrossplaySupport support,
                                 Player player,
                                 String title,
                                 String content,
                                 String yesLabel,
                                 String noLabel,
                                 Runnable onYes,
                                 Runnable onNo) {
        ModalForm.Builder builder = ModalForm.builder()
                .title(title != null ? title : "")
                .content(content != null ? content : "")
                .button1(yesLabel != null ? yesLabel : "Yes")
                .button2(noLabel != null ? noLabel : "No")
                .validResultHandler(response -> {
                    if (response.clickedFirst()) {
                        if (onYes != null) {
                            onYes.run();
                        }
                    } else if (onNo != null) {
                        onNo.run();
                    }
                });

        if (onNo != null) {
            builder.closedOrInvalidResultHandler(onNo);
        }

        return dispatchForm(support, player, builder.build());
    }

    private static boolean dispatchForm(CrossplaySupport support, Player player, Form form) {
        UUID uuid = player.getUniqueId();
        if (support.hasFloodgate()) {
            try {
                if (FloodgateBridge.sendForm(uuid, form)) {
                    return true;
                }
            } catch (Throwable error) {
                support.warnOnce("floodgate-send", "Floodgate could not send form to " + player.getName(), error);
            }
        }
        if (support.hasGeyser()) {
            try {
                if (GeyserBridge.sendForm(uuid, form)) {
                    return true;
                }
            } catch (Throwable error) {
                support.warnOnce("geyser-send", "Geyser could not send form to " + player.getName(), error);
            }
        }
        return false;
    }
}
