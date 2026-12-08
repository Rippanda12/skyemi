package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.SkyEmi;
/**
 * Load state shared with mixins. Deliberately has no static Minecraft/EMI objects:
 * mixins can query it very early (e.g. Quick Play disconnect during startup), before
 * item components are bound, so touching items here would crash the game.
 */
public final class SkyEmiState {

    private static volatile boolean loadedWithData;

    private SkyEmiState() {
    }

    public static boolean isLoadedWithData() {
        return loadedWithData;
    }

    /**
     * True when our own load owns EMI: either finished with data, or the early title-screen
     * load is in progress. Server-driven reloads would restart it from scratch, so they're
     * ignored then. If that load errored, EMI may reload normally again.
     */
    public static boolean ownsReload() {
        if (loadedWithData) return true;
        return reloadRequested && dev.emi.emi.runtime.EmiReloadManager.getStatus() != -1;
    }

    private static volatile boolean worldJoined;
    private static volatile boolean dataReady;
    private static volatile boolean reloadRequested;

    /** Called on joining a server: item components are bound from then on. */
    public static void onWorldJoined() {
        worldJoined = true;
        tryEarlyReload();
    }

    /** Called (render thread) when SkyBlock data is ready. */
    public static void onDataReady() {
        dataReady = true;
        tryEarlyReload();
    }

    static synchronized void tryEarlyReload() {
        if (loadedWithData || reloadRequested || !worldJoined || !dataReady) return;
        reloadRequested = true;
        selfCall = true;
        try {
            dev.emi.emi.runtime.EmiReloadManager.reload();
        } finally {
            selfCall = false;
        }
    }

    static void markLoadedWithData() {
        loadedWithData = true;
    }

    private static volatile boolean recovering;
    private static int emptyTicks;

    private static volatile boolean selfCall;

    /** True while we are the ones asking EMI to reload (guards let it through). */
    public static boolean recovering() {
        return recovering || selfCall;
    }

    public static boolean reloadThreadAlive() {
        try {
            var f = dev.emi.emi.runtime.EmiReloadManager.class.getDeclaredField("thread");
            f.setAccessible(true);
            Thread t = (Thread) f.get(null);
            return t != null && t.isAlive();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Safety net (client tick): if EMI ended up empty after we loaded (status 0, no load
     * running, in a world), reload once with the load-once guard lifted.
     */
    public static void tick(net.minecraft.client.Minecraft mc) {
        if (!loadedWithData || mc.level == null) { emptyTicks = 0; return; }
        if (recovering) {
            if (dev.emi.emi.runtime.EmiReloadManager.getStatus() != 1 && !reloadThreadAlive()) recovering = false;
            return;
        }
        if (dev.emi.emi.runtime.EmiReloadManager.getStatus() == 0 && !reloadThreadAlive()) {
            if (++emptyTicks < 40) return; // 2 s: let a transfer settle
            emptyTicks = 0;
            recovering = true;
            SkyEmi.LOGGER.warn("EMI lost its data; reloading SkyBlock recipes");
            dev.emi.emi.runtime.EmiReloadManager.reload();
        } else {
            emptyTicks = 0;
        }
    }
}
