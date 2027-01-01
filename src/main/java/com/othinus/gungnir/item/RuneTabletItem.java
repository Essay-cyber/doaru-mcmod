package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 北欧卢恩术式石板（苏尔特尔之炎 / 托尔之雷 / 霜巨人极寒 / 芬里尔之噬）：
 * 施展即可消耗魔力释放对应北欧特有术式，并永久领悟该术式（全掌握 6/6 北欧术式方可晋升半步魔神与主神之枪）。
 */
public class RuneTabletItem extends Item {

    public enum RuneType { FIRE, THUNDER, FROST, FENRIR }

    private final RuneType runeType;

    public RuneTabletItem(RuneType runeType) {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.UNCOMMON));
        this.runeType = runeType;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!world.isClientSide() && user instanceof ServerPlayer sp) {
            float cost = switch (runeType) {
                case FIRE -> 30f;
                case THUNDER -> 40f;
                case FROST -> 35f;
                case FENRIR -> 45f;
            };
            if (!PlayerMagicData.consumeMana(sp, cost)) {
                return InteractionResult.FAIL;
            }

            ServerLevel sw = sp.serverLevel();
            HitResult hit = sp.pick(48.0, 0.0f, false);
            Vec3 pos = hit.getLocation();

            switch (runeType) {
                case FIRE -> {
                    PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_SURTUR_FIRE);
                    MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 1, MagicCastEffectEntity.COLOR_FIRE);
                    sw.explode(sp, pos.x, pos.y, pos.z, 3.0f, true, Level.ExplosionInteraction.NONE);
                    sw.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 0.5, pos.z, 65, 2.5, 1.5, 2.5, 0.12);
                    sw.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.6f, 0.65f);
                    damageArea(sw, sp, pos, 5.0, 26.0f, l -> l.igniteForSeconds(8));
                }
                case THUNDER -> {
                    PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_THOR_THUNDER);
                    MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 1, MagicCastEffectEntity.COLOR_THUNDER);
                    for (int i = 0; i < 3; i++) {
                        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sw, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
                        if (bolt != null) {
                            double ox = (i == 0) ? 0 : (sw.random.nextDouble() - 0.5) * 4.5;
                            double oz = (i == 0) ? 0 : (sw.random.nextDouble() - 0.5) * 4.5;
                            bolt.moveTo(pos.x + ox, pos.y, pos.z + oz);
                            bolt.setCause(sp);
                            sw.addFreshEntity(bolt);
                        }
                    }
                    damageArea(sw, sp, pos, 5.5, 32.0f, null);
                }
                case FROST -> {
                    PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_FROST_GIANT);
                    MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 1, MagicCastEffectEntity.COLOR_FROST);
                    // 霜巨人极寒：冻结周围 10 格敌人与水面
                    Vec3 center = sp.position();
                    sw.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 1.0, center.z, 120, 6.0, 2.5, 6.0, 0.08);
                    sw.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.8f, 0.6f);
                    BlockPos bp = sp.blockPosition();
                    BlockPos.MutableBlockPos mut = new BlockPos.MutableBlockPos();
                    for (int dx = -8; dx <= 8; dx++) {
                        for (int dy = -2; dy <= 2; dy++) {
                            for (int dz = -8; dz <= 8; dz++) {
                                if (dx * dx + dz * dz > 64) continue;
                                mut.set(bp.getX() + dx, bp.getY() + dy, bp.getZ() + dz);
                                if (sw.getBlockState(mut).is(Blocks.WATER)) {
                                    sw.setBlock(mut, Blocks.PACKED_ICE.defaultBlockState(), 2);
                                }
                            }
                        }
                    }
                    damageArea(sw, sp, center, 10.0, 28.0f, l -> {
                        l.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 4));
                        l.setTicksFrozen(260);
                    });
                }
                case FENRIR -> {
                    PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_FENRIR_FANG);
                    MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 1, MagicCastEffectEntity.COLOR_COSMIC);
                    // 魔狼芬里尔之噬：前方 14 格暗金魔狼巨颚撕裂
                    Vec3 look = sp.getViewVector(1.0f).normalize();
                    Vec3 biteCenter = sp.getEyePosition().add(look.scale(7.0));
                    sw.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, biteCenter.x, biteCenter.y, biteCenter.z, 70, 3.0, 2.0, 3.0, 0.12);
                    sw.sendParticles(ParticleTypes.CRIT, biteCenter.x, biteCenter.y, biteCenter.z, 60, 3.0, 2.0, 3.0, 0.25);
                    sw.playSound(null, biteCenter.x, biteCenter.y, biteCenter.z, SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 2.0f, 0.55f);
                    sw.playSound(null, biteCenter.x, biteCenter.y, biteCenter.z, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 2.0f, 0.7f);
                    damageArea(sw, sp, biteCenter, 6.5, 44.0f, l ->
                            l.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 2)));
                }
            }
            sp.getCooldowns().addCooldown(new ItemStack(this), 24);
        }
        return InteractionResult.SUCCESS;
    }

    private static void damageArea(ServerLevel sw, ServerPlayer sp, Vec3 pos, double radius, float dmg,
                                   @Nullable java.util.function.Consumer<LivingEntity> extra) {
        AABB box = new AABB(pos.x - radius, pos.y - radius, pos.z - radius, pos.x + radius, pos.y + radius, pos.z + radius);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtServer(sw, sw.damageSources().playerAttack(sp), dmg);
                if (extra != null) extra.accept(living);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        switch (runeType) {
            case FIRE -> {
                tooltip.add(RainbowTextUtil.flowing("北欧火炎术式 · 苏尔特尔之炎", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.0f, true, false));
                tooltip.add(Component.literal("§e右键消耗 30 魔力：§f在准星处引爆灼热北欧火炎冲击波并领悟该术式"));
            }
            case THUNDER -> {
                tooltip.add(RainbowTextUtil.flowing("北欧雷霆术式 · 托尔之雷", AaaArmorItem.AAA_CYBER_PALETTE, 1.0f, true, false));
                tooltip.add(Component.literal("§e右键消耗 40 魔力：§f降下三重神圣连锁雷暴并领悟该术式"));
            }
            case FROST -> {
                tooltip.add(RainbowTextUtil.flowing("约顿海姆术式 · 霜巨人极寒", AaaArmorItem.AAA_CYBER_PALETTE, 1.0f, true, false));
                tooltip.add(Component.literal("§e右键消耗 35 魔力：§f释放绝对寒域冻结周围 10 格敌人与水体并领悟该术式"));
            }
            case FENRIR -> {
                tooltip.add(RainbowTextUtil.flowing("灭世魔狼术式 · 芬里尔之噬", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.1f, true, false));
                tooltip.add(Component.literal("§e右键消耗 45 魔力：§f召唤魔狼巨颚撕咬前方敌人并施加凋零流血，领悟该术式"));
            }
        }
    }
}
