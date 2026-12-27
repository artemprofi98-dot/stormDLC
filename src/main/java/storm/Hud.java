package storm;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class Hud {
    static void box(DrawContext c, int x, int y, int w, int h) {
        c.fill(x + 1, y, x + w - 1, y + h, 0xB00B0E1A);
        c.fill(x, y + 1, x + 1, y + h - 1, 0xB00B0E1A);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, 0xB00B0E1A);
        for (int i = 0; i < w - 2; i++) c.fill(x + 1 + i, y, x + 2 + i, y + 1, Storm.color(i / 6, 255));
    }

    static void render(DrawContext c) {
        var mc = MinecraftClient.getInstance();
        var p = mc.player;
        if (!Storm.ON[5] || p == null || mc.options.hudHidden) return;
        var tr = mc.textRenderer;
        var entry = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
        String mark = "stormDLC  |  " + mc.getCurrentFps() + " fps  |  " + (entry == null ? 0 : entry.getLatency()) + " ms";
        box(c, 5, 5, tr.getWidth(mark) + 12, 17);
        c.drawTextWithShadow(tr, mark, 11, 10, Storm.color(0, 255));

        String pos = "XYZ " + (int) Math.floor(p.getX()) + " " + (int) Math.floor(p.getY()) + " " + (int) Math.floor(p.getZ());
        int by = c.getScaledWindowHeight() - 22;
        box(c, 5, by, tr.getWidth(pos) + 12, 17);
        c.drawTextWithShadow(tr, pos, 11, by + 5, -1);

        int y = 5;
        for (int i = 0; i < 5; i++) {
            if (!Storm.ON[i]) continue;
            int w = tr.getWidth(Storm.NAMES[i]) + 10, x = c.getScaledWindowWidth() - w - 5;
            c.fill(x, y, x + w, y + 12, 0x900B0E1A);
            c.fill(x + w - 2, y, x + w, y + 12, Storm.color(i, 255));
            c.drawTextWithShadow(tr, Storm.NAMES[i], x + 4, y + 2, Storm.color(i, 255));
            y += 12;
        }

        var t = Visuals.target;
        if (t != null) {
            int x = c.getScaledWindowWidth() / 2 + 20, ty = c.getScaledWindowHeight() / 2 + 20;
            box(c, x, ty, 120, 34);
            c.drawTextWithShadow(tr, t.getName(), x + 7, ty + 6, -1);
            c.drawTextWithShadow(tr, String.format("%.1f HP", t.getHealth()), x + 7, ty + 17, 0xFFAAB4CC);
            float f = Math.max(0, Math.min(1, t.getHealth() / t.getMaxHealth()));
            c.fill(x + 7, ty + 28, x + 113, ty + 30, 0xFF222638);
            c.fill(x + 7, ty + 28, x + 7 + (int) (106 * f), ty + 30, Storm.color(0, 255));
        }
    }
}
