package storm;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.entity.*;
import net.minecraft.util.math.Vec3d;
import org.joml.*;
import java.lang.Math;
import java.util.Random;
import java.util.*;

public class Visuals {
    record Point(Vec3d pos, long time) {}
    record Spark(Vec3d pos, Vec3d vel, long time) {}
    static final List<Point> trail = new ArrayList<>(), circles = new ArrayList<>();
    static final List<Spark> sparks = new ArrayList<>();
    static final Random rnd = new Random();
    static LivingEntity target;
    static long targetTime;
    static boolean wasOnGround;
    static Object world;
    static BufferBuilder buf;
    static Matrix4f mat;

    static void attack(Entity e) {
        if (!(e instanceof LivingEntity living)) return;
        target = living;
        long now = System.currentTimeMillis();
        targetTime = now;
        if (!Storm.ON[1]) return;
        Vec3d c = e.getPos().add(0, e.getHeight() * 0.6, 0);
        for (int i = 0; i < 25; i++)
            sparks.add(new Spark(c, new Vec3d(rnd.nextGaussian(), rnd.nextGaussian() + 1, rnd.nextGaussian()).multiply(1.2), now));
    }

    static void tick(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        if (mc.world != world) { world = mc.world; trail.clear(); circles.clear(); sparks.clear(); target = null; }
        var p = mc.player;
        if (p == null) return;
        if (target != null && (!target.isAlive() || now - targetTime > 4000)) target = null;
        if (Storm.ON[2] && wasOnGround && !p.isOnGround() && p.getVelocity().y > 0)
            circles.add(new Point(new Vec3d(p.getX(), p.prevY + 0.02, p.getZ()), now));
        wasOnGround = p.isOnGround();
        if (Storm.ON[3]) trail.add(new Point(p.getPos(), now));
        trail.removeIf(t -> now - t.time > 800);
        circles.removeIf(t -> now - t.time > 1200);
        sparks.removeIf(s -> now - s.time > 900);
    }

    static void v(Vec3d p, int color) {
        buf.vertex(mat, (float) p.x, (float) p.y, (float) p.z).color(color);
    }

    static void quad(Vec3d a, int ca, Vec3d b, int cb, Vec3d c, int cc, Vec3d d, int cd) {
        v(a, ca); v(b, cb); v(c, cc); v(d, cd);
    }

    static Vec3d around(Vec3d c, double r, int i) {
        double a = i * Math.PI / 30;
        return c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    /** Кольцо или конус из 60 сегментов между двумя окружностями. */
    static void ring(Vec3d c1, double r1, int a1, Vec3d c2, double r2, int a2) {
        for (int i = 0; i < 60; i++)
            quad(around(c1, r1, i), Storm.color(i % 30, a1), around(c1, r1, i + 1), Storm.color((i + 1) % 30, a1),
                 around(c2, r2, i + 1), Storm.color((i + 1) % 30, a2), around(c2, r2, i), Storm.color(i % 30, a2));
    }

    static void render(WorldRenderContext ctx) {
        var mc = MinecraftClient.getInstance();
        var p = mc.player;
        if (p == null || ctx.matrixStack() == null) return;
        float td = ctx.tickCounter().getTickDelta(true);
        long now = System.currentTimeMillis();
        Vec3d cam = ctx.camera().getPos();
        var ms = ctx.matrixStack();
        ms.push();
        ms.translate(-cam.x, -cam.y, -cam.z);
        mat = ms.peek().getPositionMatrix();
        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        if (Storm.ON[4] && !mc.options.getPerspective().isFirstPerson() && !p.isInvisible()) {
            Vec3d head = p.getLerpedPos(td).add(0, p.getHeight() + 0.02, 0);
            ring(head, 0.62, 140, head.add(0, 0.32, 0), 0.001, 220);
            ring(head, 0.62, 255, head, 0.59, 255);
        }
        if (Storm.ON[3]) for (int i = 1; i < trail.size(); i++) {
            Point a = trail.get(i - 1), b = trail.get(i);
            if (a.pos.squaredDistanceTo(b.pos) > 16) continue;
            int ca = Storm.color(i, (int) Math.max(0, 160 * (1 - (now - a.time) / 800.0)));
            int cb = Storm.color(i + 1, (int) Math.max(0, 160 * (1 - (now - b.time) / 800.0)));
            quad(a.pos.add(0, 0.1, 0), ca, b.pos.add(0, 0.1, 0), cb, b.pos.add(0, 0.9, 0), cb, a.pos.add(0, 0.9, 0), ca);
        }
        if (Storm.ON[2]) for (Point c : circles) {
            double t = Math.min(1, (now - c.time) / 1200.0), r = 0.2 + 1.3 * (1 - Math.pow(1 - t, 3));
            int a = (int) (230 * (1 - t));
            ring(c.pos, r, a, c.pos, r - 0.25, 0);
            ring(c.pos, r, a, c.pos, r + 0.05, 0);
        }
        // только если цель реально видно: без подсветки сквозь стены
        if (Storm.ON[0] && target != null && p.canSee(target) && !target.isInvisible()) {
            double wave = Math.sin(now / 350.0), h = target.getHeight(), r = target.getWidth() * 0.9;
            Vec3d c = target.getLerpedPos(td).add(0, h * (0.5 + 0.5 * wave), 0);
            ring(c, r, 230, c.add(0, -Math.cos(now / 350.0) * 0.4, 0), r, 0);
        }
        if (Storm.ON[1]) {
            var q = ctx.camera().getRotation();
            var right = q.transform(new Vector3f(1, 0, 0));
            var up = q.transform(new Vector3f(0, 1, 0));
            for (Spark s : sparks) {
                double t = (now - s.time) / 1000.0;
                Vec3d c = s.pos.add(s.vel.multiply(t)).add(0, -3 * t * t, 0);
                double size = 0.06 * Math.max(0, 1 - t / 0.9);
                Vec3d x = new Vec3d(right.x, right.y, right.z).multiply(size), y = new Vec3d(up.x, up.y, up.z).multiply(size);
                int col = Storm.color((int) (s.vel.x * 5), 255);
                quad(c.add(x), col, c.add(y), col, c.subtract(x), col, c.subtract(y), col);
            }
        }

        var built = buf.endNullable();
        if (built != null) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
            BufferRenderer.drawWithGlobalProgram(built);
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
        ms.pop();
    }
}
