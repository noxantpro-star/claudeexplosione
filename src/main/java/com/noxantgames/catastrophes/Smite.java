package com.noxantgames.catastrophes;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;

/** Foudre divine : un faisceau de foudre géant, cratère, incendies. */
public final class Smite extends Disaster {
    static final int[] R = {4, 7, 11, 16, 22};

    public Smite(Ctx c) {
        super(c);
        announce("§5⚡ Divine lightning incoming — level " + lvl);
    }

    private void bolt(double x, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        if (!Fx.loaded(level, bx, bz)) return;
        LightningBolt b = EntityType.LIGHTNING_BOLT.create(level);
        if (b != null) {
            b.moveTo(x, Fx.ground(level, bx, bz), z);
            level.addFreshEntity(b);
        }
    }

    @Override
    public void tick() {
        int r = R[lvl - 1];
        if (age == 30) {
            bolt(cx, cz);
            for (int i = 0; i < lvl; i++) bolt(cx + Fx.rs() * r * 1.5, cz + Fx.rs() * r * 1.5);
            level.explode(null, cx, pos.getY() + 1, cz, Math.min(10f, 2f + lvl * 1.5f), true, DisasterManager.mode());
            DisasterManager.carve(level, pos.getX(), pos.getY(), pos.getZ(), r, 0.6);
            Fx.damage(level, new Vec3(cx, pos.getY(), cz), r * 3.0, 20 + lvl * 12, 2.0);
            Fx.fire(level, cx, cz, 0, r * 2, 20 + lvl * 10);
            Fx.sound(level, cx, pos.getY(), cz, SoundEvents.LIGHTNING_BOLT_THUNDER, 150f, 0.7f);
        }
        if (age > 30 && age < 90 && age % 10 == 0 && lvl >= 3) bolt(cx + Fx.rs() * r * 3, cz + Fx.rs() * r * 3);
    }

    @Override public boolean finished() { return age >= 100; }
    @Override public int fxType() { return 6; }
}
