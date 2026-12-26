package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.blade.SlashBladeCombatManager;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * 拔刀剑「幻影剑 (Phantom Sword)」3D 光刃投射体：
 * 1) 召唤后短暂悬停指向目标（delayTicks）；
 * 2) 随后以极高速度穿刺飞射，命中敌人触发爆裂刀光、伤害结算与连击评级加成。
 */
public class PhantomSwordEntity extends Entity {

    private static final TrackedData<Integer> PRIMARY_COLOR = DataTracker.registerData(PhantomSwordEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> CORE_COLOR = DataTracker.registerData(PhantomSwordEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> AIM_YAW = DataTracker.registerData(PhantomSwordEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> AIM_PITCH = DataTracker.registerData(PhantomSwordEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Boolean> LAUNCHED = DataTracker.registerData(PhantomSwordEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private UUID ownerUuid;
    private Vec3d aimDir = new Vec3d(0, 0, 1);
    private float damage = 18f;
    private int delayTicks = 6;
    private boolean obliterating = false;

    public PhantomSwordEntity(EntityType<?> type, World world) {
        super(type, world);
        this.noClip = true;
        this.ignoreCameraFrustum = true;
    }

    public static PhantomSwordEntity spawn(ServerWorld world, ServerPlayerEntity owner, Vec3d pos, Vec3d dir,
                                           float damage, int primaryColor, int coreColor, int delayTicks, boolean obliterating) {
        PhantomSwordEntity e = new PhantomSwordEntity(GungnirMod.PHANTOM_SWORD_ENTITY, world);
        e.setPosition(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUuid();
        e.aimDir = dir.normalize();
        e.damage = damage;
        e.delayTicks = Math.max(1, delayTicks);
        e.obliterating = obliterating;

        float yaw = (float) (Math.toDegrees(Math.atan2(-e.aimDir.x, e.aimDir.z)));
        float pitch = (float) (-Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, e.aimDir.y)))));
        e.dataTracker.set(PRIMARY_COLOR, primaryColor);
        e.dataTracker.set(CORE_COLOR, coreColor);
        e.dataTracker.set(AIM_YAW, yaw);
        e.dataTracker.set(AIM_PITCH, pitch);
        e.dataTracker.set(LAUNCHED, false);
        world.spawnEntity(e);
        return e;
    }

    @Override
    protected void initDataTracker() {
        this.dataTracker.startTracking(PRIMARY_COLOR, 0x74F9FF);
        this.dataTracker.startTracking(CORE_COLOR, 0xFFFFFF);
        this.dataTracker.startTracking(AIM_YAW, 0f);
        this.dataTracker.startTracking(AIM_PITCH, 0f);
        this.dataTracker.startTracking(LAUNCHED, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient()) {
            if (isLaunched()) {
                this.getWorld().addParticle(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
            }
            return;
        }

        ServerWorld sw = (ServerWorld) this.getWorld();
        if (this.age > delayTicks + 32) {
            this.discard();
            return;
        }

        if (this.age < delayTicks) {
            return; // 悬浮锁定待发阶段
        }

        if (this.age == delayTicks) {
            this.dataTracker.set(LAUNCHED, true);
            sw.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ITEM_TRIDENT_THROW, SoundCategory.PLAYERS, 0.55f, 1.9f);
        }

        // 高速穿刺前进（每 tick 2.4 格，分段防穿墙漏检）
        ServerPlayerEntity owner = ownerUuid != null ? sw.getServer().getPlayerManager().getPlayer(ownerUuid) : null;
        Vec3d cur = this.getPos();
        int subSteps = 3;
        double stepDist = 2.4 / subSteps;
        for (int s = 0; s < subSteps; s++) {
            Vec3d next = cur.add(aimDir.multiply(stepDist));
            Box hitBox = new Box(next.x - 0.85, next.y - 0.85, next.z - 0.85, next.x + 0.85, next.y + 0.85, next.z + 0.85);
            for (Entity target : sw.getOtherEntities(this, hitBox)) {
                if (!(target instanceof LivingEntity living) || target == owner || GungnirProtection.hasGungnir(living)) continue;
                SlashBladeCombatManager.onPhantomSwordHit(sw, owner, living, damage, obliterating);
                SlashEffectEntity.spawn(sw, next, getAimYaw(), getAimPitch(), (sw.random.nextFloat() - 0.5f) * 140f,
                        1.85f, getPrimaryColor(), getCoreColor(), 6, false);
                sw.playSound(null, next.x, next.y, next.z,
                        SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 0.85f, 1.65f);
                this.discard();
                return;
            }
            if (sw.getBlockState(BlockPos.ofFloored(next.x, next.y, next.z)).isSolid()) {
                sw.spawnParticles(ParticleTypes.CRIT, next.x, next.y, next.z, 6, 0.2, 0.2, 0.2, 0.1);
                this.discard();
                return;
            }
            cur = next;
        }
        this.setPosition(cur.x, cur.y, cur.z);
    }

    public int getPrimaryColor() { return this.dataTracker.get(PRIMARY_COLOR); }
    public int getCoreColor() { return this.dataTracker.get(CORE_COLOR); }
    public float getAimYaw() { return this.dataTracker.get(AIM_YAW); }
    public float getAimPitch() { return this.dataTracker.get(AIM_PITCH); }
    public boolean isLaunched() { return this.dataTracker.get(LAUNCHED); }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 200.0 * 200.0;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        if (nbt.containsUuid("Owner")) ownerUuid = nbt.getUuid("Owner");
        damage = nbt.getFloat("Damage");
        delayTicks = nbt.getInt("Delay");
        obliterating = nbt.getBoolean("Oblit");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        if (ownerUuid != null) nbt.putUuid("Owner", ownerUuid);
        nbt.putFloat("Damage", damage);
        nbt.putInt("Delay", delayTicks);
        nbt.putBoolean("Oblit", obliterating);
    }
}
