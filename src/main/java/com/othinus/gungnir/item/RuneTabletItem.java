package com.othinus.gungnir.item;

import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.block.Blocks;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 北欧卢恩术式石板（苏尔特尔之炎 / 托尔之雷 / 霜巨人极寒 / 芬里尔之噬）：
 * 施展即可消耗魔力释放对应北欧特有术式，并永久领悟该术式（全掌握 6/6 北欧术式方可晋升半步魔神与主神之枪）。
 */
public class RuneTabletItem extends Item {

    public enum RuneType { FIRE, THUNDER, FROST, FENRIR }

    private final RuneType runeType;

    public RuneTabletItem(RuneType runeType) {
        super(com.othinus.gungnir.GungnirMod.baseItemSettings().maxCount(1).rarity(Rarity.UNCOMMON));
        this.runeType = runeType;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
            float cost = switch (runeType) {
                case FIRE -> 30f;
                case THUNDER -> 40f;
                case FROST -> 35f;
                case FENRIR -> 45f;
            };
            if (!PlayerMagicData.consumeMana(sp, cost)) {
                return ActionResult.FAIL;
            }

            ServerWorld sw = sp.getServerWorld();
            HitResult hit = sp.raycast(48.0, 0.0f, false);
            Vec3d pos = hit.getPos();

            switch (runeType) {
                case FIRE -> {
                    PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_SURTUR_FIRE);
                    MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 1, MagicCastEffectEntity.COLOR_FIRE);
                    sw.createExplosion(sp, pos.x, pos.y, pos.z, 3.0f, true, World.ExplosionSourceType.NONE);
                    sw.spawnParticles(ParticleTypes.FLAME, pos.x, pos.y + 0.5, pos.z, 65, 2.5, 1.5, 2.5, 0.12);
                    sw.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 1.6f, 0.65f);
                    damageArea(sw, sp, pos, 5.0, 26.0f, l -> l.setOnFireFor(8));
                }
                case THUNDER -> {
                    PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_THOR_THUNDER);
                    MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 1, MagicCastEffectEntity.COLOR_THUNDER);
                    for (int i = 0; i < 3; i++) {
                        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(sw, net.minecraft.entity.SpawnReason.TRIGGERED);
                        if (bolt != null) {
                            double ox = (i == 0) ? 0 : (sw.random.nextDouble() - 0.5) * 4.5;
                            double oz = (i == 0) ? 0 : (sw.random.nextDouble() - 0.5) * 4.5;
                            bolt.refreshPositionAfterTeleport(pos.x + ox, pos.y, pos.z + oz);
                            bolt.setChanneler(sp);
                            sw.spawnEntity(bolt);
                        }
                    }
                    damageArea(sw, sp, pos, 5.5, 32.0f, null);
                }
                case FROST -> {
                    PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_FROST_GIANT);
                    MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 1, MagicCastEffectEntity.COLOR_FROST);
                    // 霜巨人极寒：冻结周围 10 格敌人与水面
                    Vec3d center = sp.getPos();
                    sw.spawnParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 1.0, center.z, 120, 6.0, 2.5, 6.0, 0.08);
                    sw.playSound(null, center.x, center.y, center.z, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.8f, 0.6f);
                    BlockPos bp = sp.getBlockPos();
                    BlockPos.Mutable mut = new BlockPos.Mutable();
                    for (int dx = -8; dx <= 8; dx++) {
                        for (int dy = -2; dy <= 2; dy++) {
                            for (int dz = -8; dz <= 8; dz++) {
                                if (dx * dx + dz * dz > 64) continue;
                                mut.set(bp.getX() + dx, bp.getY() + dy, bp.getZ() + dz);
                                if (sw.getBlockState(mut).isOf(Blocks.WATER)) {
                                    sw.setBlockState(mut, Blocks.PACKED_ICE.getDefaultState(), 2);
                                }
                            }
                        }
                    }
                    damageArea(sw, sp, center, 10.0, 28.0f, l -> {
                        l.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 140, 4));
                        l.setFrozenTicks(260);
                    });
                }
                case FENRIR -> {
                    PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_FENRIR_FANG);
                    MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 1, MagicCastEffectEntity.COLOR_COSMIC);
                    // 魔狼芬里尔之噬：前方 14 格暗金魔狼巨颚撕裂
                    Vec3d look = sp.getRotationVec(1.0f).normalize();
                    Vec3d biteCenter = sp.getEyePos().add(look.multiply(7.0));
                    sw.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, biteCenter.x, biteCenter.y, biteCenter.z, 70, 3.0, 2.0, 3.0, 0.12);
                    sw.spawnParticles(ParticleTypes.CRIT, biteCenter.x, biteCenter.y, biteCenter.z, 60, 3.0, 2.0, 3.0, 0.25);
                    sw.playSound(null, biteCenter.x, biteCenter.y, biteCenter.z, SoundEvents.ENTITY_WOLF_HOWL, SoundCategory.PLAYERS, 2.0f, 0.55f);
                    sw.playSound(null, biteCenter.x, biteCenter.y, biteCenter.z, SoundEvents.ENTITY_EVOKER_FANGS_ATTACK, SoundCategory.PLAYERS, 2.0f, 0.7f);
                    damageArea(sw, sp, biteCenter, 6.5, 44.0f, l ->
                            l.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 100, 2)));
                }
            }
            sp.getItemCooldownManager().set(this.getDefaultStack(), 24);
        }
        return ActionResult.SUCCESS;
    }

    private static void damageArea(ServerWorld sw, ServerPlayerEntity sp, Vec3d pos, double radius, float dmg,
                                   @Nullable java.util.function.Consumer<LivingEntity> extra) {
        Box box = new Box(pos.x - radius, pos.y - radius, pos.z - radius, pos.x + radius, pos.y + radius, pos.z + radius);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.damage(sw, sw.getDamageSources().playerAttack(sp), dmg);
                if (extra != null) extra.accept(living);
            }
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        switch (runeType) {
            case FIRE -> {
                tooltip.add(RainbowTextUtil.flowing("北欧火炎术式 · 苏尔特尔之炎", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.0f, true, false));
                tooltip.add(Text.literal("§e右键消耗 30 魔力：§f在准星处引爆灼热北欧火炎冲击波并领悟该术式"));
            }
            case THUNDER -> {
                tooltip.add(RainbowTextUtil.flowing("北欧雷霆术式 · 托尔之雷", AaaArmorItem.AAA_CYBER_PALETTE, 1.0f, true, false));
                tooltip.add(Text.literal("§e右键消耗 40 魔力：§f降下三重神圣连锁雷暴并领悟该术式"));
            }
            case FROST -> {
                tooltip.add(RainbowTextUtil.flowing("约顿海姆术式 · 霜巨人极寒", AaaArmorItem.AAA_CYBER_PALETTE, 1.0f, true, false));
                tooltip.add(Text.literal("§e右键消耗 35 魔力：§f释放绝对寒域冻结周围 10 格敌人与水体并领悟该术式"));
            }
            case FENRIR -> {
                tooltip.add(RainbowTextUtil.flowing("灭世魔狼术式 · 芬里尔之噬", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.1f, true, false));
                tooltip.add(Text.literal("§e右键消耗 45 魔力：§f召唤魔狼巨颚撕咬前方敌人并施加凋零流血，领悟该术式"));
            }
        }
    }
}
