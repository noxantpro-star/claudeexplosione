package com.noxantgames.catastrophes;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Éruption : explosion initiale, lac de lave dans le cratère, bombes de lave (positions tirées de la seed, comme côté client). */
public final class Volcano extends Disaster {
    static final int[] VR = {10, 14, 20, 28, 38};
    private final int R, dur, N;
    private final double[] ba, bd;
    private final int[] bl;

    public Volcano(Ctx c) {
        super(c);
        R = VR[lvl - 1];
        dur = 400 + 160 * lvl;
        N = 12 + lvl * 8;
        ba = new double[N]; bd = new double[N]; bl = new int[N];
        Random rg = new Random(seed);
        for (int i = 0; i < N; i++) {
            ba[i] = rg.nextDouble() * Fx.TAU;
            bd[i] = R * (1.2 + 3.8 * rg.nextDouble());
            bl[i] = 40 + (int) (rg.nextDouble() * (dur - 100));
        }
        announce("§6🌋 Volcanic eruption — level " + lvl);
    }

    @Override
    public void tick() {
        Vec3 c = new Vec3(cx, pos.getY(), cz);
        if (age == 40) {
            level.explode(null, cx, pos.getY() + 1, cz, 4f + lvl * 1.2f, true, DisasterManager.mode());
            DisasterManager.carve(level, pos.getX(), pos.getY(), pos.getZ(), (int) (R * 0.5), 0.5);
            Fx.damage(level, c, R * 3.0, 40 + lvl * 15, 2.5);
            Fx.sound(level, cx, pos.getY(), cz, SoundEvents.LIGHTNING_BOLT_THUNDER, 150f, 0.6f);
            Fx.sound(level, cx, pos.getY(), cz, SoundEvents.WITHER_BREAK_BLOCK, 100f, 0.5f);
        }
        if (age == 80 && lvl >= 2 && DisasterManager.destruction) {
            int gx = pos.getX(), gz = pos.getZ();
            if (Fx.loaded(level, gx, gz)) {
                int gy = Fx.ground(level, gx, gz);
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos bp = new BlockPos(gx + dx, gy, gz + dz);
                        if (level.getBlockState(bp).isAir()) level.setBlock(bp, Blocks.LAVA.defaultBlockState(), 3);
                    }
            }
        }
        if (age >= 40 && age < dur && age % 20 == 0) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(R * 1.6)))
                if (e.position().distanceTo(c) <= R * 1.6) e.setRemainingFireTicks(120);
        }
        for (int i = 0; i < N; i++) if (age == bl[i] + 50) land(i);
    }

    private void land(int i) {
        double lx = cx + Math.cos(ba[i]) * bd[i], lz = cz + Math.sin(ba[i]) * bd[i];
        int bx = (int) Math.floor(lx), bz = (int) Math.floor(lz);
        if (!Fx.loaded(level, bx, bz)) return;
        double ly = Fx.ground(level, bx, bz);
        level.explode(null, lx, ly + 1, lz, 1.8f + lvl * 0.35f, true, DisasterManager.mode());
        Fx.damage(level, new Vec3(lx, ly, lz), 5 + lvl, 6 + lvl * 3, 1.0);
    }

    @Override public boolean finished() { return age >= dur + 60; }
    @Override public int fxType() { return 8; }
}
