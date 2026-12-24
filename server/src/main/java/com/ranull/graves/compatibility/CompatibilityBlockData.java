package com.ranull.graves.compatibility;

import com.ranull.graves.Graves;
import com.ranull.graves.data.BlockData;
import com.ranull.graves.type.Grave;
import com.ranull.graves.util.BlockFaceUtil;
import com.ranull.graves.util.MaterialUtil;
import dev.cwhead.GravesX.integration.Floodgate;
import dev.cwhead.GravesX.util.HeadOwnerResolver;
import dev.cwhead.GravesX.util.PlayerHeadUtil;
import dev.cwhead.GravesX.util.SkinTextureUtil_post_1_21_9;
import me.jay.GravesX.util.SkinTextureUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.block.Skull;
import org.bukkit.block.TileState;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.Openable;
import org.bukkit.block.data.Rotatable;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;

/**
 * An implementation of the Compatibility interface for handling block data.
 */
public class CompatibilityBlockData implements Compatibility {

    /**
     * Sets the block data for a given location and material, associating it with a grave.
     *
     * @param location The location where the block data should be set.
     * @param material The material of the block to set.
     * @param grave    The grave associated with the block.
     * @param plugin   The Graves plugin instance.
     * @return The BlockData representing the set block data.
     */
    @Override
    public BlockData setBlockData(Location location, Material material, Grave grave, Graves plugin) {
        if (material != null) {
            return handleBlockPlacement(location, material, grave, plugin);
        }

        return new BlockData(location, grave.getUUID(), null, null);
    }

    /**
     * Handles the block placement logic.
     *
     * @param location The location where the block data should be set.
     * @param material The material of the block to set.
     * @param grave    The grave associated with the block.
     * @param plugin   The Graves plugin instance.
     * @return The BlockData representing the set block data.
     */
    private BlockData handleBlockPlacement(Location location, Material material, Grave grave, Graves plugin) {
        Block block = location.getBlock();
        String originalMaterial = block.getType().name();
        String replaceMaterial = block.getType().name();
        String replaceData = block.getBlockData().clone().getAsString(true);

        if (isLevelledBlock(block) || isSpecialBlock(block)) {
            replaceMaterial = null;
            replaceData = null;
        }

        block.setType(material);

        if (block.getBlockData() instanceof Waterlogged waterlogged) {
            setWaterlogged(block, originalMaterial, waterlogged);
        }

        if (material == Material.PLAYER_HEAD && block.getState() instanceof Skull) {
            replaceData = PlayerHeadUtil.appendFromBlock(block, replaceData);
            updateSkullBlock(block, grave, plugin);
        }

        return new BlockData(location, grave.getUUID(), replaceMaterial, replaceData);
    }

    /**
     * Checks if the block is a Levelled block.
     *
     * @param block The block to check.
     * @return True if the block is a Levelled block, false otherwise.
     */
    private boolean isLevelledBlock(Block block) {
        return block.getBlockData() instanceof Levelled l && l.getLevel() != 0;
    }

    /**
     * Checks if the block is a special block (Nether Portal or Openable).
     *
     * @param block The block to check.
     * @return True if the block is a special block, false otherwise.
     */
    private boolean isSpecialBlock(Block block) {
        return block.getType() == Material.NETHER_PORTAL || block.getBlockData() instanceof Openable;
    }

    /**
     * Sets the waterlogged state of the block.
     *
     * @param block            The block to set the waterlogged state for.
     * @param originalMaterial The original material of the block.
     * @param waterlogged      The Waterlogged data instance to update.
     */
    private void setWaterlogged(Block block, String originalMaterial, Waterlogged waterlogged) {
        waterlogged.setWaterlogged(MaterialUtil.isWater(originalMaterial));
        block.setBlockData(waterlogged);
    }

    /**
     * Checks if a player can build at a given location.
     *
     * @param player   The player to check.
     * @param location The location to check.
     * @param plugin   The Graves plugin instance.
     * @return True if the player can build at the location, false otherwise.
     */
    @Override
    public boolean canBuild(Player player, Location location, Graves plugin) {
        Plugin landProtectionAddonPlugin =
                plugin.getServer().getPluginManager().getPlugin("GravesXAddon-LandProtection");
        if (landProtectionAddonPlugin != null && landProtectionAddonPlugin.isEnabled()) return true;

        BlockPlaceEvent blockPlaceEvent = new BlockPlaceEvent(
                location.getBlock(),
                location.getBlock().getState(),
                location.getBlock(),
                player.getInventory().getItemInMainHand(),
                player,
                true,
                EquipmentSlot.HAND
        );

        plugin.getServer().getPluginManager().callEvent(blockPlaceEvent);
        return blockPlaceEvent.canBuild() && !blockPlaceEvent.isCancelled();
    }

    /**
     * Checks if a block has title data.
     *
     * @param block The block to check.
     * @return True if the block has title data, false otherwise.
     */
    @Override
    public boolean hasTitleData(Block block) {
        return block.getState() instanceof TileState;
    }

    /**
     * Updates the skull block with the owner or texture data.
     *
     * @param block  The skull block to update.
     * @param grave  The grave associated with the skull.
     * @param plugin The Graves plugin instance.
     */
    @SuppressWarnings("deprecation")
    private void updateSkullBlock(Block block, Grave grave, Graves plugin) {
        int headType = plugin.getConfigManager().getConfigSection("block.head.type", grave).getInt("block.head.type");
        String headBase64 = plugin.getConfigManager().getConfigSection("block.head.base64", grave).getString("block.head.base64");
        String headName = plugin.getConfigManager().getConfigSection("block.head.name", grave).getString("block.head.name");
        Skull skull = (Skull) block.getState();
        Rotatable skullRotate = (Rotatable) block.getBlockData();

        skullRotate.setRotation(BlockFaceUtil.getYawBlockFace(grave.getYaw()).getOppositeFace());
        skull.setBlockData(skullRotate);

        applySkullData(skull, grave, plugin, headType, headBase64, headName);
    }

    /**
     * Applies the skull data to the skull block.
     *
     * @param skull      The skull block.
     * @param grave      The grave associated with the skull.
     * @param plugin     The Graves plugin instance.
     * @param headType   The type of head.
     * @param headBase64 The base64 encoded texture of the head.
     * @param headName   The name of the head.
     */
    private void applySkullData(Skull skull, Grave grave, Graves plugin, int headType, String headBase64, String headName) {
        if (headType == 0) {
            if (grave.getOwnerType() == EntityType.PLAYER && isBedrockOwner(grave, plugin)) {
                applyBedrockSkin(skull, grave, plugin);
            } else if (grave.getOwnerType() == EntityType.PLAYER) {
                try {
                    skull.setOwningPlayer(plugin.getServer().getOfflinePlayer(grave.getOwnerUUID()));
                } catch (Exception e) {
                    HeadOwnerResolver.applyOwnerByName(plugin, skull, grave.getOwnerName(), null,
                            grave.getOwnerTexture(), skin -> plugin.getIntegrationManager().getFloodgate().storeSkin(grave, skin));
                }
            } else if (grave.getOwnerTexture() != null) {
                setTexture(skull, grave.getOwnerName(), grave.getOwnerTexture(), plugin);
            } else if (headBase64 != null && !headBase64.isEmpty()) {
                setTexture(skull, grave.getOwnerName(), headBase64, plugin);
            }
        } else if (headType == 1 && headBase64 != null && !headBase64.isEmpty()) {
            setTexture(skull, grave.getOwnerName(), headBase64, plugin);
        } else if (headType == 2) {
            HeadOwnerResolver.applyOwnerByName(plugin, skull, headName, null, null, null);
        }

        skull.update();
    }

    /**
     * Checks whether the grave belongs to an unlinked Bedrock (Floodgate) player, whose skin Mojang cannot resolve.
     */
    private boolean isBedrockOwner(Grave grave, Graves plugin) {
        return plugin.getIntegrationManager().hasFloodgate()
                && plugin.getIntegrationManager().getFloodgate().isBedrockSkinOwner(grave.getOwnerUUID());
    }

    /**
     * Gives a Bedrock player's head their skin the Bedrock way: the skin stored when the grave was made, or,
     * if there is none, the one Floodgate uploaded to the GeyserMC Global API. The lookup runs off the main
     * thread, then saves the skin to the grave and database and updates the head if it is still there.
     */
    private void applyBedrockSkin(Skull skull, Grave grave, Graves plugin) {
        if (grave.getOwnerTexture() != null && !grave.getOwnerTexture().isEmpty()) {
            setTexture(skull, grave.getOwnerName(), grave.getOwnerTexture(), plugin);
            return;
        }

        Location location = skull.getLocation();
        Floodgate floodgate = plugin.getIntegrationManager().getFloodgate();
        floodgate.fetchSkin(grave.getOwnerUUID()).thenAccept(skin -> {
            if (skin == null) return;

            plugin.getSchedulerManager().runTask(location, () -> {
                floodgate.storeSkin(grave, skin);

                Block block = location.getBlock();
                if (!MaterialUtil.isPlayerHead(block.getType()) || !(block.getState() instanceof Skull current)) return;

                setTexture(current, grave.getOwnerName(), skin.value(), plugin);
                current.update();
            });
        });
    }

    private void setTexture(Skull skull, String name, String base64, Graves plugin) {
        if (plugin.getVersionManager().isPost1_21_9()) {
            SkinTextureUtil_post_1_21_9.setSkullBlockTexture(skull, name, base64);
        } else {
            SkinTextureUtil.setSkullBlockTexture(skull, name, base64);
        }
    }

    private void setTexture(SkullMeta skullMeta, String name, String base64, Graves plugin) {
        if (plugin.getVersionManager().isPost1_21_9()) {
            SkinTextureUtil_post_1_21_9.setSkullBlockTexture(skullMeta, name, base64);
        } else {
            SkinTextureUtil.setSkullBlockTexture(skullMeta, name, base64);
        }
    }

    /**
     * Gets the skull item stack for a given grave.
     *
     * @param grave  The grave associated with the skull.
     * @param plugin The Graves plugin instance.
     * @return The ItemStack representing the skull.
     */
    @Override
    public ItemStack getSkullItemStack(Grave grave, Graves plugin) {
        ItemStack itemStack = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta skullMeta = (SkullMeta) itemStack.getItemMeta();

        if (skullMeta != null) {
            if (grave.getOwnerType() == EntityType.PLAYER && isBedrockOwner(grave, plugin)) {
                if (grave.getOwnerTexture() != null && !grave.getOwnerTexture().isEmpty()) {
                    setTexture(skullMeta, grave.getOwnerName(), grave.getOwnerTexture(), plugin);
                }
            } else if (grave.getOwnerType() == EntityType.PLAYER) {
                OfflinePlayer offlinePlayer = plugin.getServer().getOfflinePlayer(grave.getOwnerUUID());
                skullMeta.setOwningPlayer(offlinePlayer);
            } else if (grave.getOwnerType() != null) {
                String entityTexture = getEntityTexture(grave.getOwnerType());
                if (entityTexture != null) {
                    setTexture(skullMeta, grave.getOwnerName(), entityTexture, plugin);
                }
            }

            itemStack.setItemMeta(skullMeta);
        }

        return itemStack;
    }

    /**
     * Gets the texture for a given entity type.
     *
     * @param entityType The type of the entity.
     * @return The texture of the entity as a string, or null if no texture is available.
     */
    private String getEntityTexture(EntityType entityType) {
        return switch (entityType) {
            case ZOMBIE -> "base64_texture_for_zombie";
            case SKELETON -> "base64_texture_for_skeleton";
            default -> null;
        };
    }

    /**
     * Gets the texture of a skull item stack.
     *
     * @param itemStack The item stack representing the skull.
     * @return The texture of the skull as a string.
     */
    @Override
    public String getSkullTexture(ItemStack itemStack) {
        if (itemStack.getType() == Material.PLAYER_HEAD && itemStack.getItemMeta() != null) {
            SkullMeta skullMeta = (SkullMeta) itemStack.getItemMeta();
            return SkinTextureUtil.getSkullTexture(skullMeta);
        }
        return null;
    }
}
