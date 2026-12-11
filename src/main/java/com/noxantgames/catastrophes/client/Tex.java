package com.noxantgames.catastrophes.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Toutes les textures sont générées par code (bruit procédural) : aucun fichier PNG à fournir. */
final class Tex {
    static ResourceLocation GLOW, BEAM, SMOKE, FIRE, RING, WAVE, STORM, CLOUDT, RAYS, FIREA, SMOKEA, VIG, WHITE, PENTA, LAVA, ROCK;
    private static boolean ready;

    private Tex() {}

    interface Px { int at(float u, float v); }

    static float sm(float a, float b, float x) {
        float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    static float hash(int x, int y, int s) {
        int h = x * 374761393 + y * 668265263 + s * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xffff) / 65535f;
    }

    private static float lat(int x, int y, int s, int px, int py) {
        if (px > 0) x = Math.floorMod(x, px);
        if (py > 0) y = Math.floorMod(y, py);
        return hash(x, y, s);
    }

    static float vn(float x, float y, int s, int px, int py) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        float fx = x - xi, fy = y - yi;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        float a = lat(xi, yi, s, px, py), b = lat(xi + 1, yi, s, px, py);
        float c = lat(xi, yi + 1, s, px, py), d = lat(xi + 1, yi + 1, s, px, py);
        return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fy;
    }

    static float fbm(float x, float y, int s, int oct, int px, int py) {
        float sum = 0, amp = 0.5f, norm = 0, f = 1;
        for (int i = 0; i < oct; i++) {
            sum += amp * vn(x * f, y * f, s + i * 7, px > 0 ? px * (int) f : 0, py > 0 ? py * (int) f : 0);
            norm += amp; amp *= 0.5f; f *= 2;
        }
        return sum / norm;
    }

    static int c(int r, int g, int b, float a) {
        r = Math.max(0, Math.min(255, r)); g = Math.max(0, Math.min(255, g)); b = Math.max(0, Math.min(255, b));
        int ai = (int) (Math.max(0, Math.min(1, a)) * 255);
        return (ai << 24) | (b << 16) | (g << 8) | r;
    }

    /** Si assets/catastrophes/textures/fx/<nom>.png existe dans le mod/resource pack, il remplace la texture générée. */
    private static ResourceLocation tryLoad(String name) {
        try {
            java.nio.file.Path ext = Config.texDir().resolve(name + ".png");
            if (java.nio.file.Files.exists(ext)) {
                try (java.io.InputStream in = java.nio.file.Files.newInputStream(ext)) {
                    DynamicTexture tx = new DynamicTexture(NativeImage.read(in));
                    tx.setFilter(true, false);
                    ResourceLocation rl = ResourceLocation.fromNamespaceAndPath("catastrophes", name);
                    Minecraft.getInstance().getTextureManager().register(rl, tx);
                    return rl;
                }
            }
            var opt = Minecraft.getInstance().getResourceManager()
                    .getResource(ResourceLocation.fromNamespaceAndPath("catastrophes", "textures/fx/" + name + ".png"));
            if (opt.isEmpty()) return null;
            try (java.io.InputStream in = opt.get().open()) {
                DynamicTexture tx = new DynamicTexture(NativeImage.read(in));
                tx.setFilter(true, false);
                ResourceLocation rl = ResourceLocation.fromNamespaceAndPath("catastrophes", name);
                Minecraft.getInstance().getTextureManager().register(rl, tx);
                return rl;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static float segDist(float px, float py, float ax, float ay, float bx, float by) {
        float vx = bx - ax, vy = by - ay, wx = px - ax, wy = py - ay;
        float tt = Math.max(0, Math.min(1, (wx * vx + wy * vy) / (vx * vx + vy * vy)));
        float dx = wx - vx * tt, dy = wy - vy * tt;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    /** Copie chaque texture générée dans config/cataclysm/textures/_generated/ : à copier un niveau plus haut puis à retoucher. */
    private static void exportGen(String name, NativeImage img) {
        try {
            java.nio.file.Path f = Config.texDir().resolve("_generated").resolve(name + ".png");
            java.nio.file.Files.createDirectories(f.getParent());
            img.writeToFile(f);
        } catch (Exception ignored) { }
    }

    interface PxF { int at(float u, float v, float tn); }

    /** Bruit qui boucle dans le temps (tn de 0 à 1) : l'animation reboucle sans saut. */
    private static float loopN(float x, float y, float tn, int s, int oct, float P) {
        float a = fbm(x, y + tn * P, s, oct, 0, 0), b = fbm(x, y + (tn - 1) * P, s, oct, 0, 0);
        return a * (1 - tn) + b * tn;
    }

    /** Atlas 4x4 = 16 images animées (512x512). */
    private static ResourceLocation makeAtlas(String name, PxF p) {
        ResourceLocation o = tryLoad(name);
        if (o != null) return o;
        int S = 512, F = 128;
        NativeImage img = new NativeImage(S, S, false);
        for (int y = 0; y < S; y++)
            for (int x = 0; x < S; x++) {
                int fi = (y / F) * 4 + (x / F);
                img.setPixelRGBA(x, y, p.at(((x % F) + 0.5f) / F, ((y % F) + 0.5f) / F, fi / 16f));
            }
        exportGen(name, img);
        DynamicTexture t = new DynamicTexture(img);
        t.setFilter(true, false);
        ResourceLocation rl = ResourceLocation.fromNamespaceAndPath("catastrophes", name);
        Minecraft.getInstance().getTextureManager().register(rl, t);
        return rl;
    }

    private static ResourceLocation make(String name, int size, Px p) {
        ResourceLocation o = tryLoad(name);
        if (o != null) return o;
        NativeImage img = new NativeImage(size, size, false);
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++)
                img.setPixelRGBA(x, y, p.at((x + 0.5f) / size, (y + 0.5f) / size));
        exportGen(name, img);
        DynamicTexture t = new DynamicTexture(img);
        t.setFilter(true, false);
        ResourceLocation rl = ResourceLocation.fromNamespaceAndPath("catastrophes", name);
        Minecraft.getInstance().getTextureManager().register(rl, t);
        return rl;
    }

    static void init() {
        if (ready) return;
        ready = true;
        GLOW = make("glow", 128, (u, v) -> {
            float r = (float) Math.sqrt((u - .5f) * (u - .5f) + (v - .5f) * (v - .5f)) * 2;
            return c(255, 255, 255, (float) Math.pow(Math.max(0, 1 - r), 2.2));
        });
        BEAM = make("beam", 128, (u, v) -> {
            float d = Math.abs(u - .5f) * 2;
            float core = (float) Math.exp(-d * d * 6), soft = (float) Math.exp(-d * d * 1.5) * 0.35f;
            float n = fbm(u * 6, v * 3, 11, 3, 0, 0);
            return c(255, 255, 255, (core + soft) * (0.75f + 0.25f * n) * (1 - sm(0.9f, 1f, d)));
        });
        SMOKE = make("smoke", 256, (u, v) -> {
            float wx = fbm(u * 3 + 1.7f, v * 3 + 9.2f, 21, 3, 0, 0) - 0.5f, wy = fbm(u * 3 + 8.3f, v * 3 + 2.8f, 22, 3, 0, 0) - 0.5f;
            float x = u + wx * 0.5f, y = v + wy * 0.5f;
            float r = (float) Math.sqrt((x - .5f) * (x - .5f) + (y - .5f) * (y - .5f)) * 2;
            float body = fbm(x * 4, y * 4, 23, 5, 0, 0);
            float r0 = (float) Math.sqrt((u - .5f) * (u - .5f) + (v - .5f) * (v - .5f)) * 2;
            float mask = (1 - sm(0.2f, 0.95f, r + (body - 0.5f) * 0.7f)) * (1 - sm(0.7f, 0.97f, r0));
            float lit = Math.max(0, Math.min(1, 0.6f + (0.5f - v) * 0.6f + (0.5f - u) * 0.25f));
            int g = (int) (255 * (0.4f + 0.6f * lit * (0.55f + 0.45f * body)));
            return c(g, g, g, Math.min(1, mask * (0.5f + 0.7f * body)));
        });
        FIRE = make("fire", 256, (u, v) -> {
            float wx = fbm(u * 3 + 4.1f, v * 3 + 1.3f, 31, 3, 0, 0) - 0.5f, wy = fbm(u * 3 + 6.7f, v * 3 + 7.7f, 32, 3, 0, 0) - 0.5f;
            float x = u + wx * 0.6f, y = v + wy * 0.6f;
            float r = (float) Math.sqrt((x - .5f) * (x - .5f) + (y - .5f) * (y - .5f)) * 2;
            float body = fbm(x * 5, y * 5, 33, 5, 0, 0);
            float r0 = (float) Math.sqrt((u - .5f) * (u - .5f) + (v - .5f) * (v - .5f)) * 2;
            float mask = (1 - sm(0.15f, 0.95f, r + (body - 0.5f) * 0.8f)) * (1 - sm(0.7f, 0.97f, r0));
            float i = Math.max(0, Math.min(1, mask * (0.4f + 0.9f * body) * 1.35f));
            return c(255, (int) (40 + 215 * Math.pow(i, 1.6)), (int) (10 + 190 * Math.pow(i, 3.5)), (float) Math.pow(i, 0.8));
        });
        FIREA = makeAtlas("firea", (u, v, tn) -> {
            float wx = loopN(u * 2.5f + 1.1f, v * 2.5f + 4.4f, tn, 31, 3, 3f) - 0.5f, wy = loopN(u * 2.5f + 7.7f, v * 2.5f + 2.2f, tn, 32, 3, 3f) - 0.5f;
            float x = u + wx * 0.6f, y = v + wy * 0.6f;
            float r = (float) Math.sqrt((x - .5f) * (x - .5f) + (y - .5f) * (y - .5f)) * 2;
            float r0 = (float) Math.sqrt((u - .5f) * (u - .5f) + (v - .5f) * (v - .5f)) * 2;
            float body = loopN(x * 4, y * 4, tn, 33, 4, 3f), fine = loopN(x * 10, y * 10, tn, 34, 3, 3f);
            float dens = body * 0.8f + fine * 0.35f - 0.1f;
            float mask = (1 - sm(0.1f, 0.9f, r + (body - 0.5f) * 0.7f + (y - 0.5f) * 0.25f)) * (1 - sm(0.72f, 0.98f, r0));
            float i = Math.max(0, Math.min(1, mask * dens * 2.0f));
            return c(255, (int) (30 + 225 * Math.pow(i, 1.5)), (int) (5 + 200 * Math.pow(i, 3.2)), (float) Math.pow(i, 0.9));
        });
        SMOKEA = makeAtlas("smokea", (u, v, tn) -> {
            float wx = loopN(u * 2.5f + 1.7f, v * 2.5f + 9.2f, tn, 21, 3, 1.5f) - 0.5f, wy = loopN(u * 2.5f + 8.3f, v * 2.5f + 2.8f, tn, 22, 3, 1.5f) - 0.5f;
            float x = u + wx * 0.6f, y = v + wy * 0.6f;
            float r = (float) Math.sqrt((x - .5f) * (x - .5f) + (y - .5f) * (y - .5f)) * 2;
            float r0 = (float) Math.sqrt((u - .5f) * (u - .5f) + (v - .5f) * (v - .5f)) * 2;
            float big = loopN(x * 3, y * 3, tn, 23, 4, 1.5f), fine = loopN(x * 11, y * 11, tn, 24, 4, 1.5f);
            float dens = big * 0.75f + fine * 0.45f - 0.2f;
            float falloff = 1 - sm(0.1f, 0.9f, r + (big - 0.5f) * 0.5f);
            float a = Math.max(0, Math.min(1, dens * 1.6f)) * falloff * (1 - sm(0.72f, 0.98f, r0));
            a = a * a * (3 - 2 * a);
            float light = Math.max(0, Math.min(1, 0.55f + (0.35f - x) * 0.6f + (0.3f - y) * 0.72f));
            float shade = 0.25f + 0.75f * light * (1 - 0.55f * dens);
            int g = (int) (255 * Math.max(0, Math.min(1, shade)));
            return c(g, g, g, a * 0.9f);
        });
        PENTA = make("penta", 256, (u, v) -> {
            float x = (u - .5f) * 2, y = (v - .5f) * 2, r = (float) Math.sqrt(x * x + y * y);
            float a = (float) Math.exp(-Math.pow((r - 0.92f) * 60, 2));
            a = Math.max(a, (float) Math.exp(-Math.pow((r - 0.84f) * 45, 2)) * 0.8f);
            a = Math.max(a, (float) Math.exp(-Math.pow((r - 0.30f) * 55, 2)) * 0.6f);
            float d = 9;
            for (int k = 0; k < 5; k++) {
                double a0 = Math.toRadians(k * 72 - 90), a1 = Math.toRadians(((k + 2) % 5) * 72 - 90);
                d = Math.min(d, segDist(x, y, (float) Math.cos(a0) * 0.80f, (float) Math.sin(a0) * 0.80f, (float) Math.cos(a1) * 0.80f, (float) Math.sin(a1) * 0.80f));
            }
            a = Math.max(a, (float) Math.exp(-d * d * 2600));
            float th = (float) Math.atan2(y, x);
            if (r > 0.855f && r < 0.905f) a = Math.max(a, sm(0.85f, 1f, (float) Math.abs(Math.sin(th * 24))) * 0.7f);
            a = Math.max(a, 0.16f * (1 - sm(0f, 0.95f, r)));
            a *= 1 - sm(0.95f, 1f, r);
            return c(255, 255, 255, a);
        });
        LAVA = make("lava", 256, (u, v) -> {
            float n = fbm(u * 6, v * 6, 101, 4, 6, 6), m = fbm(u * 12 + 5, v * 12, 102, 3, 12, 12);
            float crack = 1 - Math.abs(2 * n - 1);
            float glow = (float) Math.pow(Math.max(0, crack), 5);
            glow = Math.min(1, glow * 1.4f + 0.25f * m * m);
            return c((int) (40 + 215 * glow), (int) (8 + 170 * Math.pow(glow, 1.6)), (int) (4 + 70 * Math.pow(glow, 3)), 0.45f + 0.55f * glow);
        });
        ROCK = make("rock", 128, (u, v) -> {
            float x = (u - .5f) * 2, y = (v - .5f) * 2, r = (float) Math.sqrt(x * x + y * y);
            float shape = fbm(u * 3 + 7, v * 3 + 3, 111, 3, 0, 0);
            float mask = 1 - sm(0.62f, 0.82f, r + (shape - 0.5f) * 0.7f);
            float surf = fbm(u * 9, v * 9, 112, 4, 0, 0);
            float lit = Math.max(0, Math.min(1, 0.55f + (-x * 0.5f - y * 0.6f) * 0.5f));
            float crack = (float) Math.pow(Math.max(0, 1 - Math.abs(2 * fbm(u * 7 + 2, v * 7 + 9, 113, 3, 0, 0) - 1)), 6);
            int base = (int) (255 * (0.18f + 0.35f * surf * lit + 0.1f));
            return c(Math.min(255, base + (int) (230 * crack)), Math.min(255, (int) (base * 0.9f) + (int) (110 * crack)), (int) (base * 0.8f), mask);
        });
        WHITE = make("white", 4, (u, v) -> c(255, 255, 255, 1f));
        VIG = make("vig", 128, (u, v) -> {
            float r = (float) Math.sqrt((u - .5f) * (u - .5f) + (v - .5f) * (v - .5f)) * 2f;
            return c(0, 0, 0, sm(0.45f, 1.25f, r));
        });
        RAYS = make("rays", 256, (u, v) -> {
            float dx = u - .5f, dy = v - .5f, r = (float) Math.sqrt(dx * dx + dy * dy) * 2;
            float th = (float) Math.atan2(dy, dx);
            float n = fbm((float) Math.cos(th) * 5 + 10, (float) Math.sin(th) * 5 + 10, 81, 4, 0, 0);
            float streak = (float) Math.pow(Math.max(0, n * 1.6f - 0.35f), 2.0);
            float a = streak * (float) Math.exp(-r * 2.2) * (1 - sm(0.85f, 1f, r)) * 1.8f + (float) Math.exp(-r * 9) * 0.9f;
            return c(255, 255, 255, a);
        });
        RING = make("ring", 256, (u, v) -> {
            float dx = u - .5f, dy = v - .5f, r = (float) Math.sqrt(dx * dx + dy * dy) * 2;
            float th = (float) Math.atan2(dy, dx);
            float n = fbm((float) Math.cos(th) * 3 + 5, (float) Math.sin(th) * 3 + 5, 41, 3, 0, 0);
            float d = Math.abs(r - 0.9f);
            float a = (float) Math.exp(-d * d * 900) * (0.55f + 0.7f * n);
            if (r < 0.9f) a += 0.12f * (float) Math.pow(r / 0.9f, 3) * n;
            if (r > 1f) a = 0;
            return c(255, 255, 255, a);
        });
        WAVE = make("wave", 256, (u, v) -> {
            float n1 = fbm(u * 8, v * 8, 51, 4, 8, 8), n2 = fbm(u * 16 + 3, v * 4, 52, 3, 16, 4), n3 = fbm(u * 4, v * 12, 53, 3, 4, 12);
            float lum = 0.38f + 0.5f * n1 + 0.25f * (n3 - 0.5f);
            float hi = (float) Math.pow(Math.max(0, n2 - 0.55f) * 2.2f, 2);
            float g = Math.max(0, Math.min(1, lum * 0.9f + hi * 0.6f));
            int gi = (int) (g * 255);
            return c(gi, gi, gi, 0.92f);
        });
        STORM = make("storm", 256, (u, v) -> {
            float dx = u - .5f, dy = v - .5f, rho = (float) Math.sqrt(dx * dx + dy * dy) * 2;
            float th = (float) Math.atan2(dy, dx);
            float sx = rho * (float) Math.cos(th + rho * 7) * 6, sy = rho * (float) Math.sin(th + rho * 7) * 6;
            float n = fbm(sx + 10, sy + 10, 61, 5, 0, 0);
            float a = Math.max(0, Math.min(1, n * 1.6f - 0.2f)) * sm(0.07f, 0.2f, rho) * (1 - sm(0.7f, 1f, rho));
            int g = (int) (70 + 90 * n);
            return c(g, g, g + 8, a);
        });
        CLOUDT = make("cloudt", 256, (u, v) -> {
            float n = fbm(u * 6, v * 3, 71, 5, 6, 3);
            int g = (int) (120 + 100 * n);
            return c(g, g, g, Math.max(0, Math.min(1, (n - 0.3f) * 2.2f)));
        });
    }
}
