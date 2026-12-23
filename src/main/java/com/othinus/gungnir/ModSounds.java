package com.othinus.gungnir;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/**
 * 模组原创音效注册表（主神之枪 + A.A.A. 对魔术式驱动铠）。
 */
public final class ModSounds {

    public static final SoundEvent MAGIC_THROW = register("magic_throw");
    public static final SoundEvent MAGIC_CIRCLE = register("magic_circle");
    public static final SoundEvent MAGIC_BEAM = register("magic_beam");
    public static final SoundEvent PHASE_DESTROY = register("phase_destroy");
    public static final SoundEvent WORLD_RESTORE = register("world_restore");

    public static final SoundEvent AAA_RAILGUN = register("aaa_railgun");
    public static final SoundEvent AAA_BARRAGE = register("aaa_barrage");
    public static final SoundEvent AAA_DRILL = register("aaa_drill");
    public static final SoundEvent AAA_BOOST = register("aaa_boost");

    private ModSounds() {}

    private static SoundEvent register(String name) {
        Identifier id = new Identifier(GungnirMod.MOD_ID, name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void init() {
        // 触发静态字段初始化完成注册
    }
}
