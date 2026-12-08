package dev.rippanda12.skyemi.emi;

import net.minecraft.client.Minecraft;

import java.lang.reflect.Method;

/** SkyStorage (optional), by reflection: the title of a storage page it has open behind its terminal. */
final class SkyStorageBridge {
    private static boolean tried;
    private static Method menu, title;

    private SkyStorageBridge() {}

    /** Title of the player's open menu if SkyStorage opened it hidden, else null. */
    static String hiddenTitle(Minecraft mc) {
        if (mc.player == null || mc.player.containerMenu == mc.player.inventoryMenu) return null;
        if (!tried) {
            tried = true;
            try {
                Class<?> c = Class.forName("dev.rippanda12.skystorage.MenuTracker");
                menu = c.getMethod("menu");
                title = c.getMethod("title");
            } catch (ReflectiveOperationException | LinkageError e) {
                menu = title = null;
            }
        }
        if (menu == null) return null;
        try {
            return menu.invoke(null) == mc.player.containerMenu ? (String) title.invoke(null) : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
