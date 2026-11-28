package com.leclowndu93150.foxy.mixin.dh;

import com.leclowndu93150.foxy.compat.TurboBlendingVisitor;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hands Turbo for Distant Horizons' visitors to C2ME as blending visitors; see {@link TurboBlendingVisitor}. */
@Pseudo
@Mixin(targets = {"com.ishland.c2me.opts.dfc.common.gen.jvm.CompiledDensityFunction",
        "com.ishland.c2me.opts.dfc.common.gen.jvm.SubCompiledDensityFunction"}, remap = false)
public abstract class MixinCompiledDensityFunction {
    @ModifyVariable(method = "mapAll", at = @At("HEAD"), argsOnly = true)
    private DensityFunction.Visitor foxy$turboAsBlending(DensityFunction.Visitor visitor) {
        return TurboBlendingVisitor.wrap(visitor);
    }
}
