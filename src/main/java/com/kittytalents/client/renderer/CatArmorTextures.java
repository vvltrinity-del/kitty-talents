package com.kittytalents.client.renderer;

import com.kittytalents.KittyTalents;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.Equippable;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Generated cat armor textures, so modded armor and resource-pack retextures show on a Talented Cat in their own
 * colours instead of falling back to the plain iron cat texture.
 * <p>
 * Reads the item's {@link DataComponents#EQUIPPABLE} asset via {@link EquipmentAssetManager}, applies the colours of its
 * texture to the hand-made iron cat texture with {@link CatArmorRecolor}, and uploads the result as a
 * {@link DynamicTexture}. Results are cached until the next resource reload (F3+T or a pack change).
 */
public final class CatArmorTextures {
    private CatArmorTextures() {}

    /** Packs whose files count as "not retextured": the game itself and mod jars. */
    private static final Set<String> BUILT_IN_PACKS = Set.of("vanilla", "mod_resources", "fabric");

    private static final Map<Identifier, Optional<Generated>> GENERATED = new HashMap<>();
    private static final Map<Identifier, Boolean> PACK_OVERRIDES = new HashMap<>();

    @Nullable
    private static EquipmentAssetManager equipmentAssets;

    private record Generated(Identifier texture) {}

    public static void setEquipmentAssets(EquipmentAssetManager assets) {
        equipmentAssets = assets;
    }

    /** Returns the client equipment layers for this armor piece and slot (empty if not equippable or unavailable). */
    public static List<EquipmentClientInfo.Layer> getLayers(ItemStack stack, EquipmentSlot slot) {
        if (equipmentAssets == null) return List.of();
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null) return List.of();
        Optional<ResourceKey<EquipmentAsset>> assetId = equippable.assetId();
        if (assetId.isEmpty()) return List.of();
        EquipmentClientInfo.LayerType layerType = slot == EquipmentSlot.LEGS
                ? EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS
                : EquipmentClientInfo.LayerType.HUMANOID;
        return equipmentAssets.get(assetId.get()).getLayers(layerType);
    }

    public static EquipmentClientInfo.LayerType layerType(EquipmentSlot slot) {
        return slot == EquipmentSlot.LEGS
                ? EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS
                : EquipmentClientInfo.LayerType.HUMANOID;
    }

    /** True when the file at {@code loc} comes from a resource pack (or server pack) rather than the game or a mod jar. */
    public static boolean isPackOverride(Identifier loc) {
        return PACK_OVERRIDES.computeIfAbsent(loc, l -> Minecraft.getInstance().getResourceManager().getResource(l)
                .map(Resource::sourcePackId)
                .map(id -> isRetexturePack(id, id2 -> net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(id2)))
                .orElse(false));
    }

    /**
     * Whether a pack with this id retextures things, rather than being the game or a mod's own files. Fabric names a
     * mod's pack after the mod ({@code isMod}); an optional resource pack bundled in a mod has a path in its id.
     */
    public static boolean isRetexturePack(String id, Predicate<String> isMod) {
        return !BUILT_IN_PACKS.contains(id) && !isMod.test(id);
    }

    /**
     * The colour (ARGB) the player's armor layer tints this layer with: the dye, the layer's own undyed colour, white,
     * or 0 when it skips the layer (as {@code EquipmentLayerRenderer}).
     */
    public static int tint(EquipmentClientInfo.Layer layer, ItemStack stack) {
        if (layer.dyeable().isEmpty()) return -1;
        int dye = DyedItemColor.getOrDefault(stack, 0);
        return dye != 0 ? dye : layer.dyeable().get().colorWhenUndyed().map(ARGB::opaque).orElse(0);
    }

    /** The hand-made cat texture that generated ones are recoloured from (a resource pack may replace it). */
    static final Identifier TEMPLATE = Identifier.fromNamespaceAndPath(KittyTalents.MODID, "textures/models/armor/cat_armor_iron.png");

    /**
     * A cat armor texture in the colours of {@code humanoidTexture} ({@link CatArmorRecolor}), or empty when that file
     * is missing, unreadable or fully transparent. Callers then fall back to the built-in cat textures.
     */
    public static Optional<Identifier> catTexture(Identifier humanoidTexture) {
        return GENERATED.computeIfAbsent(humanoidTexture, CatArmorTextures::build).map(Generated::texture);
    }

    private static Optional<Generated> build(Identifier source) {
        Minecraft mc = Minecraft.getInstance();
        try {
            int[] sourcePixels = read(mc.getResourceManager(), source, null);
            if (sourcePixels == null) return Optional.empty();
            CatArmorRecolor.Palette palette = CatArmorRecolor.palette(sourcePixels);
            if (palette == null) return Optional.empty();

            int[] size = new int[2];
            int[] template = read(mc.getResourceManager(), TEMPLATE, size);
            if (template == null) return Optional.empty();
            int[] pixels = CatArmorRecolor.recolor(template, palette);

            NativeImage out = new NativeImage(NativeImage.Format.RGBA, size[0], size[1], true);
            for (int y = 0; y < size[1]; y++) {
                for (int x = 0; x < size[0]; x++) out.setPixelABGR(x, y, pixels[y * size[0] + x]);
            }
            Identifier id = Identifier.fromNamespaceAndPath(KittyTalents.MODID,
                    "cat_armor_generated/" + source.getNamespace() + "/" + source.getPath());
            String label = id.toString();
            mc.getTextureManager().register(id, new DynamicTexture(() -> label, out));
            return Optional.of(new Generated(id));
        } catch (Exception e) {
            KittyTalents.LOGGER.warn("Could not make a cat armor texture from {}: {}", source, e.toString());
            return Optional.empty();
        }
    }

    /** Pixels of a texture (ABGR, row-major), or null if it does not exist. {@code size} receives width and height. */
    @Nullable
    private static int[] read(ResourceManager manager, Identifier loc, @Nullable int[] size) throws java.io.IOException {
        Optional<Resource> resource = manager.getResource(loc);
        if (resource.isEmpty()) return null;
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            if (size != null) {
                size[0] = image.getWidth();
                size[1] = image.getHeight();
            }
            return image.getPixelsABGR();
        }
    }

    /** Drops every generated texture; they are rebuilt from the new resources on next use. */
    public static void clear() {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        for (Optional<Generated> r : GENERATED.values()) r.ifPresent(x -> textures.release(x.texture()));
        GENERATED.clear();
        PACK_OVERRIDES.clear();
    }

    /** Registered on client reload: resource packs changed, so cached cat textures may be stale. */
    public static final ResourceManagerReloadListener RELOAD_LISTENER = (ResourceManager manager) -> clear();
}
