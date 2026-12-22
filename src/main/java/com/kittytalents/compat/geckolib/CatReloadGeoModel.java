package com.kittytalents.compat.geckolib;

import com.kittytalents.KittyTalents;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/**
 * GeckoLib 4 {@link GeoModel} referencing Kitty Talents' Blockbench/Bedrock skeletal reload rig
 * (`geo/cat_reload_rig.geo.json`), keyframed reload timeline (`animations/cat_reload_rig.animation.json`),
 * and 3D tactical magazine texture (`textures/entity/cat_reload_mag.png`).
 */
public final class CatReloadGeoModel extends GeoModel<CatReloadAnimatable> {
    public static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID, "geo/cat_reload_rig.geo.json");
    public static final ResourceLocation ANIMATION =
            ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID, "animations/cat_reload_rig.animation.json");
    public static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID, "textures/entity/cat_reload_mag.png");

    @Override
    public ResourceLocation getModelResource(CatReloadAnimatable animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CatReloadAnimatable animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(CatReloadAnimatable animatable) {
        return ANIMATION;
    }
}
