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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Generated cat armor textures, so modded armor and resource-pack retextures show on a Talented Cat in their own
 * colours instead of falling back to the plain iron cat texture.
 * <p>
 * The item's own armor texture is found the way the player's armor layer finds it (material name, then Forge's
 * {@code Item#getArmorTexture} hook), read once, its colours applied to the hand-made iron cat texture by
 * {@link CatArmorRecolor}, and the result uploaded as a dynamic texture. Results are cached until the next resource reload (F3+T or a pack change).
 */
public final class CatArmorTextures {
    private CatArmorTextures() {}

    /** Packs whose files count as "not retextured": the game itself and mod jars. */
    private static final Set<String> BUILT_IN_PACKS = Set.of("vanilla", "mod_resources", "fabric");

    private static final Map<ResourceLocation, Optional<Generated>> REMAPPED = new HashMap<>();
    private static final Map<ResourceLocation, Boolean> PACK_OVERRIDES = new HashMap<>();

    private record Generated(ResourceLocation texture) {}

    /** The armor material's id, such as {@code minecraft:gold}, or "" for items that are not armor. */
    public static String materialName(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem armor
                ? armor.getMaterial().unwrapKey().map(k -> k.location().toString()).orElse("") : "";
    }

    /** The material's texture layer: the first one for {@code type} null, the second (leather's overlay) for "overlay". */
    @Nullable
    private static net.minecraft.world.item.ArmorMaterial.Layer layer(ItemStack stack, @Nullable String type) {
        if (!(stack.getItem() instanceof ArmorItem armor)) return null;
        var layers = armor.getMaterial().value().layers();
        int i = type == null ? 0 : 1;
        return i < layers.size() ? layers.get(i) : null;
    }

    /** The color (ARGB) the player's armor layer tints the base layer with: the dye, the item's own color, or white. */
    public static int tint(LivingEntity entity, ItemStack stack) {
        var layer = layer(stack, null);
        if (layer == null) return -1;
        var extensions = com.kittytalents.loader.neoforge.client.extensions.common.IClientItemExtensions.of(stack);
        int color = extensions.getArmorLayerTintColor(stack, entity, layer, 0, extensions.getDefaultDyeColor(stack));
        return color == 0 ? -1 : color; // 0 means "skip this layer" for a player; the cat has no other layer to show
    }

    /**
     * The texture the player's armor layer would use for this piece (HumanoidArmorLayer), after NeoForge's per-item
     * override. {@code type} is null for the base layer or "overlay" for the dyeable overlay.
     */
    public static ResourceLocation humanoidTexture(Entity entity, ItemStack stack, EquipmentSlot slot, @Nullable String type) {
        var layer = layer(stack, type);
        if (layer == null) return NO_TEXTURE;
        return com.kittytalents.loader.neoforge.client.ClientHooks.getArmorTexture(entity, stack, layer, slot == EquipmentSlot.LEGS, slot);
    }

    private static final ResourceLocation NO_TEXTURE = ResourceLocation.fromNamespaceAndPath("kittytalents", "none");

    /** Whether the per-item hook pointed this piece somewhere other than its material's standard texture. */
    public static boolean itemOverridesTexture(Entity entity, ItemStack stack, EquipmentSlot slot, @Nullable String type) {
        var layer = layer(stack, type);
        return layer != null && !layer.texture(slot == EquipmentSlot.LEGS).equals(humanoidTexture(entity, stack, slot, type));
    }

    /** True when the file at {@code loc} comes from a resource pack (or server pack) rather than the game or a mod jar. */
    public static boolean isPackOverride(ResourceLocation loc) {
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

    /** The hand-made cat texture that generated ones are recoloured from (a resource pack may replace it). */
    static final ResourceLocation TEMPLATE = ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID, "textures/models/armor/cat_armor_iron.png");

    /**
     * A cat armor texture in the colours of {@code humanoidTexture} ({@link CatArmorRecolor}), or empty when that file
     * is missing, unreadable or fully transparent. Callers then fall back to the built-in cat textures.
     */
    public static Optional<ResourceLocation> catTexture(ResourceLocation humanoidTexture) {
        return REMAPPED.computeIfAbsent(humanoidTexture, CatArmorTextures::build).map(Generated::texture);
    }

    private static Optional<Generated> build(ResourceLocation source) {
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
                for (int x = 0; x < size[0]; x++) out.setPixelRGBA(x, y, pixels[y * size[0] + x]);
            }
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID,
                    "cat_armor_generated/" + source.getNamespace() + "/" + source.getPath());
            mc.getTextureManager().register(id, new DynamicTexture(out));
            return Optional.of(new Generated(id));
        } catch (Exception e) {
            KittyTalents.LOGGER.warn("Could not make a cat armor texture from {}: {}", source, e.toString());
            return Optional.empty();
        }
    }

    /** Pixels of a texture (ABGR, row-major), or null if it does not exist. {@code size} receives width and height. */
    @Nullable
    private static int[] read(ResourceManager manager, ResourceLocation loc, @Nullable int[] size) throws java.io.IOException {
        Optional<Resource> resource = manager.getResource(loc);
        if (resource.isEmpty()) return null;
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(NativeImage.Format.RGBA, in)) {
            int w = image.getWidth(), h = image.getHeight();
            int[] pixels = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) pixels[y * w + x] = image.getPixelRGBA(x, y);
            }
            if (size != null) {
                size[0] = w;
                size[1] = h;
            }
            return pixels;
        }
    }

    /** Drops every generated texture; they are rebuilt from the new resources on next use. */
    public static void clear() {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        for (Optional<Generated> r : REMAPPED.values()) r.ifPresent(x -> textures.release(x.texture()));
        REMAPPED.clear();
        PACK_OVERRIDES.clear();
    }

    /** Registered in ClientModEvents: resource packs changed, so cached cat textures may be stale. */
    public static final ResourceManagerReloadListener RELOAD_LISTENER = (ResourceManager manager) -> clear();
}
