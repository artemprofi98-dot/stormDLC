package storm;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.*;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.Random;

public class ClickGui extends Screen {
    private static final Identifier BG = Identifier.of("stormdlc", "background");
    private int imgW, imgH;
    private final long opened = System.currentTimeMillis();

    public ClickGui() { super(Text.literal("stormDLC")); }

    @Override
    protected void init() {
        var file = FabricLoader.getInstance().getConfigDir().resolve("stormdlc/background.png");
        try {
            Files.createDirectories(file.getParent());
            if (imgW == 0 && Files.exists(file)) try (var in = Files.newInputStream(file)) {
                NativeImage img = NativeImage.read(in);
                imgW = img.getWidth();
                imgH = img.getHeight();
                client.getTextureManager().registerTexture(BG, new NativeImageBackedTexture(img));
            }
        } catch (Exception e) { imgW = 0; }
    }

    private int px() { return width / 2 - 90; }
    private int py() { return height / 2 - 80; }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        c.fillGradient(0, 0, width, height, 0xC0050714, 0xE0101845);
        if (imgW > 0) {
            int h = height - 20, w = h * imgW / imgH;
            c.drawTexture(RenderLayer::getGuiTextured, BG, width - w - 10, 20, 0, 0, w, h, w, h);
        } else lightning(c);
        float k = Math.min(1, (System.currentTimeMillis() - opened) / 200f);
        c.getMatrices().push();
        c.getMatrices().translate(0, (1 - k) * 20, 0);
        int x = px(), y = py();
        c.drawCenteredTextWithShadow(textRenderer, "разработано h9lamage", width / 2, y - 16, Storm.color(3, 255));
        Hud.box(c, x, y, 180, 172);
        c.drawCenteredTextWithShadow(textRenderer, "stormDLC", width / 2, y + 7, Storm.color(0, 255));
        for (int i = 0; i <= Storm.NAMES.length; i++) {
            int ry = y + 22 + i * 21;
            boolean ratioRow = i == Storm.NAMES.length, on = ratioRow ? Storm.ratio > 0 : Storm.ON[i];
            boolean hover = mx >= x + 6 && mx < x + 174 && my >= ry && my < ry + 18;
            c.fill(x + 6, ry, x + 174, ry + 18, hover ? 0x50607AFF : 0x30FFFFFF);
            if (on) c.fill(x + 6, ry, x + 8, ry + 18, Storm.color(i, 255));
            String name = ratioRow ? "AspectRatio" : Storm.NAMES[i];
            String state = ratioRow ? Storm.RATIO_NAMES[Storm.ratio] : on ? "ON" : "OFF";
            c.drawTextWithShadow(textRenderer, name, x + 14, ry + 5, on ? -1 : 0xFF8890A8);
            c.drawTextWithShadow(textRenderer, state, x + 168 - textRenderer.getWidth(state), ry + 5,
                    on ? Storm.color(i, 255) : 0xFF8890A8);
        }
        c.getMatrices().pop();
    }

    private void lightning(DrawContext c) {
        Random r = new Random(System.currentTimeMillis() / 130);
        for (int bolt = 0; bolt < 4; bolt++) {
            int x = r.nextInt(Math.max(1, width));
            for (int y = 0; y < height; y += 3) {
                x += r.nextInt(9) - 4;
                c.fill(x - 2, y, x + 3, y + 3, 0x183C8CFF);
                c.fill(x, y, x + 1, y + 3, 0x90BFE4FF);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i <= Storm.NAMES.length; i++) {
            int ry = py() + 22 + i * 21;
            if (mx < px() + 6 || mx >= px() + 174 || my < ry || my >= ry + 18) continue;
            if (i < Storm.NAMES.length) Storm.ON[i] = !Storm.ON[i];
            else Storm.ratio = Math.floorMod(Storm.ratio + (button == 1 ? -1 : 1), Storm.RATIOS.length);
            Storm.save();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean shouldPause() { return false; }
}
