package com.leclowndu93150.foxy;

import com.leclowndu93150.foxy.fabricstub.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import com.leclowndu93150.foxy.loader.FoxyCache;
import com.leclowndu93150.foxy.loader.FoxyConfigScreens;
import com.leclowndu93150.foxy.loader.FoxyEntrypoints;
import com.leclowndu93150.foxy.loader.FoxyFabricApi;
import com.mojang.brigadier.CommandDispatcher;
import me.cortex.voxy.client.DebugEntries;
import me.cortex.voxy.commonImpl.VoxyCommon;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod("foxy")
public class FoxyNeoForge {
    /**
     * Whether Voxy's jar is installed. Foxy also bridges other Fabric mods (Voxy SeedGen, Chunky's ingest) and runs on
     * servers without Voxy; with Voxy disabled (Distant Horizons instead) its client setup used to die on
     * NoClassDefFoundError: me/cortex/voxy/client/DebugEntries. Looked up without initialising the class.
     */
    static final boolean VOXY = voxyPresent();

    private static boolean voxyPresent() {
        try {
            Class.forName("me.cortex.voxy.commonImpl.VoxyCommon", false, FoxyNeoForge.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }


    public FoxyNeoForge(IEventBus modBus) {
        // Before any Voxy code runs, so RocksDB never falls back to a fresh copy in /tmp.
        FoxyCache.preloadRocksDbNatives();
        FoxyFabricApi.init(modBus);
        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onClientSetup);
        NeoForge.EVENT_BUS.addListener(this::onRegisterClientCommands);
    }

    /**
     * Fabric runs a mod's initializers from inside the {@code Minecraft} constructor, so they may
     * touch {@code Minecraft.getInstance()}. NeoForge constructs mods before that instance exists,
     * so the entrypoints wait for common setup — the first mod bus event of the loading phase that
     * runs once the game is up, and still ahead of {@code RegisterPayloadHandlersEvent}, which
     * needs the payload types the entrypoints register. Enqueued so they run on the main thread,
     * as they do on Fabric.
     */
    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(FoxyEntrypoints::invokeAll);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        if (VOXY) DebugEntries.init();
        FoxyConfigScreens.registerAll();
    }

    /**
     * The Fabric trees go in first: Voxy registers a {@code /voxy} of its own there, and Brigadier
     * merges same-named nodes with the later registration's executor winning, so
     * {@link FoxyCommands} keeps the ones it reimplements.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        ClientCommandRegistrationCallback.EVENT.invoke(
                l -> l.register((CommandDispatcher) event.getDispatcher(), event.getBuildContext()));
        if (VOXY && VoxyCommon.isAvailable()) {
            FoxyCommands.register(event.getDispatcher());
        }
    }
}
