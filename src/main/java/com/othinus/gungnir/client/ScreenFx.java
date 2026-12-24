package com.othinus.gungnir.client;

import com.othinus.gungnir.entity.BethlehemStarEntity;
import com.othinus.gungnir.entity.BigBangBombEntity;
import com.othinus.gungnir.entity.CoronzonRitualEntity;
import com.othinus.gungnir.entity.DragonStrikeEntity;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.entity.MathersRitualEntity;
import com.othinus.gungnir.entity.NephthysRitualEntity;
import com.othinus.gungnir.entity.ProserpinaRitualEntity;
import com.othinus.gungnir.entity.RosicrucianDomainEntity;
import com.othinus.gungnir.entity.ThrownGungnirEntity;
import com.othinus.gungnir.entity.WorldRiftEntity;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.RotationAxis;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * 客户端终极大招屏幕特效：
 * - 屏幕震动（通过 GameRendererShakeMixin 注入镜头抖动）；
 * - 全屏闪光（按体系配色）。
 * 每个客户端 tick 扫描世界内的大招实体，在关键时刻（爆炸/光束/崩塌）各触发一次，
 * 强度随玩家与爆心的距离衰减，可靠且不受视野剔除影响。
 */
public final class ScreenFx {

    private static float shake = 0.0f;       // 当前震动强度（0~1.5）
    private static float flash = 0.0f;       // 当前闪光透明度（0~1）
    private static int flashColor = 0xFFFFFF;
    private static int ticks = 0;

    private static final Map<Integer, Set<Integer>> FIRED = new HashMap<>();

    private ScreenFx() {}

    public static void register() {
        HudRenderCallback.EVENT.register(ScreenFx::renderFlash);
    }

    /** 在世界坐标 (x,y,z) 触发：半径 radius 内按距离衰减的震动与闪光。 */
    public static void trigger(double x, double y, double z, double radius, float shakeAmt, float flashAmt, int color) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        double d = Math.sqrt(mc.player.squaredDistanceTo(x, y, z));
        float k = (float) Math.max(0.0, 1.0 - d / radius);
        if (k <= 0.0f) return;
        k = 0.35f + 0.65f * k; // 远处仍保留一定余波
        shake = Math.min(1.5f, Math.max(shake, shakeAmt * k));
        if (flashAmt * k > flash) {
            flash = Math.min(1.0f, flashAmt * k);
            flashColor = color;
        }
    }

    private static boolean once(Entity e, int key) {
        return FIRED.computeIfAbsent(e.getId(), id -> new HashSet<>()).add(key);
    }

    /** age 处于 [tick, tick+20) 窗口内且未触发过时触发。 */
    private static void at(Entity e, int age, int tick, double radius, float s, float f, int color, double yOff) {
        if (age >= tick && age < tick + 20 && once(e, tick)) {
            trigger(e.getX(), e.getY() + yOff, e.getZ(), radius, s, f, color);
        }
    }

    public static void clientTick(MinecraftClient mc) {
        // 衰减
        shake = Math.max(0.0f, shake * 0.86f - 0.01f);
        flash = Math.max(0.0f, flash * 0.84f - 0.012f);
        if (mc.world == null) {
            FIRED.clear();
            return;
        }

        Set<Integer> alive = new HashSet<>();
        for (Entity e : mc.world.getEntities()) {
            if (e instanceof BethlehemStarEntity b) {
                alive.add(e.getId());
                int a = b.getStarAge();
                at(e, a, 65, 140, 0.35f, 0.25f, 0xFFE9A0, 0);
                at(e, a, 105, 160, 0.9f, 0.75f, 0xFFF4CC, 0);
            } else if (e instanceof BigBangBombEntity b) {
                alive.add(e.getId());
                int a = b.getBombAge();
                at(e, a, 46, 120, 0.25f, 0.15f, 0xD6B0FF, 8);
                at(e, a, 70, 200, 1.4f, 1.0f, 0xFFFFFF, 8);
            } else if (e instanceof MathersRitualEntity m) {
                alive.add(e.getId());
                int a = m.getRitualAge();
                for (int t : new int[]{45, 62, 79, 96}) at(e, a, t, 80, 0.25f, 0.12f, 0xFFD27A, 0);
                at(e, a, 120, 150, 1.0f, 0.8f, 0xFFF1C2, 0);
            } else if (e instanceof RosicrucianDomainEntity r) {
                alive.add(e.getId());
                int a = r.getDomainAge();
                int col = r.getDomainMode() == RosicrucianDomainEntity.MODE_CRC ? 0xFFB070 : 0xFFD0E0;
                at(e, a, 72, 150, 1.0f, 0.8f, col, 0);
                at(e, a, 92, 120, 0.6f, 0.4f, col, 0);
            } else if (e instanceof ProserpinaRitualEntity p) {
                alive.add(e.getId());
                int a = p.getRitualAge();
                if (p.getRitualMode() == ProserpinaRitualEntity.MODE_STYX) {
                    at(e, a, ProserpinaRitualEntity.TRIGGER_TICK, 200, 0.7f, 0.5f, 0xDDF4FF, 0);
                    at(e, a, ProserpinaRitualEntity.EXPLODE_TICK, 260, 1.5f, 1.0f, 0xF2FBFF, 60);
                } else {
                    at(e, a, ProserpinaRitualEntity.TRIGGER_TICK, 100, 0.25f, 0.35f, 0xB8FFC8, 0);
                }
            } else if (e instanceof NephthysRitualEntity n) {
                alive.add(e.getId());
                at(e, n.getRitualAge(), NephthysRitualEntity.TRIGGER_TICK, 160, 1.2f, 0.8f, 0xC8FAFF, 0);
            } else if (e instanceof CoronzonRitualEntity c) {
                alive.add(e.getId());
                int a = c.getRitualAge();
                if (c.getRitualMode() == CoronzonRitualEntity.MODE_FLAMING_SWORD) {
                    at(e, a, CoronzonRitualEntity.SWORD_FIRE_TICK, 180, 1.4f, 0.9f, 0xFFB060, 0);
                } else {
                    at(e, a, CoronzonRitualEntity.ADIKALIKA_TRIGGER_TICK, 180, 1.4f, 0.85f, 0xFF2040, 0);
                }
            } else if (e instanceof WorldRiftEntity w) {
                alive.add(e.getId());
                int a = w.getAgeTicks();
                at(e, a, WorldRiftEntity.BEAM_START, 200, 0.5f, 0.6f, 0xFFFFFF, 0);
                at(e, a, WorldRiftEntity.RIFT_START, 400, 1.3f, 0.7f, 0x2A0A3A, 0);
            } else if (e instanceof ThrownGungnirEntity g) {
                alive.add(e.getId());
                if (g.getPhase() == ThrownGungnirEntity.PHASE_BEAM) {
                    at(e, g.getPhaseTicks(), 0, 150, 0.6f, 0.5f, 0xE8DAFF, 0);
                    at(e, g.getPhaseTicks(), ThrownGungnirEntity.BEAM_DURATION - 2, 180, 1.3f, 0.9f, 0xFFFFFF, 0);
                }
            } else if (e instanceof DragonStrikeEntity d) {
                alive.add(e.getId());
                int a = d.getStrikeAge();
                if (d.getStrikeMode() == DragonStrikeEntity.MODE_DRAGON_STRIKE) {
                    at(e, a, 2, 120, 0.75f, 0.35f, 0xFF2040, 0);
                } else {
                    at(e, a, 2, 180, 1.35f, 0.85f, 0xFFB8E0, 0);
                }
            } else if (e instanceof MagicCastEffectEntity m && m.getTier() >= 4) {
                alive.add(e.getId());
                at(e, m.getEffectAge(), 1, 90, 0.55f, 0.3f, themeColor(m.getColorTheme()), 0);
            }
        }

        if (++ticks % 100 == 0) {
            Iterator<Integer> it = FIRED.keySet().iterator();
            while (it.hasNext()) {
                if (!alive.contains(it.next())) it.remove();
            }
        }
    }

    public static int themeColor(int theme) {
        return switch (theme) {
            case MagicCastEffectEntity.COLOR_FIRE -> 0xFF8A5C;
            case MagicCastEffectEntity.COLOR_FROST -> 0xCFF2FF;
            case MagicCastEffectEntity.COLOR_THUNDER -> 0xBFE8FF;
            case MagicCastEffectEntity.COLOR_COSMIC -> 0xE0C8FF;
            default -> 0xFFF0B0;
        };
    }

    /** 由 GameRendererShakeMixin 调用：对世界视图施加随机平移 + 滚转抖动。 */
    public static void applyShake(MatrixStack matrices, float tickDelta) {
        if (shake <= 0.01f) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        float time = (mc.world.getTime() + tickDelta);
        float s = shake * shake;
        float ox = (float) (Math.sin(time * 2.7) + Math.sin(time * 5.3) * 0.5) * 0.06f * s;
        float oy = (float) (Math.cos(time * 3.1) + Math.sin(time * 6.7) * 0.5) * 0.06f * s;
        float roll = (float) (Math.sin(time * 4.1) * 1.6f * s);
        matrices.translate(ox, oy, 0.0f);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));
    }

    private static void renderFlash(DrawContext ctx, RenderTickCounter tickCounter) {
        if (flash <= 0.01f) return;
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        int a = Math.min(255, (int) (flash * 230));
        ctx.fill(0, 0, w, h, (a << 24) | (flashColor & 0xFFFFFF));
    }
}
