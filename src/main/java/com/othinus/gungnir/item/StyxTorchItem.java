package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.ProserpinaRitualEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 希腊-罗马神话系魔神 · 普洛塞庇娜（Proserpina）灵装 —— 「冥河一炬（Torch of Styx）」：
 * （生存模式不可获得，持有即成为完美魔神：绝对防御、免疫指令与虚空、无限魔力与创造飞行）
 * - 左键：无穷大绝对抹杀（可击杀创造模式玩家，但对另一位完美魔神无效）；
 * - 点击右键（短按）：切换形态【春之女神】（默认）↔【冥河女神】；
 * - 长按右键 10 秒（200 ticks）：
 *   · 【春之女神】：以玩家为中心升起红绿色魔法阵，3 秒后向地面释放光束，赐予所有实体一次免疫死亡效果并令农作物/树苗成熟；若已释放【神罚·春逝】则将世界恢复原样！
 *   · 【冥河女神】（神罚·春逝）：头顶 10 格以上展开蓝白色魔法阵与旋转正二十面体，3 秒后大雪纷飞，全图随机化为蓝冰/浮冰，半径 100 格圆周升起 16 柱巨型冰刺，抹杀除完美魔神外的所有实体！
 */
public class StyxTorchItem extends Item {

    public static final int CHARGE_TICKS = 200; // 长按 10 秒
    private static final String FORM_KEY = "ProserpinaForm"; // 0 = 春之女神(默认), 1 = 冥河女神

    public static final int[] SPRING_PALETTE = {0x2ECC71, 0xFF6B81, 0x55EFC4, 0xFF4757};
    public static final int[] STYX_PALETTE = {0x74B9FF, 0xE8F8FF, 0x00D2D3, 0xA4B0BE};

    public StyxTorchItem() {
        super(new Settings().maxCount(1).rarity(Rarity.EPIC).fireproof());
    }

    public static boolean isStyxForm(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return nbt != null && nbt.getInt(FORM_KEY) == 1;
    }

    public static void toggleForm(ItemStack stack) {
        int next = isStyxForm(stack) ? 0 : 1;
        stack.getOrCreateNbt().putInt(FORM_KEY, next);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.getWorld().isClient()) {
            GungnirProtection.obliterate(target, attacker);
        }
        return true;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public int getMaxUseTime(ItemStack stack) {
        return 72000;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.getItemCooldownManager().isCoolingDown(this)) {
            return TypedActionResult.fail(stack);
        }
        user.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int used = getMaxUseTime(stack) - remainingUseTicks;
        boolean styx = isStyxForm(stack);

        if (world.isClient()) {
            // 蓄力粒子反馈
            if (used > 10 && used < CHARGE_TICKS && used % 2 == 0) {
                double r = 1.6 + (used / (double) CHARGE_TICKS) * 2.5;
                double a = used * 0.28;
                world.addParticle(
                        styx ? ParticleTypes.SNOWFLAKE : ParticleTypes.HAPPY_VILLAGER,
                        user.getX() + Math.cos(a) * r,
                        user.getY() + 1.0 + (styx ? 1.5 : 0.2),
                        user.getZ() + Math.sin(a) * r,
                        0, 0.08, 0);
            } else if (used >= CHARGE_TICKS) {
                if (user instanceof PlayerEntity p) {
                    p.getItemCooldownManager().set(this, 40);
                }
                user.clearActiveItem();
            }
            return;
        }

        if (!(user instanceof ServerPlayerEntity sp)) return;

        // 蓄力倒计时简洁提示
        if (used == 20 || used == 60 || used == 100 || used == 140 || used == 180) {
            int leftSec = (CHARGE_TICKS - used) / 20;
            String title = styx ? "❄ 神罚·春逝 蓄力 (" + leftSec + "s) ❄" : "✿ 春之女神 蓄力 (" + leftSec + "s) ✿";
            sp.sendMessage(RainbowTextUtil.flowing(title, styx ? STYX_PALETTE : SPRING_PALETTE, 1.3f, true, false), true);
        }

        // 满 10 秒：自动取消右键状态并设 2 秒防误触冷却，释放终极权能！
        if (used >= CHARGE_TICKS) {
            sp.clearActiveItem();
            sp.getItemCooldownManager().set(this, 40);
            ServerWorld sw = sp.getServerWorld();

            ProserpinaRitualEntity.spawn(sw, sp, sp.getPos(),
                    styx ? ProserpinaRitualEntity.MODE_STYX : ProserpinaRitualEntity.MODE_SPRING);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 3.2f, styx ? 0.85f : 1.15f);

            if (styx) {
                sp.sendMessage(RainbowTextUtil.flowing("❄ 神罚 · 春逝 ❄", STYX_PALETTE, 1.6f, true, false), true);
            } else {
                sp.sendMessage(RainbowTextUtil.flowing("✿ 春之女神 · 万物苏生 ✿", SPRING_PALETTE, 1.6f, true, false), true);
            }
        }
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) return;
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;

        int used = getMaxUseTime(stack) - remainingUseTicks;
        // 短按/点击右键（未满 10 秒，且 ≤ 15 ticks 视为点击切换形态）
        if (used <= 15) {
            toggleForm(stack);
            boolean styx = isStyxForm(stack);
            sp.getServerWorld().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.3f, styx ? 0.75f : 1.35f);
            sp.sendMessage(RainbowTextUtil.flowing(
                    styx ? "❄ 形态切换：冥河女神 ❄" : "✿ 形态切换：春之女神 ✿",
                    styx ? STYX_PALETTE : SPRING_PALETTE, 1.4f, true, false), true);
        }
    }

    @Override
    public Text getName(ItemStack stack) {
        boolean styx = isStyxForm(stack);
        String label = styx ? "普洛塞庇娜 · 冥河一炬 [冥河女神]" : "普洛塞庇娜 · 冥河一炬 [春之女神]";
        return RainbowTextUtil.flowing(label, styx ? STYX_PALETTE : SPRING_PALETTE, 1.45f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        boolean styx = isStyxForm(stack);
        tooltip.add(RainbowTextUtil.rainbow("✦ 希腊-罗马神话 · 冥后魔神普洛塞庇娜 ✦", 1.35f, true));
        tooltip.add(Text.literal("当前形态：" + (styx ? "【冥河女神】" : "【春之女神】")).formatted(styx ? Formatting.AQUA : Formatting.GREEN));
        tooltip.add(Text.literal("被动：完美魔神（绝对防御、免疫指令与虚空、无限魔力与创造飞行）").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("左键：无穷大绝对抹杀（可击杀创造模式玩家，对完美魔神无效）").formatted(Formatting.RED));
        tooltip.add(Text.literal("点击右键：切换【春之女神】↔【冥河女神】形态").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("长按右键 10 秒：").formatted(Formatting.LIGHT_PURPLE));
        tooltip.add(Text.literal("  · 春之女神：红绿魔法阵降光束，赐予所有实体一次免死、催熟农作物与树苗，并复原【神罚·春逝】").formatted(Formatting.GREEN));
        tooltip.add(Text.literal("  · 冥河女神：头顶蓝白阵与旋转正二十面体，大雪纷飞、全图化为蓝冰/浮冰、百格圆周升起16柱冰刺并抹杀非完美魔神").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("※ 仅限创造模式/指令获取，生存不可获得").formatted(Formatting.GRAY));
    }
}
