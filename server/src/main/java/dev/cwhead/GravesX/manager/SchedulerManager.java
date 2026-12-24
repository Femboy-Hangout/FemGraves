package dev.cwhead.GravesX.manager;

import me.croabeast.scheduler.GlobalScheduler;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;

/**
 * Fire-and-forget scheduler wrapper around {@link GlobalScheduler}.
 */
public interface SchedulerManager extends GlobalScheduler {

    /**
     * Returns the backing {@link GlobalScheduler}.
     *
     * @return scheduler instance
     */
    @NotNull GlobalScheduler getScheduler();

    /**
     * Returns the owning {@link Plugin}.
     *
     * @return plugin instance
     */
    @NotNull Plugin getPlugin();

    /**
     * Creates a scheduler manager for the given plugin.
     *
     * @param plugin owning plugin
     * @return scheduler manager
     */
    static @NotNull SchedulerManager create(@NotNull Plugin plugin) {
        GlobalScheduler scheduler = GlobalScheduler.getScheduler(plugin);
        return (SchedulerManager) Proxy.newProxyInstance(SchedulerManager.class.getClassLoader(), new Class<?>[]{SchedulerManager.class}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == SchedulerManager.class) {
                return method.getName().equals("getPlugin") ? plugin : scheduler;
            }
            if (method.getName().equals("equals")) return proxy == args[0];
            try {
                return method.invoke(scheduler, args);
            } catch (InvocationTargetException e) {
                throw e.getCause(); // Callers see the scheduler's own exception
            }
        });
    }
}