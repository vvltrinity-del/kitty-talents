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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.Equippable;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Cat-shaped versions of real armor textures for Minecraft 26.3, so modded armor and resource-pack retextures show on
 * a Talented Cat instead of falling back to the plain iron cat texture.
 * <p>
 * Reads the item's {@link DataComponents#EQUIPPABLE} asset via {@link EquipmentAssetManager}, remaps each humanoid
 * layer onto the cat's armor shells with {@link CatArmorUvRemap}, and uploads the result as a {@link DynamicTexture}.
 * Results are cached until the next resource reload (F3+T or a pack change).
 */
public final class CatArmorTextures {
    private CatArmorTextures() {}

    /** Packs whose files count as "not retextured": the game itself and mod jars. */
    private static final Set<String> BUILT_IN_PACKS = Set.of("vanilla", "mod_resources", "fabric");

    private static final Map<Identifier, Optional<Remapped>> REMAPPED = new HashMap<>();
    private static final Map<Identifier, Boolean> PACK_OVERRIDES = new HashMap<>();

    @Nullable
    private static EquipmentAssetManager equipmentAssets;

    private record Remapped(Identifier texture, int partMask) {}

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
                .map(id -> !BUILT_IN_PACKS.contains(id) && !id.startsWith("mod:") && !id.startsWith("mod/"))
                .orElse(false));
    }

    /**
     * The cat-layout copy of {@code humanoidTexture}, or empty when the file is missing, unreadable, or has nothing
     * painted where the cat part for {@code slot} would take its pixels.
     */
    public static Optional<Identifier> catTexture(Identifier humanoidTexture, EquipmentSlot slot) {
        Optional<Remapped> remapped = REMAPPED.computeIfAbsent(humanoidTexture, CatArmorTextures::build);
        int needed = switch (slot) {
            case HEAD -> CatArmorUvRemap.PART_HEAD;
            case CHEST -> CatArmorUvRemap.PART_BODY;
            case LEGS -> CatArmorUvRemap.PART_HIND_LEGS;
            default -> CatArmorUvRemap.PART_FRONT_LEGS;
        };
        return remapped.filter(r -> (r.partMask() & needed) != 0).map(Remapped::texture);
    }

    private static Optional<Remapped> build(Identifier source) {
        Minecraft mc = Minecraft.getInstance();
        Optional<Resource> resource = mc.getResourceManager().getResource(source);
        if (resource.isEmpty()) return Optional.empty();
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            int w = image.getWidth(), h = image.getHeight();
            int[] pixels = image.getPixelsABGR();
            CatArmorUvRemap.Result result = CatArmorUvRemap.remap(pixels, w, h);
            if (result.partMask() == 0) return Optional.empty();

            NativeImage out = new NativeImage(NativeImage.Format.RGBA, result.width(), result.height(), true);
            for (int y = 0; y < result.height(); y++) {
                for (int x = 0; x < result.width(); x++) {
                    out.setPixelABGR(x, y, result.pixels()[y * result.width() + x]);
                }
            }
            Identifier id = Identifier.fromNamespaceAndPath(KittyTalents.MODID,
                    "cat_armor_remap/" + source.getNamespace() + "/" + source.getPath());
            String label = id.toString();
            mc.getTextureManager().register(id, new DynamicTexture(() -> label, out));
            return Optional.of(new Remapped(id, result.partMask()));
        } catch (Exception e) {
            KittyTalents.LOGGER.warn("Could not adapt armor texture {} for cats: {}", source, e.toString());
            return Optional.empty();
        }
    }

    /** Drops every generated texture; they are rebuilt from the new resources on next use. */
    public static void clear() {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        for (Optional<Remapped> r : REMAPPED.values()) r.ifPresent(x -> textures.release(x.texture()));
        REMAPPED.clear();
        PACK_OVERRIDES.clear();
    }

    /** Registered on client reload: resource packs changed, so cached cat textures may be stale. */
    public static final ResourceManagerReloadListener RELOAD_LISTENER = (ResourceManager manager) -> clear();
}
