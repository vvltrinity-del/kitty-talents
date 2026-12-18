"""Second client pass: poses, screens, HUD flags, key mappings, interaction events."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents/client"


def edit(rel, pairs):
    p = ROOT / rel
    s = p.read_text(encoding="utf-8")
    for a, b in pairs:
        if a not in s:
            raise SystemExit(f"{rel}: missing {a[:80]!r}")
        s = s.replace(a, b)
    p.write_text(s, encoding="utf-8")


for p in ROOT.rglob("*.java"):
    if "debug" in p.parts:
        continue
    s = p.read_text(encoding="utf-8")
    t = s
    s = re.sub(r"(\w+)\.mulPose\((Axis\.|camera\.orientation|new Quaternionf|net\.minecraft)", r"\1.rotate(\2", s)
    s = re.sub(r"\b(mc|minecraft|Minecraft\.getInstance\(\)|s\.mc\(\)|net\.minecraft\.client\.Minecraft\.getInstance\(\))\.setScreen\(", r"\1.gui.setScreen(", s)
    s = re.sub(r"\b(mc|minecraft|Minecraft\.getInstance\(\)|net\.minecraft\.client\.Minecraft\.getInstance\(\))\.screen\b(?!\()", r"\1.gui.screen()", s)
    s = s.replace("mc.options.hideGui", "mc.gui.hud.isHidden()")
    s = s.replace(".getProfile().getName()", ".getProfile().name()")
    s = re.sub(r"\n\s*g\.flush\(\);[^\n]*", "", s)
    s = s.replace("net.minecraft.client.gui.screens.Screen.hasShiftDown()", "net.minecraft.client.Minecraft.getInstance().hasShiftDown()")
    s = s.replace('new net.minecraft.resources.ResourceLocation("kittytalents", ', 'net.minecraft.resources.Identifier.fromNamespaceAndPath("kittytalents", ')
    if s != t:
        p.write_text(s, encoding="utf-8")

edit("twine/TwineInput.java", [
    ("""    private static KeyMapping key(String name, int glfw) {
        return new KeyMapping("key.kittytalents." + name, InputConstants.Type.KEYSYM, glfw, "key.categories.kittytalents");
    }""", """    /** Key category "Kitty Talents" (lang key key.category.kittytalents.main). */
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("kittytalents", "main"));

    private static KeyMapping key(String name, int key) {
        return new KeyMapping("key.kittytalents." + name, InputConstants.Type.KEYBOARD, key, CATEGORY);
    }"""),
    ("""    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!ClientTwineState.isTwined()) return;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.hitResult instanceof EntityHitResult hit)) return;
        Entity target = hit.getEntity();
        boolean self = target == mc.player || ClientTwineState.isTwinedWith(target.getId());
        if (self || event.isAttack()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }""", """    public static boolean onAttackKey(InputEvent.InteractionKeyMappingTriggered.Attack event) {
        if (!ClientTwineState.isTwined()) return false;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.hitResult instanceof EntityHitResult)) return false;
        event.setSwingHand(false);
        return true;
    }

    @SubscribeEvent
    public static boolean onUseKey(InputEvent.InteractionKeyMappingTriggered.UseItem event) {
        if (!ClientTwineState.isTwined()) return false;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.hitResult instanceof EntityHitResult hit)) return false;
        Entity target = hit.getEntity();
        boolean self = target == mc.player || ClientTwineState.isTwinedWith(target.getId());
        if (self) event.setSwingHand(false);
        return self;
    }"""),
])
print("client2 done")
