"""Hand port of event/ForgeEvents.java to Forge 66 / Minecraft 26.3."""
from pathlib import Path

P = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents/event/ForgeEvents.java"
s = P.read_text(encoding="utf-8")


def rep(old, new):
    global s
    if s.count(old) != 1:
        raise SystemExit(f"{s.count(old)}x: {old[:90]!r}")
    s = s.replace(old, new)


rep("""    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        // Cow milking with Catnip Bucket
        if ((event.getTarget() instanceof net.minecraft.world.entity.animal.Cow || event.getTarget() instanceof net.minecraft.world.entity.animal.MushroomCow) &&""",
    """    public static boolean onEntityInteract(PlayerInteractEvent.EntityInteractSpecific event) {
        // Cow milking with Catnip Bucket
        if ((event.getTarget() instanceof net.minecraft.world.entity.animal.cow.Cow || event.getTarget() instanceof net.minecraft.world.entity.animal.cow.MushroomCow) &&""")
rep("""                player.setItemInHand(event.getHand(), milk);
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
                return;""", """                player.setItemInHand(event.getHand(), milk);
                event.setCancellationResult(InteractionResult.SUCCESS);
                return true;""")
rep("""TalentedCat talentedCat = ModEntities.TALENTED_CAT.get().create(level);""",
    """TalentedCat talentedCat = ModEntities.TALENTED_CAT.get().create(level, net.minecraft.world.entity.EntitySpawnReason.CONVERSION);""")
rep("""talentedCat.setVariant(cat.getVariant());""", """talentedCat.setComponent(net.minecraft.core.component.DataComponents.CAT_VARIANT, cat.getVariant());""")
rep("""talentedCat.setCollarColor(cat.getCollarColor());""", """talentedCat.setComponent(net.minecraft.core.component.DataComponents.CAT_COLLAR, cat.getCollarColor());""")
rep("""                    event.setCancellationResult(InteractionResult.SUCCESS);
                    event.setCanceled(true);
                } else if (!cat.isTame()) {
                    if (!cat.level().isClientSide()) {
                        player.sendSystemMessage(Component.translatable("message.kittytalents.must_tame_first"));
                    }
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    event.setCanceled(true);
                }
            }
        }
    }""", """                    event.setCancellationResult(InteractionResult.SUCCESS);
                    return true;
                } else if (!cat.isTame()) {
                    if (!cat.level().isClientSide()) {
                        player.sendSystemMessage(Component.translatable("message.kittytalents.must_tame_first"));
                    }
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    return true;
                }
            }
        }
        return false;
    }""")
rep("""boolean taken = net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(reward);""",
    """boolean taken = com.kittytalents.api.event.CatRewardEvent.BUS.post(reward);""")
rep("""event.getState().is(Blocks.GRASS)""", """event.getState().is(Blocks.SHORT_GRASS)""")
rep("""broadcastBodies(sp.getServer());""", """broadcastBodies(sp.level().getServer());""")
rep("""    public static void onPlayerTick(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || event.side.isClient()) return;
        if (!(event.player instanceof net.minecraft.server.level.ServerPlayer sp)) return;""",
    """    public static void onPlayerTick(net.minecraftforge.event.TickEvent.PlayerTickEvent.Post event) {
        if (event.side().isClient()) return;
        if (!(event.player() instanceof net.minecraft.server.level.ServerPlayer sp)) return;""")
rep("""            sp.connection.teleport(cat.getX() - look.x * 2.0D, cat.getY(), cat.getZ() - look.z * 2.0D, 0.0F, 0.0F,
                    java.util.EnumSet.of(net.minecraft.world.entity.RelativeMovement.X_ROT, net.minecraft.world.entity.RelativeMovement.Y_ROT));""",
    """            sp.connection.teleport(new net.minecraft.world.entity.PositionMoveRotation(
                    new net.minecraft.world.phys.Vec3(cat.getX() - look.x * 2.0D, cat.getY(), cat.getZ() - look.z * 2.0D),
                    net.minecraft.world.phys.Vec3.ZERO, 0.0F, 0.0F), net.minecraft.world.entity.Relative.ROTATION);""")
rep("""net.minecraft.server.MinecraftServer server = player.getServer();""", """net.minecraft.server.MinecraftServer server = player.level().getServer();""")
rep("""        net.minecraft.world.phys.Vec3 arrival = player.position();
        net.minecraftforge.common.util.ITeleporter toPlayer = new net.minecraftforge.common.util.ITeleporter() {
            @Override
            public net.minecraft.world.level.portal.PortalInfo getPortalInfo(net.minecraft.world.entity.Entity entity, ServerLevel dest,
                    java.util.function.Function<ServerLevel, net.minecraft.world.level.portal.PortalInfo> defaultPortalInfo) {
                return new net.minecraft.world.level.portal.PortalInfo(arrival, net.minecraft.world.phys.Vec3.ZERO, entity.getYRot(), entity.getXRot());
            }

            @Override
            public boolean playTeleportSound(net.minecraft.server.level.ServerPlayer p, ServerLevel src, ServerLevel dest) {
                return false;
            }
        };
        List<net.minecraft.world.entity.Entity> moved = new java.util.ArrayList<>();
        for (TalentedCat cat : followers) {
            net.minecraft.world.entity.Entity copy = cat.changeDimension(toLevel, toPlayer);
            if (copy != null) moved.add(copy);
        }""", """        net.minecraft.world.phys.Vec3 arrival = player.position();
        List<net.minecraft.world.entity.Entity> moved = new java.util.ArrayList<>();
        for (TalentedCat cat : followers) {
            // An explicit transition: no portal search, no portal sound.
            net.minecraft.world.entity.Entity copy = cat.teleport(new net.minecraft.world.level.portal.TeleportTransition(
                    toLevel, arrival, net.minecraft.world.phys.Vec3.ZERO, cat.getYRot(), cat.getXRot(),
                    net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
            if (copy != null) moved.add(copy);
        }""")
# record-style events
s = s.replace("event.getPlayerList().getServer()", "event.getPlayerList().getServer()")
P.write_text(s, encoding="utf-8")
print("ForgeEvents ported")
