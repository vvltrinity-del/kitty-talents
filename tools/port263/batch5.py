"""Hand fixes for the remaining common-code errors (one replacement each, must match)."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents"


def edit(rel, pairs, regex=False):
    p = ROOT / rel
    s = p.read_text(encoding="utf-8")
    for a, b in pairs:
        if regex:
            s2 = re.sub(a, b, s)
            if s2 == s:
                raise SystemExit(f"{rel}: no match {a[:70]!r}")
            s = s2
        else:
            if a not in s:
                raise SystemExit(f"{rel}: missing {a[:70]!r}")
            s = s.replace(a, b)
    p.write_text(s, encoding="utf-8")


P = "net.minecraft.core.HolderLookup.Provider"
# capability serialization takes registries now
edit("combat/status/FelineStatusProvider.java", [
    ("public CompoundTag serializeNBT() {\n        return instance.serializeNBT();",
     f"public CompoundTag serializeNBT({P} registries) {{\n        return instance.serializeNBT(registries);"),
    ("public void deserializeNBT(CompoundTag nbt) {\n        instance.deserializeNBT(nbt);",
     f"public void deserializeNBT({P} registries, CompoundTag nbt) {{\n        instance.deserializeNBT(registries, nbt);"),
    ("AttachCapabilitiesEvent<Entity> event", "AttachCapabilitiesEvent.Entities event"),
])
edit("combat/status/FelineStatusHolder.java", [
    ("public CompoundTag serializeNBT() {", f"public CompoundTag serializeNBT({P} registries) {{"),
    ("public void deserializeNBT(CompoundTag nbt) {", f"public void deserializeNBT({P} registries, CompoundTag nbt) {{"),
])
edit("combat/FelineStatusEffects.java", [
    ("cap -> cap.deserializeNBT(legacy)", "cap -> cap.deserializeNBT(living.registryAccess(), legacy)"),
])
edit("util/NbtCompat.java", [
    ("registries(@Nullable net.minecraft.world.level.Level level)", "registries(net.minecraft.world.level.@Nullable Level level)"),
])
# forward references: the file name constant must come before TYPE
for rel, cls in [("core/base/BaseAreas.java", "BaseAreas"), ("core/living/CaptainRecord.java", "CaptainRecord")]:
    p = ROOT / rel
    s = p.read_text(encoding="utf-8")
    m = re.search(r'\n    private static final String NAME = "(\w+)";\n', s)
    s = s.replace(m.group(0), "\n")
    s = s.replace(f"com.kittytalents.util.NbtCompat.savedData(NAME, ", f'com.kittytalents.util.NbtCompat.savedData("{m.group(1)}", ')
    s = s.replace("computeIfAbsent(TYPE)", "computeIfAbsent(TYPE)")
    p.write_text(s, encoding="utf-8")
edit("core/living/CaptainRecord.java", [
    ("captainOf.forEach((o, c) -> tag.putUUID(o.toString(), c));", "captainOf.forEach((o, c) -> com.kittytalents.util.NbtCompat.putUUID(tag, o.toString(), c));"),
])
# TalentedCat: Cat's overrides are public
edit("entity/TalentedCat.java", [
    ("protected void customServerAiStep(ServerLevel level) {", "public void customServerAiStep(ServerLevel level) {"),
    ("protected EntityDimensions getDefaultDimensions(Pose pose) {", "public EntityDimensions getDefaultDimensions(Pose pose) {"),
])
# vanilla cat variant -> Kitty Talents variant
p = ROOT / "entity/CatVariant.java"
s = p.read_text(encoding="utf-8")
s = s.replace("fromVanillaCatVariant(net.minecraft.world.entity.animal.CatVariant vanilla)",
              "fromVanillaCatVariant(net.minecraft.core.Holder<net.minecraft.world.entity.animal.feline.CatVariant> vanilla)")
s = re.sub(r"net\.minecraft\.resources\.ResourceLocation key = net\.minecraft\.core\.registries\.BuiltInRegistries\.CAT_VARIANT\.getKey\(vanilla\);",
           "net.minecraft.resources.Identifier key = vanilla.unwrapKey().map(net.minecraft.resources.ResourceKey::identifier).orElse(null);", s)
p.write_text(s, encoding="utf-8")

# entity type tags
for f in ROOT.rglob("*.java"):
    s = f.read_text(encoding="utf-8")
    u = s.replace(".getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD)", ".typeHolder().is(net.minecraft.tags.EntityTypeTags.UNDEAD)")
    u = u.replace("stack.getTags()", "stack.typeHolder().tags()")
    u = re.sub(r"(\w+)\.getOwnerUUID\(\)", lambda m: m.group(0) if m.group(1) in ("cat", "this", "c", "otherCat", "o", "child", "cat2", "ctx.cat", "worker", "target", "parent") else f"com.kittytalents.util.Owners.uuid({m.group(1)})", u)
    if u != s:
        f.write_text(u, encoding="utf-8")

edit("event/NekoNightManager.java", [
    ("if (event.phase != TickEvent.Phase.END || event.level.isClientSide()) return;", "if (event.level().isClientSide()) return;"),
    ("if (!(event.level instanceof ServerLevel level)) return;", "if (!(event.level() instanceof ServerLevel level)) return;"),
    ("long dayTime = level.getDayTime();", "long dayTime = level.getOverworldClockTime();"),
    ("int moonPhase = level.getMoonPhase();",
     "int moonPhase = level.environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.MOON_PHASE, net.minecraft.world.phys.Vec3.ZERO).index();"),
])
edit("network/PacketConductCat.java", [
    ("@net.minecraftforge.eventbus.api.SubscribeEvent", "@net.minecraftforge.eventbus.api.listener.SubscribeEvent"),
    ("if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || QUEUE.isEmpty()) return;", "if (QUEUE.isEmpty()) return;"),
    ("var server = event.getServer();", "var server = event.server();"),
    ("serverLevel.getChunkSource().addRegionTicket(TicketType.PORTAL, ChunkPos.containing(entry.pos), 2, entry.pos);",
     "serverLevel.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(entry.pos), 2);"),
    ("serverLevel.getChunkSource().addRegionTicket(TicketType.PORTAL, bedChunk, 2, bedPos);",
     "serverLevel.getChunkSource().addTicketWithRadius(TicketType.PORTAL, bedChunk, 2);"),
])
edit("network/PacketConductCat.java", [(r"TickEvent\.ServerTickEvent event\)", r"TickEvent.ServerTickEvent.Post event)")], regex=True)
edit("network/PacketSyncTwineBodies.java", [
    ("readMap(buf, FriendlyByteBuf::readUUID, FriendlyByteBuf::readUUID)", "readMap(buf, b -> b.readUUID(), b -> b.readUUID())"),
    ("writeMap(buf, sessions, FriendlyByteBuf::writeUUID, FriendlyByteBuf::writeUUID)", "writeMap(buf, sessions, (b, u) -> b.writeUUID(u), (b, u) -> b.writeUUID(u))"),
])
edit("network/PacketTwineInput.java", [
    ("cat.swing(net.minecraft.world.InteractionHand.MAIN_HAND);", "cat.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);"),
    ("if (target != null) cat.doHurtTarget(target);", "if (target != null) cat.doHurtTarget((net.minecraft.server.level.ServerLevel) cat.level(), target);"),
    ("                    cat.doHurtTarget(target);", "                    cat.doHurtTarget((net.minecraft.server.level.ServerLevel) cat.level(), target);"),
])
edit("network/PacketEquipCatItem.java", [
    ("int size = inv.items.size() + inv.offhand.size();", "int size = inv.getNonEquipmentItems().size() + 1;"),
    ("ItemStack stack = i < inv.items.size() ? inv.items.get(i) : inv.offhand.get(i - inv.items.size());",
     "ItemStack stack = i < inv.getNonEquipmentItems().size() ? inv.getNonEquipmentItems().get(i) : inv.getItem(net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND);"),
])
edit("talent/effect/TalentHelpers.java", [
    ("if (effect == net.minecraft.world.effect.MobEffects.NIGHT_VISION)", "if (effect.is(net.minecraft.world.effect.MobEffects.NIGHT_VISION))"),
])
edit("talent/effect/TalentHelpers.java", [(r"(public static void aura\([^)]*?)(?:net\.minecraft\.world\.effect\.)?MobEffect effect", r"\1net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect")], regex=True)
edit("talent/effect/TalentEngine.java", [("owner, event.getDistance());", "owner, (float) event.getDistance());")])
edit("util/CatFoodHelper.java", [
    ("FoodProperties props = stack.getItem().getFoodProperties(stack, null);", "FoodProperties props = stack.get(net.minecraft.core.component.DataComponents.FOOD);"),
    ("int nutrition = props.getNutrition();", "int nutrition = props.nutrition();"),
    ("float sat = props.getSaturationModifier() * nutrition * 2.0F;", "float sat = props.saturation();"),
])
edit("work/jobs/FisherJobGoal.java", [
    (".withParameter(LootContextParams.ORIGIN, pos.getCenter())", ".withParameter(LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(pos))"),
    ("LootTable table = sl.getServer().getLootData().getLootTable(BuiltInLootTables.FISHING);", "LootTable table = sl.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING);"),
])
edit("work/jobs/FarmerJobGoal.java", [
    (r"block instanceof StemGrownBlock", r"(block == net.minecraft.world.level.block.Blocks.PUMPKIN || block == net.minecraft.world.level.block.Blocks.MELON)"),
], regex=True)
edit("work/jobs/FarmerJobGoal.java", [(r"import net\.minecraft\.world\.level\.block\.StemGrownBlock;\n", "")], regex=True)
edit("block/TreatOvenBlockEntity.java", [
    ("ItemStack remainder = fuel.getCraftingRemainingItem();",
     "ItemStack remainder = fuel.getCraftingRemainder() == null ? ItemStack.EMPTY : fuel.getCraftingRemainder().create();"),
])
edit("compat/tacz/TacZCompat.java", [("cat.spawnAtLocation(remainder);", "if (cat.level() instanceof net.minecraft.server.level.ServerLevel sl) cat.spawnAtLocation(sl, remainder);")])
edit("combat/RolePromotions.java", [
    ("if (victim instanceof Player p && p.isBlocking()) p.disableShield(true);",
     "if (victim instanceof Player p && p.isBlocking() && p.getUseItem().has(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS)\n"
     "                && cat.level() instanceof net.minecraft.server.level.ServerLevel shieldLevel) {\n"
     "            p.getUseItem().get(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS).disable(shieldLevel, p, 5.0F, p.getUseItem());\n"
     "        }"),
])
edit("skin/CatSkins.java", [("breeds.add(b.asString().orElse(\"\"))", "breeds.add(b.getAsString())")])
edit("item/DeepFriedChickenItem.java", [(r"\.meat\(\)", "")], regex=True)
edit("item/DeepFriedChickenItem.java", [("meal.food().getNutrition()", "meal.food().nutrition()")])
print("batch5 done")
