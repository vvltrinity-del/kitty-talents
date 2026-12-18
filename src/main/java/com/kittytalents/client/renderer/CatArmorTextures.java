package com.kittytalents.client.renderer;

import com.kittytalents.KittyTalents;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Cat-shaped versions of real armor textures, so modded armor and resource-pack retextures show on a Talented Cat
 * instead of falling back to the plain iron cat texture.
 * <p>
 * The item's own armor texture is found the way the player's armor layer finds it (material name, then Forge's
 * {@code Item#getArmorTexture} hook), read once, remapped by {@link CatArmorUvRemap} and uploaded as a dynamic
 * texture. Results are cached until the next resource reload (F3+T or a pack change).
 */
public final class CatArmorTextures {
    private CatArmorTextures() {}

    /** Packs whose files count as "not retextured": the game itself and mod jars. */
    private static final Set<String> BUILT_IN_PACKS = Set.of("vanilla", "mod_resources");

    private static final Map<ResourceLocation, Optional<Remapped>> REMAPPED = new HashMap<>();
    private static final Map<ResourceLocation, Boolean> PACK_OVERRIDES = new HashMap<>();

    private record Remapped(ResourceLocation texture, int partMask) {}

    /**
     * The path the player's armor layer would use for this piece (HumanoidArmorLayer#getArmorResource), after Forge's
     * per-item override. {@code type} is null for the base layer or "overlay" for the dyeable overlay.
     */
    public static ResourceLocation humanoidTexture(Entity entity, ItemStack stack, EquipmentSlot slot, @Nullable String type) {
        String path = defaultHumanoidPath(stack, slot, type);
        String resolved = net.minecraftforge.client.ForgeHooksClient.getArmorTexture(entity, stack, path, slot, type);
        ResourceLocation loc = ResourceLocation.tryParse(resolved == null ? path : resolved);
        return loc != null ? loc : new ResourceLocation(path);
    }

    /** Whether Forge's per-item hook pointed this piece somewhere other than its material's standard texture. */
    public static boolean itemOverridesTexture(Entity entity, ItemStack stack, EquipmentSlot slot, @Nullable String type) {
        ResourceLocation standard = ResourceLocation.tryParse(defaultHumanoidPath(stack, slot, type));
        return standard != null && !standard.equals(humanoidTexture(entity, stack, slot, type));
    }

    private static String defaultHumanoidPath(ItemStack stack, EquipmentSlot slot, @Nullable String type) {
        String material = stack.getItem() instanceof ArmorItem armor ? armor.getMaterial().getName() : "";
        String domain = "minecraft";
        int idx = material.indexOf(':');
        if (idx != -1) {
            domain = material.substring(0, idx);
            material = material.substring(idx + 1);
        }
        return String.format(Locale.ROOT, "%s:textures/models/armor/%s_layer_%d%s.png", domain, material,
                slot == EquipmentSlot.LEGS ? 2 : 1, type == null ? "" : "_" + type);
    }

    /** True when the file at {@code loc} comes from a resource pack (or server pack) rather than the game or a mod jar. */
    public static boolean isPackOverride(ResourceLocation loc) {
        return PACK_OVERRIDES.computeIfAbsent(loc, l -> Minecraft.getInstance().getResourceManager().getResource(l)
                .map(Resource::sourcePackId)
                .map(id -> !BUILT_IN_PACKS.contains(id) && !id.startsWith("mod:") && !id.startsWith("mod/"))
                .orElse(false));
    }

    /**
     * The cat-layout copy of {@code humanoidTexture}, or empty when the file is missing, unreadable, or has nothing
     * painted where the cat part for {@code slot} would take its pixels (e.g. a GeckoLib armor texture that does not
     * use the humanoid layout at all). Callers then fall back to the built-in cat textures.
     */
    public static Optional<ResourceLocation> catTexture(ResourceLocation humanoidTexture, EquipmentSlot slot) {
        Optional<Remapped> remapped = REMAPPED.computeIfAbsent(humanoidTexture, CatArmorTextures::build);
        int needed = switch (slot) {
            case HEAD -> CatArmorUvRemap.PART_HEAD;
            case CHEST -> CatArmorUvRemap.PART_BODY;
            case LEGS -> CatArmorUvRemap.PART_HIND_LEGS;
            default -> CatArmorUvRemap.PART_FRONT_LEGS;
        };
        return remapped.filter(r -> (r.partMask() & needed) != 0).map(Remapped::texture);
    }

    private static Optional<Remapped> build(ResourceLocation source) {
        Minecraft mc = Minecraft.getInstance();
        Optional<Resource> resource = mc.getResourceManager().getResource(source);
        if (resource.isEmpty()) return Optional.empty();
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(NativeImage.Format.RGBA, in)) {
            int w = image.getWidth(), h = image.getHeight();
            int[] pixels = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) pixels[y * w + x] = image.getPixelRGBA(x, y);
            }
            CatArmorUvRemap.Result result = CatArmorUvRemap.remap(pixels, w, h);
            if (result.partMask() == 0) return Optional.empty();

            NativeImage out = new NativeImage(NativeImage.Format.RGBA, result.width(), result.height(), true);
            for (int y = 0; y < result.height(); y++) {
                for (int x = 0; x < result.width(); x++) out.setPixelRGBA(x, y, result.pixels()[y * result.width() + x]);
            }
            ResourceLocation id = new ResourceLocation(KittyTalents.MODID,
                    "cat_armor_remap/" + source.getNamespace() + "/" + source.getPath());
            mc.getTextureManager().register(id, new DynamicTexture(out));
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

    /** Registered in ClientModEvents: resource packs changed, so cached cat textures may be stale. */
    public static final ResourceManagerReloadListener RELOAD_LISTENER = (ResourceManager manager) -> clear();
}
