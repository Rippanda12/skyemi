package dev.rippanda12.skyemi;

import dev.rippanda12.skyemi.data.SkyData;
import dev.rippanda12.skyemi.emi.SkyCraftFallback;
import dev.rippanda12.skyemi.emi.SkyCraftTreeButton;
import dev.rippanda12.skyemi.emi.SkyEmiState;
import dev.rippanda12.skyemi.emi.SkyItemTracker;
import dev.rippanda12.skyemi.emi.ShardsmithBridge;
import dev.rippanda12.skyemi.emi.SkyWikiKey;
import dev.rippanda12.skyemi.emi.cache.SidebarCache;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client entrypoint: starts the repo load and wires up the EMI-side features. */
public final class SkyEmi implements ClientModInitializer {
    public static final String MOD_ID = "skyemi";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** True once the NEU repo has been read. */
    public static boolean isDataReady() {
        return SkyData.ready();
    }

    private static int listTags(net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource src, String filter) {
        var all = dev.rippanda12.skyemi.emi.SkyTags.all();
        if (all.isEmpty()) {
            src.sendFeedback(net.minecraft.network.chat.Component.literal("SkyEMI tags aren't loaded yet (join SkyBlock first)."));
            return 0;
        }
        String f = filter.toLowerCase(java.util.Locale.ROOT).replaceFirst("^#", "");
        StringBuilder line = new StringBuilder();
        int n = 0;
        for (var e : all.entrySet()) {
            if (!f.isEmpty() && !e.getKey().contains(f)) continue;
            n++;
            line.append("§b#").append(e.getKey()).append(" §8").append(e.getValue()).append("§7, ");
        }
        src.sendFeedback(net.minecraft.network.chat.Component.literal("§6SkyEMI tags (" + n + "): " + (n == 0 ? "none" : line.substring(0, line.length() - 4))));
        return n;
    }

    @Override
    public void onInitializeClient() {
        UpdateChecker.register();
        ShardsmithBridge.install();
        SkyItemTracker.init();
        SkyWikiKey.init();
        SkyCraftFallback.init();
        SkyCraftTreeButton.init();
        ClientTickEvents.END_CLIENT_TICK.register(SkyEmiState::tick);
        // /skyemi tags [filter]: every tag usable as #tag in EMI's search, with item counts.
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((d, ctx) -> d.register(
                net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("skyemi")
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("tags")
                                .executes(c -> listTags(c.getSource(), ""))
                                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument("filter",
                                                com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                        .executes(c -> listTags(c.getSource(),
                                                com.mojang.brigadier.arguments.StringArgumentType.getString(c, "filter")))))));
        SidebarCache.register();

        SkyData.load().whenComplete((index, error) -> Minecraft.getInstance().execute(() -> {
            if (index != null) {
                LOGGER.info("SkyBlock data ready: {} items", index.size());
                SkyEmiState.onDataReady();
            }
        }));

        // Item components are bound only once a server's registries arrive, so the EMI
        // build starts on the first join (behind the loading screen; see SkyEmiState).
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> SkyEmiState.onWorldJoined());
    }
}
