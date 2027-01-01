package com.othinus.gungnir.magic;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.item.AcquaMercyCoreItem;
import com.othinus.gungnir.item.AlmightyThorCoreItem;
import com.othinus.gungnir.item.BabaYagaRelicItem;
import com.othinus.gungnir.item.BlastingRodItem;
import com.othinus.gungnir.item.CrcRoseCrossItem;
import com.othinus.gungnir.item.FiammaHolyRightCoreItem;
import com.othinus.gungnir.item.FortuneBlackBoxItem;
import com.othinus.gungnir.item.IncompleteMagicGodCoreItem;
import com.othinus.gungnir.item.InnocentiusCoreItem;
import com.othinus.gungnir.item.JohnsPenGrimoireItem;
import com.othinus.gungnir.item.KingsfordDiscItem;
import com.othinus.gungnir.item.MathersGrimoireItem;
import com.othinus.gungnir.item.MinorArcanaDeckItem;
import com.othinus.gungnir.item.OllerusThroneCoreItem;
import com.othinus.gungnir.item.RuneTabletItem;
import com.othinus.gungnir.item.SprengelRoseStaffItem;
import com.othinus.gungnir.item.TerraLightCoreItem;
import com.othinus.gungnir.item.VentoHammerCoreItem;
import com.othinus.gungnir.util.RainbowTextUtil;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/**
 * 类似饰品栏的专属「魔导核心匣（6 格）」数据管理器：
 * - 可装载四大北欧卢恩石板、全能神托尔雷核、不完全魔神核心等魔法核心；
 * - 永久保存到玩家 NBT 存档；
 * - 支持 [K] 打开核心匣界面、[B] 快速切换当前激活核心、[Z] / [Shift+Z] 直接释放当前核心技能！
 */
public final class MagicCoreInventory {

    public static final int SLOT_COUNT = 6;

    public static final class CoreHolder {
        public final SimpleContainer inventory = new SimpleContainer(SLOT_COUNT) {
            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return isMagicCore(stack);
            }
        };
        public int activeSlot = 0;
    }

    private static final Map<UUID, CoreHolder> HOLDERS = new ConcurrentHashMap<>();

    private MagicCoreInventory() {}

    public static CoreHolder get(UUID uuid) {
        return HOLDERS.computeIfAbsent(uuid, k -> new CoreHolder());
    }

    /**
     * 判断物品是否可装入「魔导核心匣」。
     */
    public static boolean isMagicCore(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.getItem() instanceof RuneTabletItem
                || stack.getItem() instanceof AlmightyThorCoreItem
                || stack.getItem() instanceof OllerusThroneCoreItem
                || stack.getItem() instanceof IncompleteMagicGodCoreItem
                || stack.getItem() instanceof InnocentiusCoreItem
                || stack.getItem() instanceof JohnsPenGrimoireItem
                || stack.getItem() instanceof BabaYagaRelicItem
                || stack.getItem() instanceof VentoHammerCoreItem
                || stack.getItem() instanceof TerraLightCoreItem
                || stack.getItem() instanceof AcquaMercyCoreItem
                || stack.getItem() instanceof FiammaHolyRightCoreItem
                || stack.getItem() instanceof MinorArcanaDeckItem
                || stack.getItem() instanceof FortuneBlackBoxItem
                || stack.getItem() instanceof MathersGrimoireItem
                || stack.getItem() instanceof BlastingRodItem
                || stack.getItem() instanceof SprengelRoseStaffItem
                || stack.getItem() instanceof KingsfordDiscItem
                || stack.getItem() instanceof CrcRoseCrossItem;
    }

    public static ItemStack getActiveCore(UUID uuid) {
        CoreHolder holder = get(uuid);
        int idx = Math.floorMod(holder.activeSlot, SLOT_COUNT);
        return holder.inventory.getItem(idx);
    }

    public static boolean hasItemInCoreBox(UUID uuid, net.minecraft.world.item.Item item) {
        CoreHolder holder = HOLDERS.get(uuid);
        if (holder == null) return false;
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (holder.inventory.getItem(i).is(item)) return true;
        }
        return false;
    }

    /**
     * [B] 键：切换到下一个已装载的非空魔法核心。
     */
    public static void cycleActiveCore(ServerPlayer player) {
        CoreHolder holder = get(player.getUUID());
        int start = Math.floorMod(holder.activeSlot, SLOT_COUNT);
        int found = -1;
        for (int offset = 1; offset <= SLOT_COUNT; offset++) {
            int idx = (start + offset) % SLOT_COUNT;
            if (!holder.inventory.getItem(idx).isEmpty()) {
                found = idx;
                break;
            }
        }
        if (found == -1) {
            player.displayClientMessage(RainbowTextUtil.flowing("✦ 魔导核心匣为空！请按 [K] 打开核心匣装载魔法核心 ✦",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), true);
            return;
        }
        holder.activeSlot = found;
        ItemStack active = holder.inventory.getItem(found);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.9f, 1.35f);
        player.displayClientMessage(RainbowTextUtil.flowing("✦ 切换激活魔导核心 [" + (found + 1) + "/6]：",
                        RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.2f, true, false)
                .append(active.getHoverName()), true);
        MagicNetworking.syncToPlayer(player, PlayerMagicData.get(player.getUUID()));
    }

    /**
     * [Z] / [Shift+Z] 键：直接施放当前激活槽位中的魔法核心技能（无需拿在手里！）。
     */
    public static void castActiveCore(ServerPlayer player) {
        ItemStack core = getActiveCore(player.getUUID());
        if (core.isEmpty()) {
            // 若当前槽为空但匣内有其他核心，自动切到第一个可用核心
            CoreHolder holder = get(player.getUUID());
            for (int i = 0; i < SLOT_COUNT; i++) {
                if (!holder.inventory.getItem(i).isEmpty()) {
                    holder.activeSlot = i;
                    core = holder.inventory.getItem(i);
                    break;
                }
            }
        }
        if (core.isEmpty()) {
            player.displayClientMessage(RainbowTextUtil.flowing("✦ 尚未装载魔法核心！请按 [K] 打开魔导核心匣 ✦",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.1f, false, false), true);
            return;
        }
        if (player.getCooldowns().isOnCooldown(core)) {
            return;
        }

        // 彻底避免篡改主手物品栈导致状态卡死：直接调用公开服务端施法方法！
        if (core.getItem() instanceof OllerusThroneCoreItem ollerus) {
            if (player.isShiftKeyDown()) {
                ollerus.castFairySpell(player);
            } else {
                ollerus.castInexplicableImpact(player);
            }
        } else if (core.getItem() instanceof FiammaHolyRightCoreItem fiamma) {
            if (player.isShiftKeyDown()) {
                fiamma.castHolyRightCounter(player);
            } else {
                fiamma.castThirdArmInstantStrike(player);
            }
        } else if (core.getItem() instanceof VentoHammerCoreItem vento) {
            if (player.isShiftKeyDown()) vento.castDivinePunishment(player); else vento.castAirHammer(player);
        } else if (core.getItem() instanceof TerraLightCoreItem terra) {
            if (player.isShiftKeyDown()) terra.castPriorityDefense(player); else terra.castLightExecutionBlade(player);
        } else if (core.getItem() instanceof AcquaMercyCoreItem acqua) {
            if (player.isShiftKeyDown()) acqua.castMercyOfMary(player); else acqua.castHydroTorrent(player);
        } else if (core.getItem() instanceof InnocentiusCoreItem inno) {
            if (player.isShiftKeyDown()) inno.castRuneFireDomain(player); else inno.castInnocentiusStrike(player);
        } else if (core.getItem() instanceof JohnsPenGrimoireItem jp) {
            if (player.isShiftKeyDown()) jp.castStGeorgeSanctuary(player); else jp.castDragonsBreath(player);
        } else if (core.getItem() instanceof BabaYagaRelicItem baba) {
            baba.castWaterOfLife(player);
        } else if (core.getItem() instanceof MinorArcanaDeckItem deck) {
            deck.castMinorArcana(player);
        } else if (core.getItem() instanceof FortuneBlackBoxItem box) {
            box.castBlackBox(player);
        } else if (core.getItem() instanceof MathersGrimoireItem mathers) {
            if (player.isShiftKeyDown()) mathers.cycleFourWeaponAndGuard(player); else mathers.castActiveFourWeapon(player);
        } else if (core.getItem() instanceof BlastingRodItem rod) {
            if (player.isShiftKeyDown()) rod.castPossibilityShift(player); else rod.castTenfoldMentalBlast(player);
        } else if (core.getItem() instanceof SprengelRoseStaffItem sprengel) {
            if (player.isShiftKeyDown()) sprengel.castGravityAndCoin(player); else sprengel.castStructureBreaker(player);
        } else if (core.getItem() instanceof KingsfordDiscItem kingsford) {
            if (player.isShiftKeyDown()) kingsford.castFourElementsDevour(player); else kingsford.castStraightLineAstrology(player);
        } else if (core.getItem() instanceof CrcRoseCrossItem crc) {
            if (player.isShiftKeyDown()) crc.castTransformationAndSteam(player); else crc.castCarbonBarrage(player);
        } else {
            // 使用安全副本临时调用原生 use()，且不触碰槽位内原始 ItemStack 引用，调用后立刻清理使用状态
            ItemStack prevMain = player.getMainHandItem();
            ItemStack tempCopy = core.copy();
            player.setItemInHand(InteractionHand.MAIN_HAND, tempCopy);
            try {
                tempCopy.getItem().use(player.serverLevel(), player, InteractionHand.MAIN_HAND);
            } finally {
                player.stopUsingItem();
                player.setItemInHand(InteractionHand.MAIN_HAND, prevMain);
            }
        }
        MagicNetworking.syncToPlayer(player, PlayerMagicData.get(player.getUUID()));
    }

    /**
     * [N] 键：无需手持核心，直接释放当前激活魔导核心的终极大招（例如欧雷尔斯「北欧王座」！）
     */
    public static void castActiveCoreUltimate(ServerPlayer player) {
        ItemStack core = getActiveCore(player.getUUID());
        if (core.isEmpty()) {
            CoreHolder holder = get(player.getUUID());
            for (int i = 0; i < SLOT_COUNT; i++) {
                if (!holder.inventory.getItem(i).isEmpty()) {
                    holder.activeSlot = i;
                    core = holder.inventory.getItem(i);
                    break;
                }
            }
        }
        if (core.isEmpty()) {
            player.displayClientMessage(RainbowTextUtil.flowing("✦ 尚未装载魔法核心！请按 [K] 打开魔导核心匣 ✦",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.1f, false, false), true);
            return;
        }
        if (player.getCooldowns().isOnCooldown(core)) {
            return;
        }

        // 若手持世界树魔导杖，自动享受 20% 魔力减耗！
        boolean hasStaff = player.getMainHandItem().is(GungnirMod.RUNIC_STAFF_ITEM)
                || player.getOffhandItem().is(GungnirMod.RUNIC_STAFF_ITEM);
        if (hasStaff) PlayerMagicData.beginStaffDiscount();
        try {
            if (core.getItem() instanceof OllerusThroneCoreItem ollerus) {
                ollerus.castNordicThroneUltimate(player);
            } else if (core.getItem() instanceof FiammaHolyRightCoreItem fiamma) {
                fiamma.castBethlehemStarUltimate(player);
            } else if (core.getItem() instanceof MathersGrimoireItem mathers) {
                mathers.castBlytheRoadUltimate(player);
            } else if (core.getItem() instanceof BlastingRodItem rod) {
                rod.castBigBangX10Ultimate(player);
            } else if (core.getItem() instanceof SprengelRoseStaffItem sprengel) {
                sprengel.castMortalDisillusion(player);
            } else if (core.getItem() instanceof KingsfordDiscItem kingsford) {
                kingsford.castSingingDiscUltimate(player);
            } else if (core.getItem() instanceof CrcRoseCrossItem crc) {
                crc.castFakeHellTarotUltimate(player);
            } else {
                // 其他核心默认触发其强力技能
                castActiveCore(player);
            }
        } finally {
            if (hasStaff) PlayerMagicData.endStaffDiscount();
        }
        MagicNetworking.syncToPlayer(player, PlayerMagicData.get(player.getUUID()));
    }

    public static void writeNbt(UUID uuid, CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registries) {
        CoreHolder holder = HOLDERS.get(uuid);
        if (holder == null) return;
        CompoundTag tag = new CompoundTag();
        tag.putInt("ActiveSlot", holder.activeSlot);
        ListTag list = new ListTag();
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack st = holder.inventory.getItem(i);
            if (!st.isEmpty()) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putByte("Slot", (byte) i);
                itemTag.put("Stack", st.save(registries));
                list.add(itemTag);
            }
        }
        tag.put("Items", list);
        nbt.put("GungnirCoreBox", tag);
    }

    public static void readNbt(UUID uuid, CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registries) {
        if (!nbt.contains("GungnirCoreBox", Tag.TAG_COMPOUND)) {
            HOLDERS.remove(uuid);
            return;
        }
        CompoundTag tag = nbt.getCompound("GungnirCoreBox");
        CoreHolder holder = get(uuid);
        holder.activeSlot = Math.floorMod(tag.getInt("ActiveSlot"), SLOT_COUNT);
        holder.inventory.clearContent();
        ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag itemTag = list.getCompound(i);
            int slot = itemTag.getByte("Slot") & 255;
            if (slot < SLOT_COUNT) {
                if (itemTag.contains("Stack", Tag.TAG_COMPOUND)) {
                    holder.inventory.setItem(slot, ItemStack.parseOptional(registries, itemTag.getCompound("Stack")));
                } else {
                    holder.inventory.setItem(slot, ItemStack.parseOptional(registries, itemTag));
                }
            }
        }
    }

    public static void openScreen(ServerPlayer player) {
        player.openMenu(new net.minecraft.world.SimpleMenuProvider(
                (syncId, inv, p) -> new com.othinus.gungnir.screen.MagicCoreScreenHandler(syncId, inv, get(p.getUUID()).inventory),
                net.minecraft.network.chat.Component.literal("✦ 魔导核心匣 (6 槽位) ✦")
        ));
    }

    public static void resetAll() {
        HOLDERS.clear();
    }
}
