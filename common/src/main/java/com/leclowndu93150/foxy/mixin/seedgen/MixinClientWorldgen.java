package com.leclowndu93150.foxy.mixin.seedgen;

import com.leclowndu93150.foxy.mixin.PathPackResourcesAccessor;
import net.minecraft.SharedConstants;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.fml.loading.FMLPaths;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.neoforged.neoforge.registries.DataPackRegistriesHooks;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Opens each mod's data the way the game does, overlays included, when Voxy SeedGen reads worldgen on the client.
 *
 * <p>SeedGen wraps every mod root in a bare {@code PathPackResources}, which reads only the root's {@code data/}.
 * Mods that keep their current-format files in a {@code pack.mcmeta} overlay (Amplified Nether's
 * {@code 26-1-overlay}) then hand it their old-format files, one of which (a {@code minecraft:random_patch}
 * feature 26.1 removed) fails the whole registry load. SeedGen falls back to vanilla's worldgen, reports no mods
 * to the server, and the server refuses to share its seed. Reopening the root with the overlays the current data
 * format selects gives SeedGen the same files the server loads.
 *
 * <p>SeedGen also asks Fabric API for mods' own datapack registries and, finding none on NeoForge, reads vanilla's
 * alone. Lithostitched's density functions name its {@code lithostitched:fast_noise_config} registry, so they failed
 * too. NeoForge lists those registries in {@code DataPackRegistriesHooks}; they are added to SeedGen's list.
 *
 * <p>NeoForge already puts the mods' data and their built-in packs (Tectonic's terrain, DT Terralith's tree fixes) in
 * SeedGen's pack repository. SeedGen then appended every mod root again on top, so the raw files overrode those built-in
 * packs and the result differed from the server's. The raw roots now go just above vanilla, under the repository's
 * mod packs. The server's KubeJS data ({@code kubejs/data}, same in every copy of the pack) is added on top.
 */
@Mixin(targets = "mobius.voxyseedgen.terrain.ClientWorldgen", remap = false)
public abstract class MixinClientWorldgen {
    @Redirect(method = "addModData", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private static boolean foxy$belowModPacks(List<Object> packs, Object pack) {
        int at = 0;
        for (int i = 0; i < packs.size(); i++) {
            if (packs.get(i) instanceof PackResources resources && "vanilla".equals(resources.packId())) at = i + 1;
        }
        while (at < packs.size() && packs.get(at) instanceof PackResources resources && resources.packId().startsWith("voxyseedgen/")) at++;
        packs.add(at, foxy$withOverlays(pack));
        return true;
    }

    @Unique
    private static Object foxy$withOverlays(Object pack) {
        if (!(pack instanceof PathPackResources resources)) return pack;
        Path root = ((PathPackResourcesAccessor) resources).foxy$root();
        Pack.ResourcesSupplier supplier = new PathPackResources.PathResourcesSupplier(root);
        Pack.Metadata meta = Pack.readPackMetadata(resources.location(), supplier,
                SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA), PackType.SERVER_DATA);
        if (meta == null || meta.overlays().isEmpty()) return pack;
        resources.close();
        return supplier.openFull(resources.location(), meta);
    }

    @Inject(method = "addLooseData", at = @At("HEAD"))
    private static void foxy$withKubeJsData(List<PackResources> packs, List<String> names, CallbackInfoReturnable<Integer> cir) {
        Path kubejs = FMLPaths.GAMEDIR.get().resolve("kubejs");
        if (!Files.isDirectory(kubejs.resolve("data"))) return;
        packs.add(new PathPackResources(new PackLocationInfo("foxy/kubejs", Component.literal("KubeJS data"),
                PackSource.BUILT_IN, Optional.empty()), kubejs));
    }

    @Inject(method = "dynamicRegistries", at = @At("RETURN"), cancellable = true)
    private static void foxy$withModRegistries(boolean all, CallbackInfoReturnable<List<RegistryDataLoader.RegistryData<?>>> cir) {
        List<RegistryDataLoader.RegistryData<?>> list = new ArrayList<>(cir.getReturnValue());
        Set<Object> keys = new HashSet<>();
        list.forEach(data -> keys.add(data.key()));
        for (RegistryDataLoader.RegistryData<?> data : DataPackRegistriesHooks.getDataPackRegistries()) {
            if (keys.add(data.key())) list.add(data);
        }
        cir.setReturnValue(list);
    }
}
