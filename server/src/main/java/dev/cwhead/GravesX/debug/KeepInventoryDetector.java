package dev.cwhead.GravesX.debug;

import com.ranull.graves.Graves;
import dev.cwhead.GravesX.compatibility.CompatibilityGameRule;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.event.*;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.EventExecutor;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredListener;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class KeepInventoryDetector {
    private static Graves plugin;
    private static volatile boolean installed = false;

    private static final Set<String> HOOKED = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private KeepInventoryDetector() {}

    public static synchronized void install(Graves pluginInstance) {
        if (installed) return;
        installed = true;
        plugin = pluginInstance;
        try {
            wrapAllExcept(plugin);
        } catch (Throwable t) {
            installed = false;
            plugin.getLogger().warning("[KeepInventoryDetector] Install failed: " + t.getClass().getSimpleName());
            try {
                plugin.logStackTrace(t instanceof Exception ? (Exception) t : new Exception(t));
            } catch (Throwable ignored) {}
        }
    }

    public static void wrapPlugin(Plugin target) {
        if (plugin == null || target == null || target == plugin) return;
        final String key = target.getName();
        if (!HOOKED.add(key)) return;

        try {
            HandlerList list = PlayerDeathEvent.getHandlerList();
            for (RegisteredListener original : list.getRegisteredListeners().clone()) {
                if (original.getPlugin() != target || original instanceof WatchedListener) continue;

                RegisteredListener watched = new WatchedListener(original);
                list.unregister(original);
                list.register(watched);
            }
        } catch (Throwable t) {
            HOOKED.remove(key);
            plugin.getLogger().warning("[KeepInventoryDetector] wrapPlugin failed for "
                    + key + ": " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    public static void unhookPlugin(Plugin target) {
        if (target == null) return;
        HOOKED.remove(target.getName());
    }

    private static void wrapAllExcept(Plugin self) {
        Set<Plugin> owners = new LinkedHashSet<>();
        for (RegisteredListener r : PlayerDeathEvent.getHandlerList().getRegisteredListeners()) {
            if (r.getPlugin() != self) owners.add(r.getPlugin());
        }

        for (Plugin owner : owners) {
            wrapPlugin(owner);
        }
    }

    public static void logWorldsWithGameruleKeepInventoryTrue(Graves plugin) {
        for (World w : Bukkit.getWorlds()) {
            if (isKeepInventoryGameruleTrue(w)) {
                plugin.debugMessage("[KeepInventoryDetector] World '" + w.getName()
                        + "' has Keep Inventory Gamerule enabled. Graves will not spawn in this world without using a bypass permission.", 2);
            }
        }
    }

    private static boolean isKeepInventoryGameruleTrue(World w) {
        try {
            return CompatibilityGameRule.getBoolean(w, "keepInventory");
        } catch (Exception ignored) {
            try {
                return CompatibilityGameRule.getBoolean(w, "keep_inventory");
            } catch (Exception ignoredAgain) {
                return false;
            }
        }
    }

    private static final class WatchedListener extends RegisteredListener {
        private WatchedListener(RegisteredListener original) {
            super(original.getListener(), new Watcher(original), original.getPriority(), original.getPlugin(), original.isIgnoringCancelled());
        }
    }

    private static final class Watcher implements EventExecutor {
        private final RegisteredListener original;
        private final Plugin owner;
        private final EventPriority priority;

        private Watcher(RegisteredListener original) {
            this.original = original;
            this.owner = original.getPlugin();
            this.priority = original.getPriority();
        }

        @Override
        public void execute(@NotNull Listener l, @NotNull Event e) throws EventException {
            if (!(e instanceof PlayerDeathEvent pd)) {
                original.callEvent(e);
                return;
            }

            boolean beforeKeepInventory = safeGetKeepInventory(pd, false);
            boolean beforeKeepLevel = safeGetKeepLevel(pd, false);

            original.callEvent(e);

            boolean afterKeepInventory = safeGetKeepInventory(pd, beforeKeepInventory);
            boolean afterKeepLevel = safeGetKeepLevel(pd, beforeKeepLevel);

            if (!beforeKeepInventory && afterKeepInventory) {
                plugin.debugMessage(
                        "[KeepInventoryDetector] Keep Inventory was allowed by plugin "
                                + owner.getName() + " v." + owner.getDescription().getVersion()
                                + " with priority " + priority
                                + ". Graves will not spawn in this world without using our keepInventory bypass permission or editing "
                                + owner.getName()
                                + "'s configuration. If there is no way to disable keepInventory through configuration or permission, "
                                + "contact " + owner.getName()
                                + "'s plugin author(s) to suggest a configuration option or permission.",
                        2
                );
            }

            if (!beforeKeepLevel && afterKeepLevel) {
                plugin.debugMessage(
                        "[KeepInventoryDetector] Keep Experience Level was allowed by plugin "
                                + owner.getName() + " v." + owner.getDescription().getVersion()
                                + " with priority " + priority
                                + ". Experience levels will not be dropped for Graves while this is enabled, unless using a bypass permission "
                                + "or editing " + owner.getName()
                                + "'s configuration. If there is no way to disable keep experience through configuration or permission, "
                                + "contact " + owner.getName()
                                + "'s plugin author(s) to suggest a configuration option or permission.",
                        2
                );
            }
        }
    }

    private static boolean safeGetKeepInventory(PlayerDeathEvent e, boolean fallback) {
        try {
            return e.getKeepInventory();
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static boolean safeGetKeepLevel(PlayerDeathEvent e, boolean fallback) {
        try {
            return e.getKeepLevel();
        } catch (Throwable ignored) {
            return fallback;
        }
    }
}
