"""Screens and widgets to 26.3: extract* rendering, event-object input, ARGB text colours."""
import re
from pathlib import Path
from api import replace_calls
from javautil import body_span

ROOT = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents/client"
ARGB = "com.kittytalents.client.gui.theme.KTColor.argb"
MBE = "net.minecraft.client.input.MouseButtonEvent"
KE = "net.minecraft.client.input.KeyEvent"
CE = "net.minecraft.client.input.CharacterEvent"


def rewrite_method(s, header_re, new_header, prologue, body_fix=None):
    """Replace a method header (regex, group-capturing parameter names) and prepend prologue lines to its body."""
    out, pos = [], 0
    for m in re.finditer(header_re, s):
        if m.start() < pos:
            continue
        o, c = body_span(s, m.start())
        body = s[o + 1:c]
        if body_fix:
            body = body_fix(body, m)
        out.append(s[pos:m.start()])
        out.append(new_header(m) + " {" + prologue(m) + body + "}")
        pos = c + 1
    out.append(s[pos:])
    return "".join(out)


def wrap_arg(s, call_re, index, min_args):
    def fn(m, a):
        if len(a) < min_args or a[index].startswith(ARGB):
            return None
        a = list(a)
        a[index] = f"{ARGB}({a[index]})"
        return m.group(0)[:-1] + "(" + ", ".join(a) + ")"
    return replace_calls(s, call_re, fn)


def fix(s):
    # --- rendering entry points
    s = rewrite_method(s, r"(?:@Override\s*)?public void render\(GuiGraphicsExtractor (\w+), int (\w+), int (\w+), float (\w+)\)",
                       lambda m: f"@Override\n    public void extractRenderState(GuiGraphicsExtractor {m.group(1)}, int {m.group(2)}, int {m.group(3)}, float {m.group(4)})",
                       lambda m: "",
                       lambda b, m: re.sub(r"\n\s*(?:this\.)?renderBackground\(\w+(?:, \w+, \w+, \w+)?\);", "", b).replace("super.render(", "super.extractRenderState("))
    s = rewrite_method(s, r"(?:@Override\s*)?protected void renderBg\(GuiGraphicsExtractor (\w+), float (\w+), int (\w+), int (\w+)\)",
                       lambda m: f"@Override\n    public void extractBackground(GuiGraphicsExtractor {m.group(1)}, int {m.group(3)}, int {m.group(4)}, float {m.group(2)})",
                       lambda m: f"\n        super.extractBackground({m.group(1)}, {m.group(3)}, {m.group(4)}, {m.group(2)});")
    s = re.sub(r"(?:@Override\s*)?protected void renderLabels\(GuiGraphicsExtractor (\w+), int (\w+), int (\w+)\)",
               r"@Override\n    protected void extractLabels(GuiGraphicsExtractor \1, int \2, int \3)", s)
    s = re.sub(r"(?:@Override\s*)?protected void renderWidget\(GuiGraphicsExtractor (\w+), int (\w+), int (\w+), float (\w+)\)",
               r"@Override\n    protected void extractWidgetRenderState(GuiGraphicsExtractor \1, int \2, int \3, float \4)", s)
    s = re.sub(r"\brenderTooltip\((\w+), (\w+), (\w+)\);", r"extractTooltip(\1, \2, \3);", s)
    # --- input
    s = rewrite_method(s, r"(?:@Override\s*)?public boolean mouseClicked\(double (\w+), double (\w+), int (\w+)\)",
                       lambda m: f"@Override\n    public boolean mouseClicked({MBE} event, boolean doubleClick)",
                       lambda m: f"\n        double {m.group(1)} = event.x(), {m.group(2)} = event.y();\n        int {m.group(3)} = event.button();",
                       lambda b, m: re.sub(r"super\.mouseClicked\([^;]*?\)", "super.mouseClicked(event, doubleClick)", b))
    s = rewrite_method(s, r"(?:@Override\s*)?public boolean mouseReleased\(double (\w+), double (\w+), int (\w+)\)",
                       lambda m: f"@Override\n    public boolean mouseReleased({MBE} event)",
                       lambda m: f"\n        double {m.group(1)} = event.x(), {m.group(2)} = event.y();\n        int {m.group(3)} = event.button();",
                       lambda b, m: re.sub(r"super\.mouseReleased\([^;]*?\)", "super.mouseReleased(event)", b))
    s = rewrite_method(s, r"(?:@Override\s*)?public boolean mouseDragged\(double (\w+), double (\w+), int (\w+), double (\w+), double (\w+)\)",
                       lambda m: f"@Override\n    public boolean mouseDragged({MBE} event, double {m.group(4)}, double {m.group(5)})",
                       lambda m: f"\n        double {m.group(1)} = event.x(), {m.group(2)} = event.y();\n        int {m.group(3)} = event.button();",
                       lambda b, m: re.sub(r"super\.mouseDragged\([^;]*?\)", f"super.mouseDragged(event, {m.group(4)}, {m.group(5)})", b))
    s = rewrite_method(s, r"(?:@Override\s*)?public boolean mouseScrolled\(double (\w+), double (\w+), double (\w+)\)",
                       lambda m: f"@Override\n    public boolean mouseScrolled(double {m.group(1)}, double {m.group(2)}, double scrollX, double {m.group(3)})",
                       lambda m: "",
                       lambda b, m: re.sub(r"super\.mouseScrolled\((\w+), (\w+), (\w+)\)", r"super.mouseScrolled(\1, \2, scrollX, \3)", b))
    s = rewrite_method(s, r"(?:@Override\s*)?public boolean keyPressed\(int (\w+), int (\w+), int (\w+)\)",
                       lambda m: f"@Override\n    public boolean keyPressed({KE} event)",
                       lambda m: f"\n        int {m.group(1)} = event.key(), {m.group(2)} = event.keycode(), {m.group(3)} = event.modifiers();",
                       lambda b, m: re.sub(r"\.keyPressed\(\w+, \w+, \w+\)", ".keyPressed(event)", b))
    s = rewrite_method(s, r"(?:@Override\s*)?public boolean charTyped\(char (\w+), int (\w+)\)",
                       lambda m: f"@Override\n    public boolean charTyped({CE} event)",
                       lambda m: f"\n        char {m.group(1)} = (char) event.codepoint();\n        int {m.group(2)} = 0;",
                       lambda b, m: re.sub(r"\.charTyped\(\w+, \w+\)", ".charTyped(event)", b))
    s = rewrite_method(s, r"(?:@Override\s*)?public void onClick\(double (\w+), double (\w+)\)",
                       lambda m: f"@Override\n    public void onClick({MBE} event, boolean doubleClick)",
                       lambda m: f"\n        double {m.group(1)} = event.x(), {m.group(2)} = event.y();")
    s = re.sub(r"(?:@Override\s*)?public void onPress\(\)", "@Override\n    public void onPress(net.minecraft.client.input.InputWithModifiers input)", s)
    s = re.sub(r"\b(?<!\.)(hasShiftDown|hasControlDown|hasAltDown)\(\)", r"net.minecraft.client.Minecraft.getInstance().\1()", s)
    # --- drawing calls
    s = wrap_arg(s, r"\.text\(", 4, 5)
    s = wrap_arg(s, r"\.centeredText\(", 4, 5)
    s = wrap_arg(s, r"\.textWithWordWrap\(", 5, 6)
    s = wrap_arg(s, r"\.fill\((?=[^,()]+,[^,()]+,[^,()]+,[^,()]+,[^,()]+\))", 4, 5)
    s = wrap_arg(s, r"\.fillGradient\(", 4, 6)
    s = wrap_arg(s, r"\.fillGradient\(", 5, 6)
    s = s.replace(".renderOutline(", ".outline(")
    s = s.replace("InventoryScreen.renderEntityInInventoryFollowsMouse(", "InventoryScreen.extractEntityInInventoryFollowsMouse(")
    # 2D pose: Matrix3x2f stack
    s = re.sub(r"\.pose\(\)\.translate\(([^;]+?), ([^,;]+?), ([^,;()]+|[^,;]*\([^;]*\))\);", r".pose().translate(\1, \2);", s)
    s = re.sub(r"\.pose\(\)\.scale\(([^,;]+), ([^,;]+), ([^,;]+)\);", r".pose().scale(\1, \2);", s)
    return s


n = 0
for p in ROOT.rglob("*.java"):
    if "debug" in p.parts:
        continue
    t = p.read_text(encoding="utf-8")
    u = fix(t)
    if u != t:
        p.write_text(u, encoding="utf-8")
        n += 1
print("gui.py changed", n)
