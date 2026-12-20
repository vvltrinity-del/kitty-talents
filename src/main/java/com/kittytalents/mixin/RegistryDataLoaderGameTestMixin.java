package com.kittytalents.mixin;

import com.kittytalents.test.FabricGameTestRegistration;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryLoadTask;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Map;

/**
 * Adds the Kitty Talents game test instances once the datapack registries have loaded and before they are frozen
 * (game test servers only). Same injection point as Fabric API's own gametest mixin.
 */
@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderGameTestMixin {
    @Inject(method = "lambda$load$2", at = @At("HEAD"))
    private static void kittytalents$addGameTests(List<RegistryLoadTask<?>> loadTasks, Map<ResourceKey<?>, Exception> loadingErrors,
                                                  Void unused, CallbackInfoReturnable<RegistryAccess.Frozen> cir) {
        FabricGameTestRegistration.registerDynamicEntries(loadTasks);
    }
}
