package dev.cwhead.GravesX.integration;

import com.ranull.graves.Graves;
import com.ranull.graves.integration.MiniMessage;
import com.ranull.graves.type.Grave;
import com.ranull.graves.util.ExperienceUtil;
import com.ranull.graves.util.StringUtil;
import dev.cwhead.GravesX.proxy.NetworkGrave;
import dev.cwhead.GravesX.proxy.ProxyBridge;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Native Cumulus {@code SimpleForm} and {@code ModalForm} menus for Bedrock players.
 *
 * <p>Uses {@link CrossplaySupport} exclusively so this class never references Cumulus, Floodgate,
 * or Geyser classes directly and loads safely on servers without Bedrock plugins. All form
 * callbacks dispatch back onto the player's scheduler for full Paper and Folia thread safety.</p>
 */
public class BedrockGraveForms {

    private final Graves plugin;
    private final CrossplaySupport crossplay;

    /**
     * Creates a BedrockGraveForms handler.
     *
     * @param plugin    the Graves plugin instance
     * @param crossplay the active crossplay support facade
     */
    public BedrockGraveForms(Graves plugin, CrossplaySupport crossplay) {
        this.plugin = plugin;
        this.crossplay = crossplay;
    }

    /**
     * Opens a native Bedrock {@code SimpleForm} displaying a player's local and proxy-network graves.
     *
     * @param player        Bedrock viewer
     * @param ownerUuid     owner UUID whose graves are listed
     * @param localGraves   graves on this server
     * @param networkGraves graves on other servers of the proxy network
     * @param sound         whether to play the menu-open sound
     * @return {@code true} if the Bedrock form was sent, {@code false} to fall back to chest GUI
     */
    public boolean openGraveListForm(Player player,
                                     UUID ownerUuid,
                                     List<Grave> localGraves,
                                     List<NetworkGrave> networkGraves,
                                     boolean sound) {
        if (player == null || crossplay == null || !crossplay.shouldUseBedrockForms(player)) {
            return false;
        }

        List<String> permissionList = plugin.getPermissionList(player);
        String rawTitle = plugin.getConfigManager()
                .getConfigSection("gui.menu.list.title", player, permissionList)
                .getString("gui.menu.list.title", "Grave List");
        String title = formatForBedrock(StringUtil.parseString(rawTitle, player, plugin));

        StringBuilder content = new StringBuilder();
        int total = localGraves.size() + networkGraves.size();
        content.append("§7Total graves: §f").append(total);
        if (!networkGraves.isEmpty()) {
            content.append(" §8(").append(localGraves.size()).append(" local, ")
                    .append(networkGraves.size()).append(" network)");
        }
        content.append("\n§7Select a grave to view details or actions.");

        List<CrossplaySupport.FormButton> buttons = new ArrayList<>(total);

        int count = 1;
        for (Grave grave : localGraves) {
            final int index = count++;
            String rawName = plugin.getConfigManager()
                    .getConfigSection("gui.menu.list.name", grave)
                    .getString("gui.menu.list.name", "%owner_name%'s Grave");
            String label = formatForBedrock(
                    StringUtil.parseString(rawName, grave, plugin).replace("%number%", String.valueOf(index))
            );
            String subtext = buildLocalGraveSubtext(grave);

            buttons.add(new CrossplaySupport.FormButton(label, subtext, () ->
                    plugin.getSchedulerManager().execute(player, () -> {
                        if (!player.isOnline()) {
                            return;
                        }
                        if (!plugin.getCacheManager().getGraveMap().containsKey(grave.getUUID())) {
                            plugin.getEntityManager().sendMessage("message.empty", player, permissionList);
                            return;
                        }
                        String function = plugin.getConfigManager()
                                .getConfigSection("gui.menu.list.function", grave)
                                .getString("gui.menu.list.function", "menu");
                        plugin.getEntityManager().runFunction(player, function, grave);
                    })
            ));
        }

        boolean canNetworkTp = plugin.getPermissionManager().hasGrantedPermission("graves.network.teleport", player);
        for (NetworkGrave networkGrave : networkGraves) {
            String label = "§f" + player.getName() + "'s Grave §7(" + networkGrave.server() + ")";
            String age = ProxyBridge.age(plugin, player, System.currentTimeMillis() - networkGrave.created());
            String subtext = networkGrave.world() + " (" + Math.round(networkGrave.x()) + ", "
                    + Math.round(networkGrave.y()) + ", " + Math.round(networkGrave.z()) + ") · " + age;

            buttons.add(new CrossplaySupport.FormButton(label, subtext, () ->
                    plugin.getSchedulerManager().execute(player, () -> {
                        if (!player.isOnline()) {
                            return;
                        }
                        ProxyBridge bridge = plugin.getProxyBridge();
                        if (bridge == null) {
                            return;
                        }
                        if (!canNetworkTp) {
                            plugin.getEntityManager().sendMessage("message.permission-denied", player);
                            return;
                        }
                        openNetworkTeleportConfirmForm(player, ownerUuid, networkGrave, localGraves, networkGraves);
                    })
            ));
        }

        boolean sent = crossplay.sendSimpleForm(player, title, content.toString(), buttons, null);
        if (sent && sound) {
            plugin.getEntityManager().playPlayerSound("sound.menu-open", player, permissionList);
        }
        return sent;
    }

    /**
     * Opens a native Bedrock {@code SimpleForm} for a single grave's info and configured actions.
     *
     * @param player Bedrock viewer
     * @param grave  grave to inspect/manage
     * @param sound  whether to play the menu-open sound
     * @return {@code true} if the Bedrock form was sent, {@code false} to fall back to chest GUI
     */
    public boolean openGraveMenuForm(Player player, Grave grave, boolean sound) {
        if (player == null || grave == null || crossplay == null || !crossplay.shouldUseBedrockForms(player)) {
            return false;
        }

        String rawTitle = plugin.getLanguageManager().get(player, "message.gui.title");
        String title = formatForBedrock(StringUtil.parseString(rawTitle, grave, plugin));
        String content = buildGraveDetailContent(player, grave);

        List<CrossplaySupport.FormButton> buttons = buildGraveActionButtons(player, grave);
        if (buttons.isEmpty()) {
            // Ensure Bedrock players always have a way back even if all custom slots were disabled.
            buttons.add(new CrossplaySupport.FormButton("§fBack", "Return to Grave List", () ->
                    plugin.getSchedulerManager().execute(player, () -> {
                        if (player.isOnline()) {
                            UUID target = grave.getOwnerUUID() != null ? grave.getOwnerUUID() : player.getUniqueId();
                            plugin.getGUIManager().openGraveList(player, target);
                        }
                    })
            ));
        }

        boolean sent = crossplay.sendSimpleForm(player, title, content, buttons, null);
        if (sent && sound) {
            plugin.getEntityManager().playPlayerSound("sound.menu-open", player, grave);
        }
        return sent;
    }

    private void openNetworkTeleportConfirmForm(Player player,
                                                UUID ownerUuid,
                                                NetworkGrave networkGrave,
                                                List<Grave> localGraves,
                                                List<NetworkGrave> networkGraves) {
        String age = ProxyBridge.age(plugin, player, System.currentTimeMillis() - networkGrave.created());
        String content = "§7Server: §f" + networkGrave.server()
                + "\n§7World: §f" + networkGrave.world()
                + "\n§7Location: §f" + Math.round(networkGrave.x()) + ", "
                + Math.round(networkGrave.y()) + ", " + Math.round(networkGrave.z())
                + "\n§7Created: §f" + age
                + "\n\n§eTeleport to this grave on §f" + networkGrave.server() + "§e?";

        crossplay.sendModalForm(
                player,
                "§fNetwork Grave Teleport",
                content,
                "§aTeleport",
                "§7Back",
                () -> plugin.getSchedulerManager().execute(player, () -> {
                    ProxyBridge bridge = plugin.getProxyBridge();
                    if (player.isOnline() && bridge != null) {
                        bridge.teleportToGrave(player, networkGrave);
                    }
                }),
                () -> plugin.getSchedulerManager().execute(player, () -> {
                    if (player.isOnline()) {
                        openGraveListForm(player, ownerUuid, localGraves, networkGraves, false);
                    }
                })
        );
    }

    private void openTeleportConfirmForm(Player player, Grave grave, String function) {
        Location loc = grave.getLocationDeath();
        String worldName = (loc != null && loc.getWorld() != null) ? loc.getWorld().getName() : "Unknown";
        String coords = loc != null
                ? loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()
                : "Unknown";

        String content = "§7Grave Owner: §f" + safe(grave.getOwnerName())
                + "\n§7World: §f" + worldName
                + "\n§7Coordinates: §f" + coords
                + "\n\n§eTeleport to this grave now?";

        crossplay.sendModalForm(
                player,
                "§fConfirm Teleport",
                content,
                "§aTeleport",
                "§7Cancel",
                () -> executeGraveFunction(player, grave, function),
                () -> plugin.getSchedulerManager().execute(player, () -> {
                    if (player.isOnline() && plugin.getCacheManager().getGraveMap().containsKey(grave.getUUID())) {
                        openGraveMenuForm(player, grave, false);
                    }
                })
        );
    }

    private void openAbandonConfirmForm(Player player, Grave grave) {
        String content = "§cAbandoning this grave removes your ownership protection and may forfeit stored experience."
                + "\n\n§7Items: §f" + grave.getItemAmount()
                + "\n§7Levels: §f" + (grave.getExperience() > 0 ? ExperienceUtil.getLevelFromExperience(grave.getExperience()) : 0)
                + "\n\n§eAre you sure you want to abandon this grave?";

        crossplay.sendModalForm(
                player,
                "§cAbandon Grave?",
                content,
                "§cAbandon Grave",
                "§7Cancel",
                () -> executeGraveFunction(player, grave, "abandoned"),
                () -> plugin.getSchedulerManager().execute(player, () -> {
                    if (player.isOnline() && plugin.getCacheManager().getGraveMap().containsKey(grave.getUUID())) {
                        openGraveMenuForm(player, grave, false);
                    }
                })
        );
    }

    private List<CrossplaySupport.FormButton> buildGraveActionButtons(Player player, Grave grave) {
        List<CrossplaySupport.FormButton> buttons = new ArrayList<>();
        ConfigurationSection slotsSection = plugin.getConfigManager()
                .getConfigSection("gui.menu.grave.slot", grave)
                .getConfigurationSection("gui.menu.grave.slot");
        if (slotsSection == null) {
            return buttons;
        }

        List<Integer> slotIndices = new ArrayList<>();
        for (String key : slotsSection.getKeys(false)) {
            try {
                int slot = Integer.parseInt(key);
                if (slot >= 0) {
                    slotIndices.add(slot);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        slotIndices.sort(Comparator.naturalOrder());

        for (int slot : slotIndices) {
            String base = "gui.menu.grave.slot." + slot;
            if (!plugin.getConfigManager().getConfigSection(base + ".enabled", grave).getBoolean(base + ".enabled")) {
                continue;
            }

            String function = plugin.getConfigManager()
                    .getConfigSection(base + ".function", grave)
                    .getString(base + ".function", "none");
            if (function == null || function.isBlank() || "none".equalsIgnoreCase(function.trim())) {
                continue;
            }

            String rawName = plugin.getConfigManager()
                    .getConfigSection(base + ".name", grave)
                    .getString(base + ".name", function);
            String label = formatForBedrock(StringUtil.parseString(rawName, grave.getLocationDeath(), grave, plugin));

            List<String> rawLore = plugin.getConfigManager()
                    .getConfigSection(base + ".lore", grave)
                    .getStringList(base + ".lore");
            String subtext = null;
            if (!rawLore.isEmpty()) {
                subtext = formatForBedrock(
                        StringUtil.parseString(rawLore.get(0), grave.getLocationDeath(), grave, plugin)
                );
            }

            final String actionFunc = function.trim();
            final String lowerFunc = actionFunc.toLowerCase(Locale.ROOT);

            buttons.add(new CrossplaySupport.FormButton(label, subtext, () ->
                    plugin.getSchedulerManager().execute(player, () -> {
                        if (!player.isOnline()) {
                            return;
                        }
                        if (!plugin.getCacheManager().getGraveMap().containsKey(grave.getUUID())) {
                            plugin.getEntityManager().sendMessage("message.empty", player);
                            return;
                        }
                        if ("teleport".equals(lowerFunc) || "teleportation".equals(lowerFunc)) {
                            openTeleportConfirmForm(player, grave, actionFunc);
                        } else if ("abandoned".equals(lowerFunc)) {
                            openAbandonConfirmForm(player, grave);
                        } else {
                            executeGraveFunction(player, grave, actionFunc);
                        }
                    })
            ));
        }

        return buttons;
    }

    private void executeGraveFunction(Player player, Grave grave, String function) {
        plugin.getSchedulerManager().execute(player, () -> {
            if (!player.isOnline()) {
                return;
            }
            if (!plugin.getCacheManager().getGraveMap().containsKey(grave.getUUID())) {
                plugin.getEntityManager().sendMessage("message.empty", player);
                return;
            }
            plugin.getEntityManager().runFunction(player, function, grave);
        });
    }

    private String buildLocalGraveSubtext(Grave grave) {
        Location loc = grave.getLocationDeath();
        String world = (loc != null && loc.getWorld() != null) ? loc.getWorld().getName() : "Unknown";
        String coords = loc != null
                ? loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()
                : "?";
        String lived = StringUtil.getTimeString(grave, grave.getLivedTime(), plugin);
        return world + " (" + coords + ") · " + lived + " ago";
    }

    private String buildGraveDetailContent(Player viewer, Grave grave) {
        Location loc = grave.getLocationDeath();
        String worldName = (loc != null && loc.getWorld() != null) ? loc.getWorld().getName() : "Unknown";
        String coords = loc != null
                ? loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()
                : "Unknown";
        long levels = grave.getExperience() > 0 ? ExperienceUtil.getLevelFromExperience(grave.getExperience()) : 0L;
        String timeLeft = StringUtil.getTimeString(grave, grave.getTimeAliveRemaining(), plugin);
        boolean isProtected = grave.getProtection()
                && (grave.getTimeProtectionRemaining() > 0 || grave.getTimeProtectionRemaining() == -1L);

        StringBuilder sb = new StringBuilder();
        sb.append("§7Owner: §f").append(safe(grave.getOwnerName()));
        sb.append("\n§7Location: §f").append(worldName).append(" (").append(coords).append(")");
        if (loc != null && loc.getWorld() != null && loc.getWorld().equals(viewer.getWorld())) {
            long dist = Math.round(viewer.getLocation().distance(loc));
            sb.append(" §8(").append(dist).append(" blocks away)");
        }
        sb.append("\n§7Items: §f").append(grave.getItemAmount())
                .append("  §7Levels: §f").append(levels);
        sb.append("\n§7Time Remaining: §f").append(safe(timeLeft));
        sb.append("\n§7Protection: ").append(isProtected ? "§aProtected" : "§cUnprotected");
        if (grave.isAbandoned()) {
            sb.append("\n§cStatus: Abandoned");
        }
        return formatForBedrock(sb.toString());
    }

    /**
     * Formats MiniMessage / legacy text into clean Bedrock {@code §} legacy codes (downgrading RGB hex).
     *
     * @param parsed string already run through {@link StringUtil#parseString}
     * @return Bedrock-safe formatted text
     */
    String formatForBedrock(String parsed) {
        if (parsed == null || parsed.isEmpty()) {
            return "";
        }
        String text = parsed;
        if (plugin.getIntegrationManager().hasMiniMessage()) {
            try {
                text = MiniMessage.parseString(MiniMessage.convertLegacyToMiniMessage(text));
            } catch (Throwable ignored) {
                text = ChatColor.translateAlternateColorCodes('&', text);
            }
        } else {
            text = ChatColor.translateAlternateColorCodes('&', text);
        }
        return CrossplaySupport.downgradeLegacyHex(text);
    }

    private static String safe(String s) {
        return s != null ? s : "";
    }
}
