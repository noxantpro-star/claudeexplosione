package com.noxantgames.catastrophes;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;

/** Jugement divin : pentagramme sacré qui se charge, puis souffle sacré et foudres. */
public final class Judgement extends Disaster {
    static final int[] R = {10, 16, 24, 34, 46};

    public Judgement(Ctx c) {
        super(c);
        announce("§e✦ Divine judgement — level " + lvl);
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
        if (age == 80) {
            Vec3 c = new Vec3(cx, pos.getY(), cz);
            Fx.damage(level, c, r * 1.4, 80 + lvl * 30, 2.5);
            level.explode(null, cx, pos.getY() + 1, cz, 4f + lvl, DisasterManager.mode());
            DisasterManager.carve(level, pos.getX(), pos.getY(), pos.getZ(), (int) (r * 0.5), 0.25);
            Fx.sound(level, cx, pos.getY(), cz, SoundEvents.LIGHTNING_BOLT_THUNDER, 150f, 0.6f);
            Fx.sound(level, cx, pos.getY(), cz, SoundEvents.ENDER_DRAGON_GROWL, 100f, 0.7f);
        }
        if (age > 80 && age < 200 && age % 8 == 0) bolt(cx + Fx.rs() * r, cz + Fx.rs() * r);
    }

    @Override public boolean finished() { return age >= 220; }
    @Override public int fxType() { return 7; }
}
