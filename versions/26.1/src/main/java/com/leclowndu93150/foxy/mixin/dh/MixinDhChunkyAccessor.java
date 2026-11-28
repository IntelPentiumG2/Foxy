package com.leclowndu93150.foxy.mixin.dh;

import org.popcraft.chunky.ChunkyProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

/**
 * Keeps Distant Horizons from binding to Chunky before Chunky runs.
 *
 * <p>DH binds its Chunky listener on the first chunk it sees, and on a client that is a chunk received from a
 * server. Chunky only starts with a server of its own, so {@code ChunkyProvider.get()} throws, the throw escapes
 * the chunk packet handler and the client leaves with "Network Protocol Error" on its first join after launch.
 * Without Chunky running, the bind is skipped and DH's {@code listenerBound} flag is cleared so it tries again later
 * (for example once a singleplayer world starts Chunky).
 */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.neoforge.wrappers.modAccessor.ChunkyAccessor", remap = false)
public abstract class MixinDhChunkyAccessor {
    @Inject(method = "bindOnGenerationProgressEvent", at = @At("HEAD"), cancellable = true)
    private void foxy$onlyWhileChunkyRuns(CallbackInfo ci) {
        try {
            ChunkyProvider.get();
        } catch (IllegalStateException notRunning) {
            ci.cancel();
            try {
                Field bound = getClass().getSuperclass().getDeclaredField("listenerBound");
                bound.setAccessible(true);
                bound.setBoolean(this, false);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // shortcut: without the flag reset DH never binds Chunky this session; only pausing its generator during a Chunky run is lost
            }
        }
    }
}
