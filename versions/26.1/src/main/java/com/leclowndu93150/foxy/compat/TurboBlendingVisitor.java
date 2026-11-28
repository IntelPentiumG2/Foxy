package com.leclowndu93150.foxy.compat;

import com.ishland.c2me.opts.dfc.common.ducks.IBlendingAwareVisitor;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * A Turbo for Distant Horizons visitor as C2ME sees it: one that asks for the uncompiled density functions.
 *
 * <p>Turbo rebuilds the noise router through {@code mapAll} with its own visitors, which insert Turbo's column caches
 * and probes. C2ME's compiled functions answer {@code mapAll} by compiling the result again and cast every cache to
 * their own cache type, so Turbo failed with a ClassCastException and left the world to Distant Horizons. A visitor
 * that reports blending gets C2ME's uncompiled fallback mapped instead; Turbo caches per column itself.
 */
public record TurboBlendingVisitor(DensityFunction.Visitor turbo) implements DensityFunction.Visitor, IBlendingAwareVisitor {
    public static DensityFunction.Visitor wrap(DensityFunction.Visitor visitor) {
        return visitor.getClass().getName().startsWith("com.pockyl.dhturbo.") ? new TurboBlendingVisitor(visitor) : visitor;
    }

    @Override
    public DensityFunction apply(DensityFunction function) {
        return turbo.apply(function);
    }

    @Override
    public DensityFunction.NoiseHolder visitNoise(DensityFunction.NoiseHolder noise) {
        return turbo.visitNoise(noise);
    }

    @Override
    public boolean c2me$isBlendingEnabled() {
        return true;
    }
}
