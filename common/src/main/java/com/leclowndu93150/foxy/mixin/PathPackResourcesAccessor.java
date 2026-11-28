package com.leclowndu93150.foxy.mixin;

import net.minecraft.server.packs.PathPackResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.nio.file.Path;

/** Lets {@code MixinClientWorldgen} reopen a mod root SeedGen opened, this time with its overlays. */
@Mixin(PathPackResources.class)
public interface PathPackResourcesAccessor {
    @Accessor("root")
    Path foxy$root();
}
