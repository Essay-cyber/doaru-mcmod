package com.othinus.gungnir;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * 模组原创音效注册表（跨加载器公共定义，由 Fabric / Forge 平台在各自注册时机注册）。
 */
public final class ModSounds {

    private static final Map<ResourceLocation, SoundEvent> ALL = new LinkedHashMap<>();

    public static final SoundEvent MAGIC_THROW = create("magic_throw");
    public static final SoundEvent MAGIC_CIRCLE = create("magic_circle");
    public static final SoundEvent MAGIC_BEAM = create("magic_beam");
    public static final SoundEvent PHASE_DESTROY = create("phase_destroy");
    public static final SoundEvent WORLD_RESTORE = create("world_restore");

    public static final SoundEvent AAA_RAILGUN = create("aaa_railgun");
    public static final SoundEvent AAA_BARRAGE = create("aaa_barrage");
    public static final SoundEvent AAA_DRILL = create("aaa_drill");
    public static final SoundEvent AAA_BOOST = create("aaa_boost");

    private ModSounds() {}

    private static SoundEvent create(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, name);
        SoundEvent ev = SoundEvent.createVariableRangeEvent(id);
        ALL.put(id, ev);
        return ev;
    }

    public static void registerAll(BiConsumer<ResourceLocation, SoundEvent> registrar) {
        ALL.forEach(registrar);
    }
}
