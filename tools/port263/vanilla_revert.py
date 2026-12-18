"""Hand port of core/VanillaRevert.java."""
from pathlib import Path

P = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents/core/VanillaRevert.java"
s = P.read_text(encoding="utf-8")


def rep(old, new):
    global s
    if s.count(old) != 1:
        raise SystemExit(f"{s.count(old)}x: {old[:90]!r}")
    s = s.replace(old, new)


rep("""    public static final class State extends SavedData {
        boolean removing;
        static State get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(t -> {
                State s = new State();
                s.removing = t.getBooleanOr("Removing", false);
                return s;
            }, State::new, "kittytalents_removal");
        }
        @Override
        public CompoundTag save(CompoundTag tag) {""", """    public static final class State extends SavedData {
        static final net.minecraft.world.level.saveddata.SavedDataType<State> TYPE =
                com.kittytalents.util.NbtCompat.savedData("kittytalents_removal", State::new, t -> {
                    State s = new State();
                    s.removing = t.getBooleanOr("Removing", false);
                    return s;
                }, State::save);
        boolean removing;
        static State get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(TYPE);
        }
        public CompoundTag save(CompoundTag tag) {""")
rep("""                ChunkPos cp = new ChunkPos(e.pos);
                if (level.setChunkForced(cp.x, cp.z, true))""", """                ChunkPos cp = ChunkPos.containing(e.pos);
                if (level.setChunkForced(cp.x(), cp.z(), true))""")
rep("""        Cat vanilla = net.minecraft.world.entity.EntityTypes.CAT.create(level);""",
    """        Cat vanilla = net.minecraft.world.entity.EntityTypes.CAT.create(level, net.minecraft.world.entity.EntitySpawnReason.CONVERSION);""")
rep("""        vanilla.setVariant(cat.getVariant());
        vanilla.setCollarColor(cat.getCollarColor());
        if (cat.isTame() && cat.getOwnerUUID() != null) {
            vanilla.setTame(true);
            vanilla.setOwnerUUID(cat.getOwnerUUID());
        }""", """        vanilla.setComponent(net.minecraft.core.component.DataComponents.CAT_VARIANT, cat.getVariant());
        vanilla.setComponent(net.minecraft.core.component.DataComponents.CAT_COLLAR, cat.getCollarColor());
        if (cat.isTame() && cat.getOwnerUUID() != null) {
            vanilla.setTame(true, false);
            vanilla.setOwnerReference(net.minecraft.world.entity.EntityReference.of(cat.getOwnerUUID()));
        }""")
rep("""        TalentedCat cat = ModEntities.TALENTED_CAT.get().create(level);""",
    """        TalentedCat cat = ModEntities.TALENTED_CAT.get().create(level, net.minecraft.world.entity.EntitySpawnReason.CONVERSION);""")
rep("""    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;""", """    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {""")
rep("""f.level().setChunkForced(f.chunk().x, f.chunk().z, false);""", """f.level().setChunkForced(f.chunk().x(), f.chunk().z(), false);""")
P.write_text(s, encoding="utf-8")
print("VanillaRevert ported")
