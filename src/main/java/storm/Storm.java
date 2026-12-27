package storm;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.Properties;

public class Storm implements ClientModInitializer {
    public static final String[] NAMES = {"TargetESP", "HitParticles", "JumpCircles", "Trail", "ChinaHat", "HUD"};
    public static final boolean[] ON = {true, true, true, true, true, true};
    public static final float[] RATIOS = {0, 4f / 3, 16f / 10, 16f / 9, 21f / 9, 1};
    public static final String[] RATIO_NAMES = {"Off", "4:3", "16:10", "16:9", "21:9", "1:1"};
    public static int ratio = 0;
    static final Path CFG = FabricLoader.getInstance().getConfigDir().resolve("stormdlc.properties");

    static int color(int i, int alpha) {
        float t = (float) (Math.sin(System.currentTimeMillis() / 500.0 + i * 0.35) * 0.5 + 0.5);
        int r = (int) (40 + 100 * t), g = (int) (200 - 110 * t);
        return alpha << 24 | r << 16 | g << 8 | 255;
    }

    static void save() {
        Properties p = new Properties();
        for (int i = 0; i < NAMES.length; i++) p.setProperty(NAMES[i], "" + ON[i]);
        p.setProperty("ratio", "" + ratio);
        try (var out = Files.newOutputStream(CFG)) { p.store(out, "stormDLC"); } catch (Exception ignored) {}
    }

    static void load() {
        Properties p = new Properties();
        try (var in = Files.newInputStream(CFG)) {
            p.load(in);
            for (int i = 0; i < NAMES.length; i++) ON[i] = Boolean.parseBoolean(p.getProperty(NAMES[i], "true"));
            ratio = Math.floorMod(Integer.parseInt(p.getProperty("ratio", "0")), RATIOS.length);
        } catch (Exception ignored) {}
    }

    @Override
    public void onInitializeClient() {
        load();
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "ClickGUI", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "stormDLC"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) mc.setScreen(new ClickGui());
            Visuals.tick(mc);
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient) Visuals.attack(entity);
            return ActionResult.PASS;
        });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(Visuals::render);
        HudRenderCallback.EVENT.register((ctx, tick) -> Hud.render(ctx));
    }
}
