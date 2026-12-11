package com.noxantgames.catastrophes.client;

import com.noxantgames.catastrophes.FxPayload;
import java.util.Random;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** Les 6 catastrophes, rendues côté client avec textures procédurales, lumière additive et flashs. */
final class Effects {
    private Effects() {}

    static final double TAU = Math.PI * 2;

    static double h(int i, int s) { return Tex.hash(i, s, 777); }

    /** Nombre de sprites selon le réglage quality (low / medium / high). */
    static int q(int n) { return Math.max(3, Math.round(n * Config.quality)); }

    static double dist2d(Vec3 p, double x, double z) {
        return Math.sqrt((p.x - x) * (p.x - x) + (p.z - z) * (p.z - z));
    }

    /** Champignon de fumée continu : tige dense + chapeau en volutes, braises orange qui refroidissent en gris. */
    static void mushroom(double x, double base, double z, double R, double tb, double life) {
        if (tb < 0 || tb > life) return;
        double fade = 1 - Gfx.sm(life - 5, life, tb);
        double top = Math.max(2, Math.min(tb * 60, R * 2.2 + 30));
        double stemR = R * 0.12 + 3, capR = R * 0.55 + 9;
        double cs = Math.min(1, tb / 6.0) * Gfx.sm(R * 0.3, R * 0.8, top);
        double heat = Math.max(0, 1 - tb / 12.0);
        Gfx.Puffs p = new Gfx.Puffs();
        int NS = q(100);
        for (int i = 0; i < NS; i++) {
            double hf = (i + 0.5) / NS, hy = top * hf, ang = i * 2.4 + tb * 0.5;
            double wob = Math.sin(hy * 0.08 - tb * 1.2 + i) * stemR * 0.35, lat = stemR * (0.25 + 0.5 * h(i, 6));
            double sz = stemR * (2.2 + 1.3 * (1 - hf) + 0.9 * h(i, 7)) * (1 + 0.02 * tb);
            int g = (int) ((0.4 + 0.35 * h(i, 1)) * 190);
            int c = Gfx.mix(Gfx.rgb(g, g, g + 4), 0xFF8A3A, heat * (0.3 + 0.7 * (1 - hf)));
            p.add(x + Math.cos(ang) * lat + wob, base + hy, z + Math.sin(ang) * lat, sz, i * 1.7 + tb * 0.12, c, 0.55 * fade);
        }
        if (cs > 0.02) {
            for (int i = 0; i < q(260); i++) {
                double phi = h(i, 11) * TAU + tb * 0.15, psi = h(i, 12) * TAU;
                double rr = (capR * 0.75 + capR * 0.4 * Math.cos(psi)) * cs, yy = capR * 0.4 * Math.sin(psi) * 0.9 * cs;
                double lit = 0.5 + 0.5 * Math.sin(psi);
                int g = (int) (90 + 110 * lit);
                int c = Gfx.mix(Gfx.rgb(g, g, g + 6), 0xFF8A3A, Math.min(1, heat * (0.9 * (1 - lit) + 0.3) + Math.max(0, 1 - tb / 16.0) * 0.2));
                p.add(x + Math.cos(phi) * rr, base + top + yy, z + Math.sin(phi) * rr,
                        capR * (0.35 + 0.4 * h(i, 13)) * (1 + 0.02 * tb), i * 0.9 + tb * 0.08, c, 0.5 * fade);
            }
            for (int i = 0; i < q(50); i++) {
                double phi = h(i, 21) * TAU, rr = capR * 0.65 * Math.sqrt(h(i, 22)) * cs;
                int g = (int) (110 + 60 * h(i, 23));
                p.add(x + Math.cos(phi) * rr, base + top + (h(i, 24) - 0.4) * capR * 0.5 * cs, z + Math.sin(phi) * rr,
                        capR * 0.7, i * 1.3, Gfx.mix(Gfx.rgb(g, g, g + 6), 0xFF9A46, heat * 0.6), 0.5 * fade);
            }
        }
        double skirt = Math.min(tb * 25, R * 1.3);
        int nk = q(36);
        for (int i = 0; i < nk; i++) {
            double a = i * TAU / nk + h(i, 31);
            p.add(x + Math.cos(a) * skirt, base + 2, z + Math.sin(a) * skirt, R * 0.35 + 6, i * 2.1,
                    0x8C7A66, 0.45 * fade * Math.max(0, 1 - tb / life));
        }
        p.flush();
        if (heat > 0.02) {
            Gfx.begin(Tex.FIREA, true);
            for (int i = 0; i < q(50); i++) {
                double phi = h(i, 41) * TAU, r;
                double py;
                if (i < 28) { r = capR * 0.55 * Math.sqrt(h(i, 42)) * cs; py = base + top + (h(i, 43) - 0.5) * capR * 0.4 * cs; }
                else { r = stemR * 0.5; py = base + top * h(i, 44) * 0.75; }
                double sz = capR * 0.9 * (0.6 + 0.4 * h(i, 45));
                Gfx.flipF(x + Math.cos(phi) * r, py, z + Math.sin(phi) * r, sz, sz, i * 0.9, 0xFFFFFF, heat * 0.55 * fade);
            }
            Gfx.end();
        }
    }

    /** Explosion volumétrique : boule de feu qui monte et refroidit, poussière rasante, débris, étincelles, lumière au sol. */
    static void blast(double x, double y, double z, double R, double tb) {
        if (tb < 0) return;
        double life = 4.5;
        if (tb < life) {
            double la = Math.max(0, 1 - tb / life);
            Gfx.begin(Tex.GLOW, true);
            Gfx.flat(x, y + 0.5, z, R * 4 * (0.6 + 0.4 * Math.min(1, tb)), 0, 0xFF7A28, 0.3 * la * (0.85 + 0.15 * Math.sin(tb * 30)));
            Gfx.end();
        }
        double ex = 1 - Math.pow(1 - Math.min(1, tb / 1.2), 2);
        double rad = R * (0.5 + 1.6 * ex), rise = R * 0.9 * Math.min(1, tb / 3.0), fa = Math.max(0, 1 - tb / 3.8);
        if (fa > 0) {
            Gfx.begin(Tex.FIREA, true);
            for (int i = 0; i < q(110); i++) {
                double a = h(i, 1) * TAU, b = Math.acos(2 * h(i, 2) - 1), rr = rad * Math.cbrt(h(i, 3));
                double sz = rad * (0.35 + 0.35 * h(i, 4));
                Gfx.flipF(x + Math.sin(b) * Math.cos(a) * rr, y + rise + rad * 0.45 + Math.cos(b) * rr * 0.8, z + Math.sin(b) * Math.sin(a) * rr,
                        sz, sz, i * 0.7 + tb * (h(i, 6) - 0.5) * 3, 0xFFFFFF, fa * (0.22 + 0.35 * h(i, 5)));
            }
            Gfx.end();
        }
        Gfx.Puffs pf = new Gfx.Puffs();
        double cool = Gfx.sm(0.6, 2.0, tb) * (1 - Gfx.sm(8, 14, tb));
        if (cool > 0)
            for (int i = 0; i < q(90); i++) {
                double a = h(i, 21) * TAU, b = Math.acos(2 * h(i, 22) - 1), rr = rad * 1.1 * Math.cbrt(h(i, 23));
                pf.add(x + Math.sin(b) * Math.cos(a) * rr, y + rise + rad * 0.5 + Math.cos(b) * rr * 0.8, z + Math.sin(b) * Math.sin(a) * rr,
                        rad * (0.22 + 0.25 * h(i, 24)) * (1 + 0.05 * tb), i * 1.3, Gfx.mix(0x4A3C34, 0x1E1A18, h(i, 25)), 0.3 * cool);
            }
        double surge = R * 3.2 * (1 - Math.exp(-tb * 0.9)), da = (1 - Gfx.sm(6, 14, tb)) * 0.5;
        int ns2 = q(110);
        for (int i = 0; i < ns2; i++) {
            double a = i * TAU / ns2 + h(i, 9) * 0.3, r = surge * (0.85 + 0.3 * h(i, 10));
            pf.add(x + Math.cos(a) * r, y + 2 + R * 0.12 * h(i, 11), z + Math.sin(a) * r, R * (0.16 + 0.12 * h(i, 12)) + 3, i * 1.9 + tb * 0.2,
                    Gfx.mix(0xA08C74, 0x6E6258, h(i, 13)), da * (0.45 + 0.4 * h(i, 14)));
        }
        for (int i = 0; i < q(40); i++) {
            double ang = h(i, 15) * TAU, sp = R * (0.8 + 2.2 * h(i, 16)), vy = R * (1.5 + 2.5 * h(i, 17));
            double py = y + vy * tb - 9 * tb * tb * Math.max(1, R / 15);
            if (py < y) continue;
            pf.add(x + Math.cos(ang) * sp * tb * 0.8, py, z + Math.sin(ang) * sp * tb * 0.8, 1.8 + R * 0.05, i, 0x2A2420, 0.9 * (1 - Gfx.sm(3, 5, tb)));
        }
        if (tb < 6) {
            double ringR = R * 3.2 * (1 - Math.exp(-tb * 0.9)) * 0.95, ra = 0.35 * (1 - Gfx.sm(2, 6, tb)) * Gfx.sm(0.15, 0.5, tb);
            for (int i = 0; i < 90; i++) {
                double a = i * TAU / 90 + h(i, 51) * 0.2;
                pf.add(x + Math.cos(a) * ringR, y + R * 0.2 + R * 0.1 * h(i, 52), z + Math.sin(a) * ringR, R * 0.12 + 3, i * 1.7, 0xF0F4FF, ra);
            }
        }
        pf.flush();
        if (tb < 4) {
            Gfx.begin(Tex.GLOW, true);
            for (int i = 0; i < q(90); i++) {
                double ang = h(i, 31) * TAU, sp = R * (1 + 3 * h(i, 32)), vy = R * (1 + 3 * h(i, 33));
                double ey = y + vy * tb - 9 * tb * tb * Math.max(1, R / 15);
                if (ey < y) continue;
                Gfx.bill(x + Math.cos(ang) * sp * tb * 0.9, ey, z + Math.sin(ang) * sp * tb * 0.9, 1.2, 1.2, 0, 0xFFB050, 1 - tb / 4);
            }
            Gfx.end();
        }
    }

    /** Flammes persistantes dans le cratère + braises qui montent (réalisme après l'explosion). */
    static void afterglow(double x, double y, double z, double R, double tb, double life) {
        if (tb < 1 || tb > life) return;
        double fade = 1 - Gfx.sm(life - 4, life, tb), ramp = Gfx.sm(1, 3, tb);
        Gfx.begin(Tex.FIREA, true);
        for (int i = 0; i < q(36); i++) {
            double a = h(i, 71) * TAU, r = R * 0.9 * Math.sqrt(h(i, 72)), fx = x + Math.cos(a) * r, fz = z + Math.sin(a) * r;
            double gy = Gfx.groundOr(fx, fz, y), sz = 3 + R * 0.12 * (0.5 + h(i, 73));
            Gfx.flipF(fx, gy + sz * 0.4, fz, sz, sz * 1.5, i * 1.3, 0xFFFFFF, 0.7 * fade * ramp * (0.6 + 0.4 * Math.sin(tb * 7 + i)));
        }
        Gfx.end();
        Gfx.begin(Tex.GLOW, true);
        for (int i = 0; i < q(70); i++) {
            double a = h(i, 74) * TAU, r = R * 1.2 * Math.sqrt(h(i, 75)), up = (tb * (2 + 3 * h(i, 76)) + h(i, 77) * 20) % 20;
            Gfx.bill(x + Math.cos(a) * r + Math.sin(tb + i) * 1.5, y + 2 + up, z + Math.sin(a) * r, 0.6, 0.6, 0, 0xFF9040, fade * ramp * (1 - up / 20) * 0.9);
        }
        Gfx.end();
    }

    // ------------------------------------------------------------------ BOMBE
    static final class Nuke extends ClientFx.Effect {
        static final int[] RAD = {20, 32, 46, 64, 90};
        final int lvl; final double x, y, z, R, maxSw, boomT = 81 / 20.0;

        Nuke(FxPayload p) {
            lvl = p.lvl(); x = p.x() + .5; y = p.y(); z = p.z() + .5;
            R = RAD[lvl - 1]; maxSw = R * 2.6;
        }

        @Override boolean done(double t) { return t > boomT + 36; }

        @Override
        void render(double t) {
            if (once(0, t, 0.3)) ClientFx.snd(SoundEvents.FIRECHARGE_USE, x, y + 60, z, 8f, 0.4f);
            if (once(1, t, boomT)) {
                ClientFx.snd(SoundEvents.LIGHTNING_BOLT_THUNDER, x, y, z, 12f, 0.5f);
                ClientFx.snd(SoundEvents.WITHER_BREAK_BLOCK, x, y, z, 10f, 0.4f);
                ClientFx.snd(SoundEvents.LIGHTNING_BOLT_IMPACT, x, y, z, 10f, 0.6f);
            }
            if (once(2, t, boomT + 1.5)) ClientFx.snd(SoundEvents.LIGHTNING_BOLT_THUNDER, x, y, z, 12f, 0.35f);
            if (once(3, t, boomT + 3.5)) ClientFx.snd(SoundEvents.ENDER_DRAGON_GROWL, x, y, z, 12f, 0.3f);
            if (t < boomT) {
                double hy = y + 130 - 32 * t;
                Gfx.begin(Tex.BEAM, true);
                Gfx.ribbon(x, y, z, x, hy, z, 1.2, 1.2, 0xFF3030, 0.25, 0, 1);
                Gfx.ribbon(x, hy, z, x, hy + 80, z, 5, 0.5, 0xFF8040, 0.9, 0, 1);
                Gfx.end();
                Gfx.begin(Tex.FIREA, true);
                for (int i = 0; i < 4; i++) Gfx.flipF(x, hy + i * 3, z, 14, 14, i + t * 4, 0xFFFFFF, 0.8);
                Gfx.end();
                Gfx.begin(Tex.GLOW, true);
                Gfx.bill(x, hy, z, 30, 30, 0, 0xFF4020, 0.55);
                Gfx.bill(x, hy, z, 10, 10, 0, 0xFFE0C0, 1);
                Gfx.end();
                return;
            }
            double tb = t - boomT, cy = y + R * 0.35;
            Gfx.begin(Tex.GLOW, true);
            Gfx.bill(x, cy, z, R * 14, R * 14, 0, 0xFFF2DC, Math.max(0, 1 - tb * 1.2));
            Gfx.bill(x, y + 2, z, R * 40, R * 0.9, 0, 0xBFD8FF, Math.max(0, 1 - tb / 1.6));
            Gfx.end();
            Gfx.begin(Tex.RAYS, true);
            Gfx.bill(x, cy, z, R * 22, R * 22, tb * 0.1, 0xFFE6C0, Math.max(0, 1 - tb / 1.6));
            Gfx.end();
            Gfx.begin(Tex.BEAM, true);
            Gfx.ribbon(x, y, z, x, y + R * 8, z, R * 0.5, R * 0.5, 0xFFF0D0, Math.max(0, 1 - tb / 1.2), 0, 1);
            Gfx.end();
            blast(x, y, z, R, tb);
            mushroom(x, y + 1, z, R, tb, 35);
            afterglow(x, y, z, R * 0.8, tb, 28);
        }

        @Override
        double[] grade(Vec3 p, double t) {
            double d = p.distanceTo(new Vec3(x, y, z)), prox = Math.max(0, 1 - d / (R * 14)), tb = t - boomT;
            if (tb < 0) return new double[]{0xB4, 0xC4, 0xE0, 0.35 * Math.min(1, t / boomT), 0.25 * Math.min(1, t / boomT)};
            double warm = 1 - Gfx.sm(2, 6, tb), fade = 1 - Gfx.sm(22, 32, tb);
            double r = 0xFF * warm + 0xD0 * (1 - warm), g = 0xC0 * warm + 0xB4 * (1 - warm), b = 0x80 * warm + 0x90 * (1 - warm);
            return new double[]{r, g, b, (0.6 * warm + 0.45 * (1 - warm)) * prox * fade, 0.5 * prox * fade};
        }

        @Override
        double[] glare(Vec3 p, double t) {
            double tb = t - boomT;
            double d = p.distanceTo(new Vec3(x, y, z)), prox = Math.max(0, 1 - d / (R * 14));
            if (tb < 0) return new double[]{x, y + 130 - 32 * t, z, 0.25, 0xFFB080};
            double s = Math.max(0, 1 - tb / 3.0) * prox;
            return s > 0.01 ? new double[]{x, y + R * 0.5, z, s, 0xFFE8C8} : null;
        }

        @Override
        int hud(Vec3 p, double t) {
            double tb = t - boomT;
            if (tb < 0) return 0;
            double d = p.distanceTo(new Vec3(x, y, z)), prox = Math.max(0, 1 - d / (R * 12));
            int flash = Gfx.argb(0xFFFFFF, Math.exp(-tb * 2.4) * prox);
            if ((flash >>> 24) > 4) return flash;
            return Gfx.argb(0xFF8A3A, 0.12 * prox * (1 - Gfx.sm(3, 10, tb)));
        }

        @Override
        float shake(Vec3 p, double t) {
            double tb = t - boomT;
            if (tb < 0 || tb > 7.5) return 0;
            return (float) (Math.max(0, 1 - p.distanceTo(new Vec3(x, y, z)) / (R * 7)) * (1 - tb / 7.5) * 1.2);
        }

        @Override
        float bars(Vec3 p, double t) {
            double tb = t - boomT;
            if (tb < 0 || tb > 9 || p.distanceTo(new Vec3(x, y, z)) > R * 14) return 0;
            return (float) (Math.min(1, tb / 0.4) * (1 - Gfx.sm(7, 9, tb)));
        }
    }

    // ------------------------------------------------------------- METEORITE
    static final class Meteor extends ClientFx.Effect {
        static final int[] CR = {5, 9, 14, 21, 30};
        final int lvl; final double tx, ty, tz, spd, tI, R, sx, sy, sz, dx, dy, dz;

        Meteor(FxPayload p) {
            lvl = p.lvl(); tx = p.x() + .5; ty = p.y() + 1; tz = p.z() + .5;
            double a = new Random(p.seed()).nextDouble() * TAU;
            sx = tx + Math.cos(a) * 140; sy = ty + 240; sz = tz + Math.sin(a) * 140;
            double vx = tx - sx, vy = ty - sy, vz = tz - sz, len = Math.sqrt(vx * vx + vy * vy + vz * vz);
            dx = vx / len; dy = vy / len; dz = vz / len;
            double spt = 3.0 + 0.6 * lvl;
            spd = spt * 20;
            tI = Math.ceil(Math.max(0, (len - (spt + 1)) / spt)) / 20.0;
            R = CR[lvl - 1];
        }

        @Override boolean done(double t) { return t > tI + 13; }

        @Override
        void render(double t) {
            if (once(0, t, Math.max(0, tI - 5))) ClientFx.snd(SoundEvents.FIRECHARGE_USE, tx, ty + 60, tz, 10f, 0.5f);
            if (once(1, t, Math.max(0, tI - 3))) ClientFx.snd(SoundEvents.ENDER_DRAGON_GROWL, tx, ty + 80, tz, 10f, 0.5f);
            if (once(2, t, tI)) {
                ClientFx.snd(SoundEvents.LIGHTNING_BOLT_THUNDER, tx, ty, tz, 12f, 0.5f);
                ClientFx.snd(SoundEvents.LIGHTNING_BOLT_IMPACT, tx, ty, tz, 10f, 0.7f);
                ClientFx.snd(SoundEvents.WITHER_BREAK_BLOCK, tx, ty, tz, 8f, 0.5f);
            }
            if (t < tI) {
                double hx = sx + dx * spd * t, hy = sy + dy * spd * t, hz = sz + dz * spd * t, s = 8 + lvl * 6;
                double flick = 0.85 + 0.15 * Math.sin(t * 37) + 0.05 * Math.sin(t * 91);
                Gfx.Puffs pf = new Gfx.Puffs();
                for (int k = 1; k <= 48; k++) {
                    double d = k * 5.0;
                    pf.add(hx - dx * d + Math.sin(k * 1.7) * s * 0.15, hy - dy * d, hz - dz * d + Math.cos(k * 1.3) * s * 0.15,
                            s * 0.7 + k * 0.9, k * 1.3, Gfx.mix(0x7A5A40, 0x202020, k / 48.0), 0.5 * (1 - k / 48.0));
                }
                pf.flush();
                Gfx.begin(Tex.FIREA, true);
                for (int k = 0; k < 40; k++) {
                    double d = k * 3.2, z2 = s * (1.7 - 0.03 * k);
                    Gfx.flipF(hx - dx * d, hy - dy * d, hz - dz * d, z2, z2, k * 0.9 + t * 3, 0xFFFFFF, Math.pow(1 - k / 40.0, 1.4) * 0.8);
                }
                for (int i = 0; i < 5; i++) {
                    double z2 = s * (1.3 + 0.3 * h(i, 1));
                    Gfx.flipF(hx + (h(i, 2) - .5) * s * 0.5, hy + (h(i, 3) - .5) * s * 0.5, hz + (h(i, 4) - .5) * s * 0.5, z2, z2, i * 1.7 + t * 6, 0xFFFFFF, 0.95);
                }
                for (int i = 0; i < 6; i++) {
                    double ox = (h(i, 5) - .5) * s * 3, oy = (h(i, 6) - .5) * s * 3, oz = (h(i, 7) - .5) * s * 3, fs = s * (0.35 + 0.25 * h(i, 8));
                    for (int k = 0; k < 8; k++)
                        Gfx.flipF(hx + ox - dx * k * fs * 0.9, hy + oy - dy * k * fs * 0.9, hz + oz - dz * k * fs * 0.9,
                                fs * (1 - k / 10.0), fs * (1 - k / 10.0), i + k, 0xFFFFFF, 0.7 * (1 - k / 8.0));
                }
                Gfx.end();
                Gfx.begin(Tex.ROCK, false);
                Gfx.bill(hx, hy, hz, s * 1.2, s * 1.2, t * 2, 0xFFFFFF, 0.98);
                Gfx.end();
                Gfx.begin(Tex.BEAM, true);
                Gfx.ribbon(hx, hy, hz, hx - dx * 220, hy - dy * 220, hz - dz * 220, s * 1.1, s * 0.2, 0xFFA040, 0.85 * flick, 0, 1);
                Gfx.ribbon(hx, hy, hz, hx - dx * 140, hy - dy * 140, hz - dz * 140, s * 0.45, 0.2, 0xFFFFFF, 0.9, 0, 1);
                Gfx.end();
                Gfx.begin(Tex.GLOW, true);
                Gfx.bill(hx, hy, hz, s * 9, s * 9, 0, 0xFF8030, 0.5 * flick);
                Gfx.bill(hx, hy, hz, s * 3, s * 3, 0, 0xFFFFFF, 1);
                for (int i = 0; i < 60; i++) {
                    double d = h(i, 9) * 160, lat = s * 0.7 * (h(i, 10) - .5) * 2, sp = 1.2 + h(i, 11) * 1.8;
                    Gfx.bill(hx - dx * d + lat * Math.sin(i), hy - dy * d + lat * Math.cos(i), hz - dz * d, sp, sp, 0, 0xFFD090, 0.8 * (1 - d / 160));
                }
                Gfx.end();
                Gfx.begin(Tex.RAYS, true);
                Gfx.bill(hx, hy, hz, s * 10, s * 10, t * 0.8, 0xFFC080, 0.3 * flick);
                Gfx.end();
                return;
            }
            double ta = t - tI, rb = R * 1.3;
            Gfx.begin(Tex.GLOW, true);
            Gfx.bill(tx, ty + R * 0.4, tz, R * 10, R * 10, 0, 0xFFE8C8, Math.max(0, 1 - ta * 1.6));
            Gfx.bill(tx, ty + 1.5, tz, R * 24, R * 0.6, 0, 0xFFE0B0, Math.max(0, 1 - ta));
            Gfx.end();
            Gfx.begin(Tex.RAYS, true);
            Gfx.bill(tx, ty + R * 0.4, tz, R * 14, R * 14, ta * 0.1, 0xFFE0B8, Math.max(0, 1 - ta / 1.2));
            Gfx.end();
            blast(tx, ty, tz, rb, ta);
            mushroom(tx, ty, tz, R * 1.4, ta, 12);
            afterglow(tx, ty, tz, R * 1.2, ta, 10);
        }

        double[] head(double t) {
            return new double[]{sx + dx * spd * t, sy + dy * spd * t, sz + dz * spd * t};
        }

        @Override
        double[] grade(Vec3 p, double t) {
            if (t < tI) {
                double[] hd = head(t);
                double d = p.distanceTo(new Vec3(hd[0], hd[1], hd[2]));
                return new double[]{0xFF, 0xD0, 0xA0, 0.2 * Math.max(0, 1 - d / 600), 0.1};
            }
            double ta = t - tI, prox = Math.max(0, 1 - p.distanceTo(new Vec3(tx, ty, tz)) / (R * 16));
            return new double[]{0xFF, 0xB8, 0x80, 0.5 * prox * (1 - Gfx.sm(1, 8, ta)), 0.4 * prox * (1 - Gfx.sm(3, 9, ta))};
        }

        @Override
        double[] glare(Vec3 p, double t) {
            if (t < tI) {
                double[] hd = head(t);
                return new double[]{hd[0], hd[1], hd[2], 0.6, 0xFFB070};
            }
            double ta = t - tI, s = Math.max(0, 1 - ta / 2.0) * Math.max(0, 1 - p.distanceTo(new Vec3(tx, ty, tz)) / (R * 16));
            return s > 0.01 ? new double[]{tx, ty + R * 0.4, tz, s, 0xFFE0B8} : null;
        }

        @Override
        int hud(Vec3 p, double t) {
            if (t < tI) {
                double[] hd = head(t);
                double d = p.distanceTo(new Vec3(hd[0], hd[1], hd[2]));
                return Gfx.argb(0xFF7A30, 0.10 * Math.max(0, 1 - d / 500) * (t / Math.max(tI, 0.1)));
            }
            double ta = t - tI;
            return Gfx.argb(0xFFEEDD, Math.max(0, 1 - ta / 1.2) * Math.max(0, 1 - p.distanceTo(new Vec3(tx, ty, tz)) / (R * 14)));
        }

        @Override
        float shake(Vec3 p, double t) {
            if (t < tI) {
                double[] hd = head(t);
                return (float) (Math.max(0, 1 - p.distanceTo(new Vec3(hd[0], hd[1], hd[2])) / 400) * 0.5);
            }
            double ta = t - tI;
            if (ta > 2.5) return 0;
            return (float) (Math.max(0, 1 - p.distanceTo(new Vec3(tx, ty, tz)) / (R * 8)) * (1 - ta / 2.5) * 1.1);
        }

        @Override
        float bars(Vec3 p, double t) {
            double ta = t - tI;
            if (lvl < 4 || ta < 0 || ta > 5 || p.distanceTo(new Vec3(tx, ty, tz)) > R * 14) return 0;
            return (float) (Math.min(1, ta / 0.3) * (1 - Gfx.sm(3.5, 5, ta)));
        }
    }

    // --------------------------------------------------------------- TSUNAMI
    /** Une seule vague continue : face avec crête qui déferle, longue pente arrière, nappe d'inondation qui s'étale derrière. */
    static final class TsunamiFx extends ClientFx.Effect {
        final int lvl, W, K = 33;
        final double H, travel, spd, cx, cz, dx, dz, pX, pZ, y0;
        final double[] pf = new double[K], py = new double[K], pa = new double[K];
        final int[] pc = new int[K];
        double[] prev;

        TsunamiFx(FxPayload p) {
            lvl = p.lvl(); cx = p.x() + .5; cz = p.z() + .5; y0 = p.y();
            double l = Math.sqrt(p.dx() * p.dx() + p.dz() * p.dz());
            dx = l < 1e-4 ? 1 : p.dx() / l; dz = l < 1e-4 ? 0 : p.dz() / l;
            pX = -dz; pZ = dx;
            W = 30 + 16 * lvl; H = 8 + 5 * lvl; travel = 120 + 20 * lvl + 160; spd = (0.9 + 0.15 * lvl) * 20;
            int k = 0;
            for (int j = 0; j <= 14; j++) {
                double s = j / 14.0;
                pf[k] = 5.5 * (1 - s) * (1 - s) + 2.2 * Gfx.sm(0.8, 1.0, s);
                py[k] = Math.pow(s, 0.7); pa[k] = 0.95; pc[k] = Gfx.mix(0x1F6E96, 0xA6DCEB, s); k++;
            }
            for (int j = 1; j <= 10; j++) {
                double r = j / 10.0;
                pf[k] = 2.2 - 47 * r; py[k] = 1 - 0.72 * Math.pow(r, 0.8); pa[k] = 0.93; pc[k] = Gfx.mix(0xA6DCEB, 0x2A86A8, r); k++;
            }
            for (int j = 1; j <= 8; j++) {
                double r = j / 8.0;
                pf[k] = -44.8 - 105 * r; py[k] = 0.28 - 0.22 * r; pa[k] = 0.92 - 0.78 * r * r; pc[k] = Gfx.mix(0x2A86A8, 0x2E90A6, r); k++;
            }
        }

        @Override boolean done(double t) { return spd * t >= travel + 60; }

        static double wf(double f) { return f >= 2.2 ? 1.0 : (f >= -44.8 ? 1.0 - 0.1 * (2.2 - f) / 47.0 : 0.9 - 0.3 * Math.min(1.0, (-44.8 - f) / 105.0)); }
        double px(double dist, int i, int N, double f) { return cx + dx * (dist + f) + pX * ((i / (double) N - 0.5) * W * wf(f)); }
        double pz(double dist, int i, int N, double f) { return cz + dz * (dist + f) + pZ * ((i / (double) N - 0.5) * W * wf(f)); }

        @Override
        void render(double t) {
            double dist = spd * t, fx = cx + dx * dist, fz = cz + dz * dist;
            int sk = (int) (t / 1.6);
            if (sk < 60 && once(10 + sk, t, sk * 1.6)) ClientFx.snd(SoundEvents.ENDER_DRAGON_GROWL, fx, y0, fz, 10f, 0.4f);
            double hs = 1 - Gfx.sm(travel - 80, travel + 60, dist);
            if (hs <= 0.01) return;
            int N = 64;
            double[] g = new double[N + 1], hh = new double[N + 1], raw = new double[N + 1];
            for (int i = 0; i <= N; i++) raw[i] = Gfx.groundNaN(px(dist, i, N, 0), pz(dist, i, N, 0));
            double last = Double.NaN;
            for (int i = 0; i <= N; i++) { if (Double.isNaN(raw[i])) raw[i] = last; else last = raw[i]; }
            last = Double.NaN;
            for (int i = N; i >= 0; i--) { if (Double.isNaN(raw[i])) raw[i] = last; else last = raw[i]; }
            for (int i = 0; i <= N; i++) {
                if (Double.isNaN(raw[i])) raw[i] = y0;
                double sum = 0; int n = 0;
                for (int d = -4; d <= 4; d++) { int q = Math.max(0, Math.min(N, i + d)); sum += raw[q]; n++; }
                g[i] = sum / n - 0.5;
                if (prev != null) g[i] = prev[i] + (g[i] - prev[i]) * 0.3;
            }
            prev = g.clone();
            double atten = 1 - 0.3 * (dist / travel);
            for (int i = 0; i <= N; i++) {
                double u = Math.min(0.999, Math.max(0.001, i / (double) N));
                double undul = 1 + 0.12 * Math.sin(u * 9 + t * 0.7) + 0.08 * Math.sin(u * 23 + t * 1.3);
                hh[i] = H * hs * atten * Math.pow(Math.sin(Math.PI * u), 0.7) * undul;
            }
            double[] arc = new double[K];
            double hRep = H * hs;
            for (int k = 1; k < K; k++) {
                double df = pf[k] - pf[k - 1], dyy = (py[k] - py[k - 1]) * hRep;
                arc[k] = arc[k - 1] + Math.sqrt(df * df + dyy * dyy);
            }
            Gfx.begin(Tex.WAVE, false);
            for (int i = 0; i < N; i++) {
                for (int k = 1; k < K; k++) {
                    for (int c = 0; c < 4; c++) {
                        int ii = (c == 1 || c == 2) ? i + 1 : i, kk = (c >= 2) ? k : k - 1;
                        double f = pf[kk];
                        double y = g[ii] + 0.3 + py[kk] * hh[ii] + 0.25 * Math.sin(ii * 0.8 + t * 2.0 + f * 0.15) * py[kk];
                        double u = ((ii / (double) N) - 0.5) * W * 0.06 + t * 0.05, v = arc[kk] * 0.06 - t * 0.45;
                        Gfx.v(px(dist, ii, N, f), y, pz(dist, ii, N, f), (float) u, (float) v, pc[kk], pa[kk]);
                    }
                }
            }
            Gfx.end();
            Gfx.Puffs foam = new Gfx.Puffs();
            for (int i = 0; i <= N; i += 2) {
                double up = ((t * 0.8 + h(i, 3)) % 1.0);
                foam.add(px(dist, i, N, 2.2), g[i] + hh[i] + up * hh[i] * 0.25, pz(dist, i, N, 2.2), 6 + hh[i] * 0.3, i + t, 0xFFFFFF, 0.55 * (1 - up));
                foam.add(px(dist, i, N, 6), g[i] + 1.2, pz(dist, i, N, 6), 10 + hh[i] * 0.4, i * 1.3 + t * 0.3, 0xDCEEF6, 0.3);
            }
            for (int k = 0; k < 30; k++) {
                int i = (int) (h(k, 41) * N);
                double r = h(k, 42);
                foam.add(px(dist, i, N, -30 - 90 * r), g[i] + 0.9 + 0.28 * hh[i], pz(dist, i, N, -30 - 90 * r), 8, k * 1.7 + t * 0.2, 0xE6F2F8, 0.18 * (1 - r));
            }
            foam.flush();
            Gfx.begin(Tex.GLOW, true);
            for (int k = 0; k < 120; k++) {
                int i = (int) (h(k, 7) * N);
                double ph = (t * 1.2 + h(k, 8)) % 1.0, f = 2.2 + ph * 6 * (h(k, 9) - 0.3);
                double sz = 0.7 + h(k, 10) * 0.8;
                Gfx.bill(px(dist, i, N, f), g[i] + hh[i] * 0.95 + hh[i] * 0.4 * 4 * ph * (1 - ph), pz(dist, i, N, f), sz, sz, 0, 0xE8F6FF, 0.8 * (1 - ph));
            }
            Gfx.end();
        }

        @Override
        double[] grade(Vec3 p, double t) {
            double dist = spd * t, d = dist2d(p, cx + dx * dist, cz + dz * dist), near = Math.max(0, 1 - d / 200);
            return new double[]{0x9C, 0xC8, 0xDC, 0.45 * near, 0.35 * near};
        }

        @Override
        int hud(Vec3 p, double t) {
            double dist = spd * t, rx = p.x - (cx + dx * dist), rz = p.z - (cz + dz * dist);
            double along = rx * dx + rz * dz, side = rx * pX + rz * pZ;
            if (dist >= travel || Math.abs(side) > W / 2.0) return 0;
            return Gfx.argb(0x1E5A8C, 0.55 * Gfx.sm(3, -1, along) * Gfx.sm(-14, -10, along));
        }

        @Override
        float shake(Vec3 p, double t) {
            double dist = spd * t, fx = cx + dx * dist, fz = cz + dz * dist;
            return (float) (Math.max(0, 1 - dist2d(p, fx, fz) / (W * 1.5)) * 0.4);
        }
    }

    // --------------------------------------------------------------- OURAGAN
    static final class HurricaneFx extends ClientFx.Effect {
        final int lvl; final double R, dur, x0, z0, ddx, ddz, y0;

        HurricaneFx(FxPayload p) {
            lvl = p.lvl(); R = 25 + 12 * lvl; dur = (900 + 450 * lvl) / 20.0; x0 = p.x() + .5; z0 = p.z() + .5; y0 = p.y();
            double l = Math.sqrt(p.dx() * p.dx() + p.dz() * p.dz());
            ddx = l < 1e-4 ? 0 : p.dx() / l; ddz = l < 1e-4 ? 0 : p.dz() / l;
        }

        @Override boolean done(double t) { return t >= dur; }

        double f(double t) { return Math.max(0, Math.min(1, t / 5.0) * Math.min(1, (dur - t) / 5.0)); }

        @Override
        void render(double t) {
            double f = f(t);
            if (f <= 0) return;
            double cx = x0 + ddx * 2 * t, cz = z0 + ddz * 2 * t, gy = Gfx.groundOr(cx, cz, y0);
            int K = 40, M = 14;
            double Ht = 90 * f;
            for (int layer = 0; layer < 2; layer++) {
                double scale = 1 + 0.12 * layer, spin = layer == 0 ? 1.8 : -1.3, a = (layer == 0 ? 0.8 : 0.5) * f;
                Gfx.begin(Tex.CLOUDT, false);
                for (int j = 0; j < M; j++) {
                    for (int k = 0; k < K; k++) {
                        for (int c = 0; c < 4; c++) {
                            int kk = (c == 1 || c == 2) ? k + 1 : k;
                            double hv = Ht * ((c >= 2) ? j + 1 : j) / M, hn = hv / 90.0;
                            double r = (R * 0.10 + R * 0.45 * Math.pow(hn, 1.6)) * scale;
                            double th = kk * TAU / K + t * spin + hv * 0.05;
                            Gfx.v(cx + Math.cos(th) * r, gy + hv, cz + Math.sin(th) * r, (float) (kk / (double) K * 3),
                                    (float) (hn * 2 - t * 0.4 * (layer == 0 ? 1 : 0.6)), 0x4A4D55, a);
                        }
                    }
                }
                Gfx.end();
            }
            Gfx.begin(Tex.STORM, false);
            Gfx.flat(cx, gy + 75, cz, R * 1.5, t * 0.5, 0x3C3F48, 0.92 * f);
            Gfx.flat(cx, gy + 58, cz, R * 1.2, -t * 0.35, 0x2C2E36, 0.6 * f);
            Gfx.end();
            Gfx.begin(Tex.ROCK, false);
            for (int i = 0; i < q(70); i++) {
                double rr = R * 0.15 + R * 0.6 * h(i, 1), ang = h(i, 2) * TAU + t * (1.5 + 2 * h(i, 3)) / (rr / R + 0.3);
                double hy = 3 + 60 * h(i, 4) * Math.pow(1 - rr / R, 0.8) * f;
                Gfx.bill(cx + Math.cos(ang) * rr, gy + hy, cz + Math.sin(ang) * rr, 1.2 + 1.6 * h(i, 8), 1.2 + 1.6 * h(i, 8), i + t * 3, 0x8A7A6C, 0.95 * f);
            }
            Gfx.end();
            Gfx.Puffs pw = new Gfx.Puffs();
            for (int i = 0; i < 90; i++) {
                double rr = R * (0.18 + 0.35 * h(i, 61)), ang = h(i, 62) * TAU + t * 0.8 / (rr / R + 0.3);
                pw.add(cx + Math.cos(ang) * rr, gy + 2 + 45 * h(i, 63) * f, cz + Math.sin(ang) * rr, 14 + R * 0.2, i * 1.1, 0x3A3D44, 0.5 * f);
            }
            pw.flush();
            Gfx.begin(Tex.BEAM, false);
            for (int i = 0; i < q(50); i++) {
                double rr = R * (0.2 + 0.7 * h(i, 64)), ang = h(i, 65) * TAU + t * 0.3, bx0 = cx + Math.cos(ang) * rr, bz0 = cz + Math.sin(ang) * rr;
                Gfx.ribbon(bx0, gy + 70, bz0, bx0 + 14, gy, bz0 + 14, 1.2, 1.2, 0x8896AA, 0.12 * f, 0, 1);
            }
            Gfx.end();
            Gfx.Puffs sk = new Gfx.Puffs();
            for (int i = 0; i < q(40); i++) {
                double rr = R * (0.1 + 0.28 * h(i, 81)), ang = h(i, 82) * TAU + t * 2.2 / (rr / R + 0.3);
                sk.add(cx + Math.cos(ang) * rr, gy + 2 + 6 * h(i, 83), cz + Math.sin(ang) * rr, 10 + R * 0.12, i * 1.7 + t, 0x6A5E52, 0.5 * f);
            }
            sk.flush();
            int slot = (int) (t / 0.6);
            double in = t - slot * 0.6;
            if (in < 0.15 && h(slot, 5) < 0.25 + 0.05 * lvl) {
                double ang = h(slot, 6) * TAU, rr = R * 0.9 * h(slot, 7), bx = cx + Math.cos(ang) * rr, bz = cz + Math.sin(ang) * rr;
                int fl = (int) (t * 30);
                if (once(100 + slot, t, slot * 0.6)) ClientFx.snd(SoundEvents.LIGHTNING_BOLT_THUNDER, bx, gy, bz, 8f, 0.9f);
                double px = bx, py = gy + 70, pz = bz;
                Gfx.begin(Tex.BEAM, true);
                for (int i = 1; i <= 9; i++) {
                    double ny = gy + 70 - 70.0 * i / 9, nx = bx + (h(slot * 31 + i, fl) - 0.5) * 12, nz = bz + (h(slot * 17 + i, fl + 3) - 0.5) * 12;
                    if (i == 9) { nx = bx; nz = bz; }
                    Gfx.ribbon(px, py, pz, nx, ny, nz, 1.6, 1.6, 0xC8DCFF, 0.95, 0, 1);
                    Gfx.ribbon(px, py, pz, nx, ny, nz, 6, 6, 0x6E8CFF, 0.3, 0, 1);
                    px = nx; py = ny; pz = nz;
                }
                Gfx.end();
                Gfx.begin(Tex.GLOW, true);
                Gfx.bill(bx, gy + 72, bz, 60, 60, 0, 0x9FB4FF, 0.5);
                Gfx.bill(bx, gy + 2, bz, 14, 14, 0, 0xFFFFFF, 0.9);
                Gfx.end();
            }
        }

        @Override
        double[] grade(Vec3 p, double t) {
            double f = f(t), cx = x0 + ddx * 2 * t, cz = z0 + ddz * 2 * t, prox = Math.max(0, 1 - dist2d(p, cx, cz) / (R * 1.6));
            return new double[]{0x9A, 0xA8, 0xA0, 0.55 * f * prox, 0.45 * f * prox};
        }

        @Override
        int hud(Vec3 p, double t) {
            double f = f(t);
            if (f <= 0) return 0;
            double cx = x0 + ddx * 2 * t, cz = z0 + ddz * 2 * t, d = dist2d(p, cx, cz);
            int slot = (int) (t / 0.6);
            double in = t - slot * 0.6;
            if (in < 0.15 && h(slot, 5) < 0.25 + 0.05 * lvl && d < R * 1.5)
                return Gfx.argb(0xD2E1FF, 0.25 * (1 - in / 0.15) * f);
            return d < R * 1.3 ? Gfx.argb(0x000000, 0.35 * f * (1 - d / (R * 1.3))) : 0;
        }

        @Override
        float shake(Vec3 p, double t) {
            double cx = x0 + ddx * 2 * t, cz = z0 + ddz * 2 * t;
            return (float) (Math.max(0, 1 - dist2d(p, cx, cz) / R) * f(t) * 0.35 * lvl);
        }
    }

    // ----------------------------------------------------------------- SEISME
    static final class QuakeFx extends ClientFx.Effect {
        final int lvl, len; final double R, durS, durT; final double[][] fis; final double[][] gy;

        QuakeFx(FxPayload p) {
            lvl = p.lvl(); R = 25 + 18 * lvl; durT = 160 + 100 * lvl; durS = durT / 20.0; len = (int) (R * 0.95);
            double cx = p.x() + .5, cz = p.z() + .5;
            int n = 2 + lvl;
            fis = new double[n][4];
            gy = new double[n][len + 2];
            Random rg = new Random(p.seed());
            for (int i = 0; i < n; i++) {
                double a = rg.nextDouble() * TAU, dx = Math.cos(a), dz = Math.sin(a);
                double ox = (rg.nextDouble() * 2 - 1) * R * 0.25, oz = (rg.nextDouble() * 2 - 1) * R * 0.25;
                fis[i] = new double[]{cx + ox - dx * len / 2, cz + oz - dz * len / 2, dx, dz};
                for (int k = 0; k <= len + 1; k++) {
                    double[] c = cell(i, k);
                    gy[i][k] = Gfx.groundOr(c[0], c[1], p.y());
                }
            }
        }

        double[] cell(int i, int k) {
            double[] f = fis[i];
            double wob = Math.sin(k * 0.3) * 1.5;
            return new double[]{f[0] + f[2] * k - f[3] * wob, f[1] + f[3] * k + f[2] * wob};
        }

        @Override boolean done(double t) { return t > durS + 2; }

        double ramp(double t) { return Math.max(0, Math.min(1, t / 1.0) * Math.min(1, (durS - t) / 1.5)); }

        @Override
        void render(double t) {
            double qx = fis[0][0] + fis[0][2] * len / 2, qz = fis[0][1] + fis[0][3] * len / 2;
            if (once(0, t, 0.0)) ClientFx.snd(SoundEvents.WITHER_BREAK_BLOCK, qx, gy[0][0], qz, 10f, 0.4f);
            int kk = (int) (t / 1.5);
            if (kk < 100 && once(10 + kk, t, kk * 1.5)) ClientFx.snd(SoundEvents.ENDER_DRAGON_GROWL, qx, gy[0][0], qz, 8f, 0.3f);
            int opened = (int) Math.min(len, len * t * 20 / (durT * 0.6));
            if (opened < 1) return;
            double w = 1.2 + lvl * 0.9;
            Gfx.begin(Tex.BEAM, false);
            for (int i = 0; i < fis.length; i++)
                for (int k = 0; k < opened; k++) {
                    double[] a = cell(i, k), b = cell(i, k + 1);
                    Gfx.strip(a[0], gy[i][k] + 0.08, a[1], b[0], gy[i][k + 1] + 0.08, b[1], w, 0x0A0806, 0.95);
                }
            Gfx.end();
            if (lvl >= 4) {
                Gfx.begin(Tex.LAVA, true);
                for (int i = 0; i < fis.length; i++)
                    for (int k = 0; k < opened; k++) {
                        double[] a = cell(i, k), b = cell(i, k + 1);
                        Gfx.stripUV(a[0], gy[i][k] + 0.12, a[1], b[0], gy[i][k + 1] + 0.12, b[1], w * 0.6, w * 0.6, 0xFF8A2A, 0.85 * (0.7 + 0.3 * Math.sin(t * 3 + k)), 0.3f, 0.7f, (float) (k * 0.15), (float) ((k + 1) * 0.15));
                    }
                Gfx.end();
            }
            Gfx.Puffs pf = new Gfx.Puffs();
            for (int i = 0; i < fis.length; i++)
                for (int n = 0; n < 14; n++) {
                    int k = (int) (h(i * 50 + n, 1) * opened);
                    double[] c = cell(i, k);
                    double up = (t * 2.5 + h(i * 50 + n, 2) * 5) % 5;
                    pf.add(c[0], gy[i][k] + up, c[1], 4 + lvl * 1.5 + up, n + t * 0.3, 0x9A8B78, 0.35 * (1 - up / 5));
                }
            for (int n = 0; n < 24; n++) {
                int i = n % fis.length, k = (int) (h(n, 3) * opened);
                double[] c = cell(i, k);
                double ph = (t * 1.2 + h(n, 4)) % 1.0, hgt = (4 + lvl * 3) * 4 * ph * (1 - ph);
                pf.add(c[0] + (h(n, 5) - .5) * 6 * ph, gy[i][k] + hgt, c[1] + (h(n, 6) - .5) * 6 * ph, 1.4 + lvl * 0.4, n, 0x3A322C, 0.9);
            }
            pf.flush();
        }

        @Override
        double[] grade(Vec3 p, double t) {
            double prox = Math.max(0, 1 - dist2d(p, fis[0][0] + fis[0][2] * len / 2, fis[0][1] + fis[0][3] * len / 2) / (R * 2));
            return new double[]{0xD8, 0xC4, 0xA0, 0.4 * ramp(t) * prox, 0.3 * ramp(t) * prox};
        }

        @Override
        float shake(Vec3 p, double t) {
            return (float) ((0.5 + 0.25 * lvl) * ramp(t) * Math.max(0, 1 - dist2d(p, fis[0][0] + fis[0][2] * len / 2, fis[0][1] + fis[0][3] * len / 2) / (R * 1.6)));
        }
    }

    // ---------------------------------------------------------------- CENTRALE
    static final class PlantFx extends ClientFx.Effect {
        final int lvl; final double x, y, z, spread, zone, endS;

        PlantFx(FxPayload p) {
            lvl = p.lvl(); x = p.x() + .5; y = p.y(); z = p.z() + .5;
            spread = 6 + lvl * 4; zone = 20 + 14 * lvl; endS = (280 + 1000 * lvl) / 20.0;
        }

        @Override boolean done(double t) { return t > endS; }

        @Override
        void render(double t) {
            int bk = (int) (t / 0.9);
            if (t < 4.0 && once(10 + bk, t, bk * 0.9)) ClientFx.snd(SoundEvents.BELL_BLOCK, x, y, z, 8f, 0.5f);
            if (once(1, t, 4.0)) {
                ClientFx.snd(SoundEvents.LIGHTNING_BOLT_THUNDER, x, y, z, 10f, 0.5f);
                ClientFx.snd(SoundEvents.WITHER_BREAK_BLOCK, x, y, z, 8f, 0.5f);
                ClientFx.snd(SoundEvents.LIGHTNING_BOLT_IMPACT, x, y, z, 8f, 0.6f);
            }
            double tb = t - 4.0, pulse = 0.8 + 0.2 * Math.sin(t * 9);
            if (tb < 0.8) {
                double a = Math.min(1, t) * (tb < 0 ? 1 : 1 - tb / 0.8);
                Gfx.begin(Tex.BEAM, true);
                Gfx.ribbon(x, y, z, x, y + 200, z, (6 + lvl) * pulse, (6 + lvl) * pulse, 0x3C9BFF, 0.9 * a, 0, 1);
                Gfx.ribbon(x, y, z, x, y + 200, z, 2, 2, 0xFFFFFF, a, 0, 1);
                Gfx.end();
                Gfx.begin(Tex.GLOW, true);
                Gfx.bill(x, y + 2, z, 24 * pulse, 24 * pulse, 0, 0x50B4FF, 0.9 * a);
                Gfx.end();
            }
            if (tb >= 0) {
                double s = 12 + lvl * 4, fa = Math.max(0, 1 - tb / 3.0);
                Gfx.begin(Tex.GLOW, true);
                Gfx.bill(x, y + s * 0.5, z, s * 14, s * 14, 0, 0xFFF2DC, Math.max(0, 1 - tb * 1.3));
                Gfx.bill(x, y + s * 0.5, z, s * 3, s * 3, 0, 0xFF9A3C, 0.9 * fa);
                Gfx.bill(x, y + 2, z, s * 30, s * 0.7, 0, 0xBFFFD0, Math.max(0, 1 - tb / 1.5));
                Gfx.end();
                blast(x, y, z, 14 + lvl * 4, tb);
                mushroom(x, y + 1, z, 20 + lvl * 6, tb, 24);
                afterglow(x, y, z, 14 + lvl * 4, tb, 20);
                Gfx.begin(Tex.GLOW, true);
                Gfx.flat(x, y + 0.4, z, zone, 0, 0x30FF40, 0.22 + 0.08 * Math.sin(t * 2));
                for (int i = 0; i < 90; i++) {
                    double a = h(i, 1) * TAU, r = zone * Math.sqrt(h(i, 2)), up = (t * (1 + 2 * h(i, 3)) + h(i, 4) * 12) % 12;
                    Gfx.bill(x + Math.cos(a) * r, y + 1 + up, z + Math.sin(a) * r, 0.9, 0.9, 0, 0x6CFF5A, 0.8 * (1 - up / 12));
                }
                Gfx.end();
                Gfx.begin(Tex.BEAM, true);
                Gfx.ribbon(x, y, z, x, y + 70, z, 3, 3, 0x7CFF50, 0.25 * Math.max(0, 1 - tb / 60), 0, 1);
                Gfx.end();
            }
        }

        @Override
        double[] grade(Vec3 p, double t) {
            double tb = t - 4.0, d = p.distanceTo(new Vec3(x, y, z)), prox = Math.max(0, 1 - d / (spread * 25));
            if (tb < 0) return new double[]{0xA8, 0xC0, 0xE8, 0.3 * Math.min(1, t / 2), 0.2};
            double inZone = dist2d(p, x, z) < zone ? 1 : 0, warm = 1 - Gfx.sm(1, 5, tb), keep = Math.max(prox, inZone);
            double r = 0xFF * warm + 0xB0 * (1 - warm), g = 0xC0 * warm + 0xE0 * (1 - warm), b = 0x80 * warm + 0xA8 * (1 - warm);
            return new double[]{r, g, b, 0.55 * warm * prox + 0.35 * (1 - warm) * keep, 0.45 * keep};
        }

        @Override
        double[] glare(Vec3 p, double t) {
            double tb = t - 4.0;
            if (tb < 0) return new double[]{x, y + 60, z, 0.18, 0x60B8FF};
            double s = Math.max(0, 1 - tb / 2.5) * Math.max(0, 1 - p.distanceTo(new Vec3(x, y, z)) / (spread * 25));
            return s > 0.01 ? new double[]{x, y + 15, z, s, 0xFFF0D0} : null;
        }

        @Override
        int hud(Vec3 p, double t) {
            double tb = t - 4.0;
            if (tb < 0) return 0;
            double d = p.distanceTo(new Vec3(x, y, z));
            int flash = Gfx.argb(0xFFFFFF, Math.max(0, 1 - tb / 2.0) * Math.max(0, 1 - d / (spread * 25)));
            if ((flash >>> 24) > 4) return flash;
            return dist2d(p, x, z) < zone ? Gfx.argb(0x3CFF3C, 0.16 + 0.05 * Math.sin(t * 2)) : 0;
        }

        @Override
        float shake(Vec3 p, double t) {
            double tb = t - 4.0;
            if (tb < -4 || tb > 10) return 0;
            double f = tb < 0 ? 0.25 : Math.max(0, 1 - tb / 10);
            return (float) (Math.max(0, 1 - p.distanceTo(new Vec3(x, y, z)) / (spread * 8)) * f * 1.0);
        }
    }

    // ============================================================ SMITE / JUDGEMENT / VOLCANO
    /** Éclair en zigzag (à dessiner entre Gfx.begin(Tex.BEAM, true) et Gfx.end()). */
    static void jag(double x0, double y0, double z0, double x1, double y1, double z1, double spread, double w, int col, double a, int seed) {
        int fl = (int) (Gfx.T * 30), n = 12;
        double px = x0, py = y0, pz = z0;
        for (int i = 1; i <= n; i++) {
            double f = i / (double) n;
            double nx = x0 + (x1 - x0) * f + (i == n ? 0 : (h(seed * 31 + i, fl) - 0.5) * spread);
            double nz = z0 + (z1 - z0) * f + (i == n ? 0 : (h(seed * 17 + i, fl + 5) - 0.5) * spread);
            double ny = y0 + (y1 - y0) * f;
            Gfx.ribbon(px, py, pz, nx, ny, nz, w, w, col, a, 0, 1);
            px = nx; py = ny; pz = nz;
        }
    }

    static final class SmiteFx extends ClientFx.Effect {
        static final int[] RR = {4, 7, 11, 16, 22};
        final int lvl; final double x, y, z, R, strikeT = 1.5;

        SmiteFx(FxPayload p) { lvl = p.lvl(); x = p.x() + .5; y = p.y(); z = p.z() + .5; R = RR[lvl - 1]; }

        @Override boolean done(double t) { return t > strikeT + 14; }

        double prox(Vec3 p) { return Math.max(0, 1 - p.distanceTo(new Vec3(x, y, z)) / (R * 25 + 250)); }

        @Override
        void render(double t) {
            if (once(0, t, 0.1)) ClientFx.snd(SoundEvents.ENDER_DRAGON_GROWL, x, y + 100, z, 6f, 1.6f);
            if (once(1, t, strikeT)) {
                ClientFx.snd(SoundEvents.LIGHTNING_BOLT_THUNDER, x, y, z, 14f, 0.8f);
                ClientFx.snd(SoundEvents.LIGHTNING_BOLT_IMPACT, x, y, z, 12f, 0.7f);
            }
            if (once(2, t, strikeT + 1.2)) ClientFx.snd(SoundEvents.LIGHTNING_BOLT_THUNDER, x, y, z, 12f, 0.5f);
            if (t < strikeT) {
                double k = t / strikeT;
                Gfx.begin(Tex.GLOW, true);
                Gfx.bill(x, y + 260, z, 160 * k + 40, 160 * k + 40, 0, 0xB070FF, 0.5 * k);
                Gfx.end();
                Gfx.begin(Tex.BEAM, true);
                for (int i = 0; i < 4; i++)
                    jag(x + (h(i, 1) - .5) * 8, y + 300, z + (h(i, 2) - .5) * 8, x, y + 300 - 300 * k, z, 14, 0.8 + k, 0xC8B0FF, 0.8 * k, i + 1);
                Gfx.end();
                return;
            }
            double tb = t - strikeT, fa = Math.max(0, 1 - tb / 3.0), w = (6 + lvl * 3) * (1 + 0.2 * Math.sin(tb * 40));
            Gfx.begin(Tex.BEAM, true);
            Gfx.ribbon(x, y, z, x, y + 320, z, w, w, 0xE0D0FF, fa, 0, 1);
            Gfx.ribbon(x, y, z, x, y + 320, z, w * 0.35, w * 0.35, 0xFFFFFF, fa, 0, 1);
            for (int i = 0; i < 8; i++) {
                double ang = h(i, 3) * TAU, rr = R * (0.8 + 1.4 * h(i, 4));
                jag(x, y + 120 + 60 * h(i, 5), z, x + Math.cos(ang) * rr, y + 2, z + Math.sin(ang) * rr, 10, 0.9, 0xD8C8FF, fa * 0.9, 10 + i);
            }
            Gfx.end();
            Gfx.begin(Tex.GLOW, true);
            Gfx.bill(x, y + 3, z, R * 8, R * 8, 0, 0xE0D0FF, Math.max(0, 1 - tb * 1.5));
            Gfx.end();
            Gfx.begin(Tex.RAYS, true);
            Gfx.bill(x, y + 6, z, R * 10, R * 10, tb * 0.2, 0xE8DCFF, Math.max(0, 1 - tb / 1.5));
            Gfx.end();
            blast(x, y, z, R * 1.4, tb);
            mushroom(x, y + 1, z, R * 1.2, tb, 10);
            afterglow(x, y, z, R * 1.2, tb, 9);
        }

        @Override
        int hud(Vec3 p, double t) {
            double tb = t - strikeT;
            return tb < 0 ? 0 : Gfx.argb(0xFFFFFF, Math.exp(-tb * 3) * prox(p));
        }

        @Override
        double[] grade(Vec3 p, double t) {
            double k = t < strikeT ? t / strikeT : 1 - Gfx.sm(strikeT + 2, strikeT + 9, t), pr = prox(p);
            return new double[]{0xB0, 0x90, 0xE0, 0.5 * k * pr, 0.35 * k * pr};
        }

        @Override
        double[] glare(Vec3 p, double t) {
            double tb = t - strikeT;
            if (tb < 0) return new double[]{x, y + 250, z, 0.2 * (t / strikeT), 0xB070FF};
            double s = Math.exp(-tb * 1.5) * prox(p);
            return s > 0.01 ? new double[]{x, y + 40, z, s, 0xE0D0FF} : null;
        }

        @Override
        float shake(Vec3 p, double t) {
            double tb = t - strikeT;
            if (tb < 0 || tb > 2.5) return 0;
            return (float) (Math.max(0, 1 - p.distanceTo(new Vec3(x, y, z)) / (R * 10 + 60)) * (1 - tb / 2.5));
        }

        @Override
        float bars(Vec3 p, double t) {
            double tb = t - strikeT;
            if (lvl < 4 || tb < 0 || tb > 4 || p.distanceTo(new Vec3(x, y, z)) > R * 20 + 100) return 0;
            return (float) (Math.min(1, tb / 0.3) * (1 - Gfx.sm(2.5, 4, tb)));
        }
    }

    static final class JudgementFx extends ClientFx.Effect {
        static final int[] RR = {10, 16, 24, 34, 46};
        final int lvl; final double x, y, z, R, blastT = 4.0;

        JudgementFx(FxPayload p) { lvl = p.lvl(); x = p.x() + .5; y = p.y(); z = p.z() + .5; R = RR[lvl - 1]; }

        @Override boolean done(double t) { return t > blastT + 12; }

        double prox(Vec3 p) { return Math.max(0, 1 - p.distanceTo(new Vec3(x, y, z)) / (R * 12 + 200)); }

        @Override
        void render(double t) {
            int bk = (int) (t / 1.2);
            if (t < blastT && once(10 + bk, t, bk * 1.2)) ClientFx.snd(SoundEvents.BELL_BLOCK, x, y, z, 10f, 0.4f);
            if (once(1, t, blastT)) {
                ClientFx.snd(SoundEvents.LIGHTNING_BOLT_THUNDER, x, y, z, 14f, 0.6f);
                ClientFx.snd(SoundEvents.LIGHTNING_BOLT_IMPACT, x, y, z, 12f, 0.8f);
                ClientFx.snd(SoundEvents.WITHER_BREAK_BLOCK, x, y, z, 8f, 0.6f);
            }
            double grow = Gfx.sm(0, 3.5, t), fade = 1 - Gfx.sm(blastT + 6, blastT + 12, t);
            if (grow <= 0.01) return;
            double rot = t * 0.25;
            Gfx.begin(Tex.PENTA, true);
            Gfx.flat(x, y + 0.35, z, R * grow, rot, 0xFFD060, 0.9 * fade);
            Gfx.flat(x, y + 0.4, z, R * 0.72 * grow, -t * 0.4, 0xFFF0B0, 0.7 * fade);
            Gfx.end();
            double rad = R * 0.8 * grow;
            Gfx.begin(Tex.BEAM, true);
            for (int k = 0; k < 5; k++) {
                double a = Math.toRadians(k * 72 - 90) + rot, vx = x + Math.cos(a) * rad, vz = z + Math.sin(a) * rad;
                Gfx.ribbon(vx, y, vz, vx, y + 320 * grow, vz, 3 + lvl, 3 + lvl, 0xFFE8A0, 0.7 * fade, 0, 1);
            }
            Gfx.ribbon(x, y, z, x, y + 420 * grow, z, 10 + lvl * 3, 10 + lvl * 3, 0xFFF4C8, 0.9 * fade, 0, 1);
            Gfx.end();
            Gfx.begin(Tex.RAYS, true);
            Gfx.bill(x, y + 70, z, R * 9, R * 9, t * 0.05, 0xFFF0C0, 0.5 * grow * fade);
            Gfx.bill(x, y + 70, z, R * 6, R * 6, -t * 0.08, 0xFFE0A0, 0.4 * grow * fade);
            Gfx.end();
            Gfx.begin(Tex.RING, true);
            for (int k = 0; k < 4; k++) {
                double up = (t * 14 + k * 18) % 72;
                Gfx.flat(x, y + up, z, R * 0.7 * grow / 0.9, 0, 0xFFE9A8, 0.55 * (1 - up / 72) * fade);
            }
            Gfx.end();
            Gfx.begin(Tex.GLOW, true);
            Gfx.flat(x, y + 0.5, z, R * 1.1 * grow, 0, 0xFFD070, 0.35 * fade);
            Gfx.bill(x, y + 3, z, R * 1.5 * grow, R * 1.5 * grow, 0, 0xFFF4D0, 0.8 * fade);
            Gfx.end();
            if (t >= blastT) {
                double tb = t - blastT;
                Gfx.begin(Tex.GLOW, true);
                Gfx.bill(x, y + R * 0.3, z, R * 12, R * 12, 0, 0xFFF4D8, Math.max(0, 1 - tb * 1.2));
                Gfx.end();
                Gfx.begin(Tex.RAYS, true);
                Gfx.bill(x, y + R * 0.3, z, R * 18, R * 18, tb * 0.2, 0xFFF0C0, Math.max(0, 1 - tb / 2.0));
                Gfx.end();
                double ringR = Math.min(R * 4, tb * R * 2.5);
                Gfx.begin(Tex.RING, true);
                Gfx.flat(x, y + 0.6, z, Math.max(1, ringR) / 0.9, 0, 0xFFF0C0, 0.8 * Math.max(0, 1 - tb / 3));
                Gfx.end();
                Gfx.begin(Tex.GLOW, true);
                for (int i = 0; i < 90; i++) {
                    double ang = h(i, 31) * TAU, r = R * 1.5 * Math.sqrt(h(i, 32)), up = (tb * (4 + 6 * h(i, 33)) + h(i, 34) * 30) % 30;
                    Gfx.bill(x + Math.cos(ang) * r, y + 1 + up, z + Math.sin(ang) * r, 0.9, 0.9, 0, 0xFFE090, 0.9 * (1 - up / 30) * fade);
                }
                Gfx.end();
            }
        }

        @Override
        int hud(Vec3 p, double t) {
            double tb = t - blastT;
            return tb < 0 ? 0 : Gfx.argb(0xFFF4D8, Math.exp(-tb * 2.5) * prox(p));
        }

        @Override
        double[] grade(Vec3 p, double t) {
            double k = Gfx.sm(0, 3.5, t) * (1 - Gfx.sm(blastT + 6, blastT + 12, t)), pr = prox(p);
            return new double[]{0xFF, 0xE0, 0xA0, 0.4 * k * pr, 0.3 * k * pr};
        }

        @Override
        double[] glare(Vec3 p, double t) {
            double tb = t - blastT;
            if (tb < 0) return new double[]{x, y + 40, z, 0.3 * Gfx.sm(0, 3.5, t) * prox(p), 0xFFE8A0};
            double s = Math.max(0, 1 - tb / 2.5) * prox(p);
            return s > 0.01 ? new double[]{x, y + R * 0.3, z, s, 0xFFF4D0} : null;
        }

        @Override
        float shake(Vec3 p, double t) {
            double tb = t - blastT;
            if (tb < 0 || tb > 3) return 0;
            return (float) (Math.max(0, 1 - p.distanceTo(new Vec3(x, y, z)) / (R * 6 + 60)) * (1 - tb / 3.0));
        }
    }

    static final class VolcanoFx extends ClientFx.Effect {
        static final int[] VR = {10, 14, 20, 28, 38};
        static final double FLIGHT = 2.5;
        final int lvl, N, flows, nodes = 36;
        final double x, y, z, R, durS, erT = 2.0;
        final double[] ba, bd, bl;
        final double[][][] flowPos;
        final double[][] flowDist;
        final int[] flowLim;

        VolcanoFx(FxPayload p) {
            lvl = p.lvl(); x = p.x() + .5; y = p.y(); z = p.z() + .5; R = VR[lvl - 1];
            int dur = 400 + 160 * lvl;
            durS = dur / 20.0;
            N = 12 + lvl * 8;
            ba = new double[N]; bd = new double[N]; bl = new double[N];
            Random rg = new Random(p.seed());
            for (int i = 0; i < N; i++) {
                ba[i] = rg.nextDouble() * TAU;
                bd[i] = R * (1.2 + 3.8 * rg.nextDouble());
                bl[i] = (40 + (int) (rg.nextDouble() * (dur - 100))) / 20.0;
            }
            flows = 5 + lvl;
            flowPos = new double[flows][nodes][3];
            flowDist = new double[flows][nodes];
            flowLim = new int[flows];
            Random rf = new Random(p.seed() ^ 0x5DEECE66DL);
            for (int k = 0; k < flows; k++) {
                double a = k * TAU / flows + rf.nextDouble() * 0.6, wob = rf.nextDouble() * TAU, cum = 0;
                flowLim[k] = nodes;
                for (int n = 0; n < nodes; n++) {
                    double d = R * 0.5 + n * (R * 0.2), ww = Math.sin(n * 0.45 + wob) * R * 0.22 * (n / (double) nodes);
                    double fx = x + Math.cos(a) * d - Math.sin(a) * ww, fz = z + Math.sin(a) * d + Math.cos(a) * ww;
                    double gy = Gfx.groundOr(fx, fz, y);
                    flowPos[k][n][0] = fx; flowPos[k][n][1] = fz; flowPos[k][n][2] = gy;
                    if (n > 0) cum += Math.hypot(fx - flowPos[k][n - 1][0], fz - flowPos[k][n - 1][1]);
                    flowDist[k][n] = cum;
                    if (flowLim[k] == nodes && Gfx.wetAt(fx, fz, gy)) flowLim[k] = n;
                }
            }
        }

        @Override boolean done(double t) { return t > durS + 25; }

        double ramp(double t) { return Math.min(1, t / 4.0) * (1 - Gfx.sm(durS - 6, durS + 4, t)); }

        double prox(Vec3 p, double k) { return Math.max(0, 1 - p.distanceTo(new Vec3(x, y, z)) / (R * k + 300)); }

        double[] bomb(int i, double t) {
            double ft = (t - bl[i]) / FLIGHT;
            if (ft < 0 || ft > 1) return null;
            double lx = x + Math.cos(ba[i]) * bd[i], lz = z + Math.sin(ba[i]) * bd[i], ly = Gfx.groundOr(lx, lz, y);
            double sy = y + R * 0.3, peak = R * 3 + 25;
            return new double[]{x + (lx - x) * ft, sy + (ly - sy) * ft + peak * 4 * ft * (1 - ft), z + (lz - z) * ft, ft};
        }

        @Override
        void render(double t) {
            int rk = (int) (t / 1.5);
            if (rk < 80 && once(10 + rk, t, rk * 1.5)) ClientFx.snd(SoundEvents.ENDER_DRAGON_GROWL, x, y, z, 10f, 0.3f);
            if (once(1, t, erT)) {
                ClientFx.snd(SoundEvents.LIGHTNING_BOLT_THUNDER, x, y, z, 14f, 0.6f);
                ClientFx.snd(SoundEvents.LIGHTNING_BOLT_IMPACT, x, y, z, 12f, 0.7f);
                ClientFx.snd(SoundEvents.WITHER_BREAK_BLOCK, x, y, z, 10f, 0.5f);
            }
            if (t < erT) return;
            double te = t - erT, rp = ramp(t), pulse = 0.85 + 0.15 * Math.sin(t * 6);
            double er = Gfx.sm(0, 3, te) * (1 - Gfx.sm(durS - erT - 6, durS - erT + 4, te));
            Gfx.begin(Tex.GLOW, true);
            Gfx.flat(x, y + 0.6, z, R * 2.4, 0, 0xFF5A10, 0.45 * er * pulse);
            Gfx.bill(x, y + R * 0.5, z, R * 4, R * 4, 0, 0xFF7A20, 0.5 * er * pulse);
            Gfx.end();
            Gfx.begin(Tex.FIREA, true);
            int nf = q(46);
            for (int i = 0; i < nf; i++) {
                double ph = (t * 1.1 + h(i, 1)) % 1.0, ang = h(i, 2) * TAU, rr = R * 0.7 * ph * h(i, 3);
                double hgt = R * (2.2 + 0.5 * lvl) * 4 * ph * (1 - ph), sz = R * 0.45 * (1 - 0.5 * ph) + 2;
                Gfx.flipF(x + Math.cos(ang) * rr, y + R * 0.3 + hgt, z + Math.sin(ang) * rr, sz, sz, i * 1.3, 0xFFFFFF, 0.8 * er * (1 - ph * 0.6));
            }
            Gfx.end();
            Gfx.begin(Tex.GLOW, true);
            int ns = q(140);
            for (int i = 0; i < ns; i++) {
                double ph = (t * 1.6 + h(i, 4)) % 1.0, ang = h(i, 5) * TAU, rr = R * 1.4 * ph * h(i, 6);
                double hgt = R * (3.0 + 0.6 * lvl) * 4 * ph * (1 - ph);
                Gfx.bill(x + Math.cos(ang) * rr, y + R * 0.3 + hgt, z + Math.sin(ang) * rr, 1.3, 1.3, 0, 0xFFB040, 0.9 * er * (1 - ph));
            }
            Gfx.end();
            int shown = (int) (nodes * Math.min(1, te / 8.0));
            if (shown >= 2) {
                double wBase = 4 + lvl * 1.5;
                Gfx.begin(Tex.LAVA, false);
                for (int k = 0; k < flows; k++) {
                    int lim = Math.min(shown, flowLim[k]);
                    for (int n = 1; n < lim; n++) {
                        double[] a = flowPos[k][n - 1], b = flowPos[k][n];
                        double w0 = wBase * (1.25 - 0.65 * (n - 1) / (double) nodes), w1 = wBase * (1.25 - 0.65 * n / (double) nodes);
                        double fadeEnd = Math.min(1, (lim - n) / 3.0 + 0.4);
                        Gfx.stripUV(a[0], a[2] + 0.12, a[1], b[0], b[2] + 0.12, b[1], w0, w1, 0xFFFFFF, 0.95 * rp * fadeEnd,
                                0.3f, 0.7f, (float) (flowDist[k][n - 1] / 14.0 - t * 0.05), (float) (flowDist[k][n] / 14.0 - t * 0.05));
                    }
                }
                Gfx.end();
                Gfx.begin(Tex.BEAM, true);
                for (int k = 0; k < flows; k++) {
                    int lim = Math.min(shown, flowLim[k]);
                    for (int n = 1; n < lim; n++) {
                        double[] a = flowPos[k][n - 1], b = flowPos[k][n];
                        double w0 = wBase * 2.2 * (1.25 - 0.65 * (n - 1) / (double) nodes), w1 = wBase * 2.2 * (1.25 - 0.65 * n / (double) nodes);
                        Gfx.stripUV(a[0], a[2] + 0.2, a[1], b[0], b[2] + 0.2, b[1], w0, w1, 0xFF6A1A, 0.3 * rp * (0.7 + 0.3 * Math.sin(t * 3 + n)),
                                0f, 1f, 0f, 1f);
                    }
                }
                Gfx.end();
                Gfx.Puffs steam = new Gfx.Puffs();
                for (int k = 0; k < flows; k++)
                    if (flowLim[k] < nodes && shown > flowLim[k] && flowLim[k] > 0) {
                        double[] e0 = flowPos[k][flowLim[k] - 1];
                        for (int s = 0; s < 4; s++) {
                            double up = (t * 1.2 + h(k * 7 + s, 5)) % 1.0;
                            steam.add(e0[0] + (h(s, 6) - .5) * 4, e0[2] + 1 + up * 14, e0[1] + (h(s, 7) - .5) * 4, 6 + up * 8, s + t * 0.2, 0xE8EEF2, 0.35 * (1 - up) * rp);
                        }
                    }
                steam.flush();
            }
            java.util.List<double[]> act = new java.util.ArrayList<>();
            for (int i = 0; i < N; i++) {
                double[] b = bomb(i, t);
                if (b != null) act.add(b);
                double ti = t - (bl[i] + FLIGHT);
                if (ti >= 0 && ti < 1.6) {
                    double lx = x + Math.cos(ba[i]) * bd[i], lz = z + Math.sin(ba[i]) * bd[i], ly = Gfx.groundOr(lx, lz, y), s = R * 0.3;
                    if (once(100 + i, t, bl[i] + FLIGHT)) ClientFx.snd(SoundEvents.LIGHTNING_BOLT_THUNDER, lx, ly, lz, 5f, 1.1f);
                    Gfx.begin(Tex.GLOW, true);
                    Gfx.bill(lx, ly + 2, lz, s * 6, s * 6, 0, 0xFFB060, Math.exp(-ti * 3));
                    Gfx.end();
                    Gfx.begin(Tex.FIREA, true);
                    for (int k = 0; k < 5; k++) {
                        double a = h(k, 61) * TAU;
                        Gfx.flipF(lx + Math.cos(a) * s * ti * 3, ly + 1 + s * ti * 2 * h(k, 62), lz + Math.sin(a) * s * ti * 3, s * 1.6, s * 1.6, k + i, 0xFFFFFF, 0.8 * Math.max(0, 1 - ti / 1.6));
                    }
                    Gfx.end();
                }
            }
            if (!act.isEmpty()) {
                double bs = 2 + R * 0.18;
                Gfx.Puffs bp = new Gfx.Puffs();
                for (double[] b : act)
                    for (int k = 1; k <= 6; k++) bp.add(b[0], b[1] + k * 0.6, b[2], bs * (1 + 0.15 * k), k + b[3] * 5, 0x3A322C, 0.5 * (1 - k / 7.0));
                bp.flush();
                Gfx.begin(Tex.ROCK, false);
                for (double[] b : act) Gfx.bill(b[0], b[1], b[2], bs * 1.4, bs * 1.4, b[3] * 9, 0xFFFFFF, 0.98);
                Gfx.end();
                Gfx.begin(Tex.FIREA, true);
                for (double[] b : act)
                    for (int k = 1; k <= 5; k++) Gfx.flipF(b[0], b[1] + k * 0.8, b[2], bs * (1.6 - 0.2 * k), bs * (1.6 - 0.2 * k), k + b[3] * 4, 0xFFFFFF, 0.8 * (1 - k / 6.0));
                Gfx.end();
                Gfx.begin(Tex.GLOW, true);
                for (double[] b : act) Gfx.bill(b[0], b[1], b[2], bs * 4, bs * 4, 0, 0xFF8030, 0.6);
                Gfx.end();
            }
            double tb = te < 6 ? te : 6 + (te - 6) * (24.0 / Math.max(1, (durS + 4 - erT) - 6));
            mushroom(x, y + 1, z, R * 1.6, tb, 30);
            afterglow(x, y, z, R, te, durS + 8);
            int ls = (int) (t / 0.8);
            double lin = t - ls * 0.8;
            if (te > 4 && lin < 0.15 && h(ls, 9) < 0.3 + 0.05 * lvl) {
                double top = y + R * 2.2 + 50, ax = x + (h(ls, 10) - .5) * R * 2, az = z + (h(ls, 11) - .5) * R * 2;
                Gfx.begin(Tex.BEAM, true);
                jag(ax, top + 40, az, ax + (h(ls, 12) - .5) * R * 1.5, top - 30, az + (h(ls, 13) - .5) * R * 1.5, 12, 1.2, 0xE0D0FF, 0.95, 20 + ls % 50);
                Gfx.end();
                if (once(5000 + ls, t, ls * 0.8)) ClientFx.snd(SoundEvents.LIGHTNING_BOLT_THUNDER, ax, top, az, 8f, 0.8f);
            }
        }

        @Override
        int hud(Vec3 p, double t) {
            double tb = t - erT;
            return tb < 0 ? 0 : Gfx.argb(0xFFE0B0, Math.exp(-tb * 3) * prox(p, 25));
        }

        @Override
        double[] grade(Vec3 p, double t) {
            double k = Gfx.sm(0, 5, t) * (1 - Gfx.sm(durS - 4, durS + 12, t)), pr = prox(p, 25);
            return new double[]{0xD8, 0x90, 0x70, 0.5 * k * pr, 0.4 * k * pr};
        }

        @Override
        double[] glare(Vec3 p, double t) {
            double er = Gfx.sm(erT, erT + 3, t) * (1 - Gfx.sm(durS - 4, durS + 4, t)), s = 0.3 * er * prox(p, 25);
            return s > 0.01 ? new double[]{x, y + R, z, s, 0xFF8030} : null;
        }

        @Override
        float shake(Vec3 p, double t) {
            double pr = Math.max(0, 1 - p.distanceTo(new Vec3(x, y, z)) / (R * 10 + 80));
            double burst = t >= erT && t < erT + 3 ? (1 - (t - erT) / 3.0) : 0;
            return (float) ((0.3 + 0.08 * lvl) * ramp(t) * pr + burst * pr);
        }

        @Override
        float bars(Vec3 p, double t) {
            double tb = t - erT;
            if (lvl < 4 || tb < 0 || tb > 5 || p.distanceTo(new Vec3(x, y, z)) > R * 20 + 100) return 0;
            return (float) (Math.min(1, tb / 0.3) * (1 - Gfx.sm(3.5, 5, tb)));
        }
    }
}
