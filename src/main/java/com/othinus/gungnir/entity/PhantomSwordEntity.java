package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.blade.SlashBladeCombatManager;
import com.othinus.gungnir.util.GungnirProtection;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 拔刀剑「幻影剑 (Phantom Sword)」3D 光刃投射体：
 * 1) 召唤后短暂悬停指向目标（delayTicks）；
 * 2) 随后以极高速度穿刺飞射，命中敌人触发爆裂刀光、伤害结算与连击评级加成。
 */
public class PhantomSwordEntity extends Entity {

    private static final EntityDataAccessor<Integer> PRIMARY_COLOR = SynchedEntityData.defineId(PhantomSwordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CORE_COLOR = SynchedEntityData.defineId(PhantomSwordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> AIM_YAW = SynchedEntityData.defineId(PhantomSwordEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AIM_PITCH = SynchedEntityData.defineId(PhantomSwordEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> LAUNCHED = SynchedEntityData.defineId(PhantomSwordEntity.class, EntityDataSerializers.BOOLEAN);

    private UUID ownerUuid;
    private Vec3 aimDir = new Vec3(0, 0, 1);
    private float damage = 18f;
    private int delayTicks = 6;
    private boolean obliterating = false;

    public PhantomSwordEntity(EntityType<?> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public static PhantomSwordEntity spawn(ServerLevel world, ServerPlayer owner, Vec3 pos, Vec3 dir,
                                           float damage, int primaryColor, int coreColor, int delayTicks, boolean obliterating) {
        PhantomSwordEntity e = new PhantomSwordEntity(GungnirMod.PHANTOM_SWORD_ENTITY, world);
        e.setPos(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUUID();
        e.aimDir = dir.normalize();
        e.damage = damage;
        e.delayTicks = Math.max(1, delayTicks);
        e.obliterating = obliterating;

        float yaw = (float) (Math.toDegrees(Math.atan2(-e.aimDir.x, e.aimDir.z)));
        float pitch = (float) (-Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, e.aimDir.y)))));
        e.entityData.set(PRIMARY_COLOR, primaryColor);
        e.entityData.set(CORE_COLOR, coreColor);
        e.entityData.set(AIM_YAW, yaw);
        e.entityData.set(AIM_PITCH, pitch);
        e.entityData.set(LAUNCHED, false);
        world.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PRIMARY_COLOR, 0x74F9FF);
        builder.define(CORE_COLOR, 0xFFFFFF);
        builder.define(AIM_YAW, 0f);
        builder.define(AIM_PITCH, 0f);
        builder.define(LAUNCHED, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            if (isLaunched()) {
                this.level().addParticle(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
            }
            return;
        }

        ServerLevel sw = (ServerLevel) this.level();
        if (this.tickCount > delayTicks + 32) {
            this.discard();
            return;
        }

        if (this.tickCount < delayTicks) {
            return; // 悬浮锁定待发阶段
        }

        if (this.tickCount == delayTicks) {
            this.entityData.set(LAUNCHED, true);
            sw.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.55f, 1.9f);
        }

        // 高速穿刺前进（每 tick 2.4 格，分段防穿墙漏检）
        ServerPlayer owner = ownerUuid != null ? sw.getServer().getPlayerList().getPlayer(ownerUuid) : null;
        Vec3 cur = this.position();
        int subSteps = 3;
        double stepDist = 2.4 / subSteps;
        for (int s = 0; s < subSteps; s++) {
            Vec3 next = cur.add(aimDir.scale(stepDist));
            AABB hitBox = new AABB(next.x - 0.85, next.y - 0.85, next.z - 0.85, next.x + 0.85, next.y + 0.85, next.z + 0.85);
            for (Entity target : sw.getEntities(this, hitBox)) {
                if (!(target instanceof LivingEntity living) || target == owner || GungnirProtection.hasGungnir(living)) continue;
                SlashBladeCombatManager.onPhantomSwordHit(sw, owner, living, damage, obliterating);
                SlashEffectEntity.spawn(sw, next, getAimYaw(), getAimPitch(), (sw.random.nextFloat() - 0.5f) * 140f,
                        1.85f, getPrimaryColor(), getCoreColor(), 6, false);
                sw.playSound(null, next.x, next.y, next.z,
                        SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.85f, 1.65f);
                this.discard();
                return;
            }
            if (sw.getBlockState(BlockPos.containing(next.x, next.y, next.z)).isSolid()) {
                sw.sendParticles(ParticleTypes.CRIT, next.x, next.y, next.z, 6, 0.2, 0.2, 0.2, 0.1);
                this.discard();
                return;
            }
            cur = next;
        }
        this.setPos(cur.x, cur.y, cur.z);
    }

    public int getPrimaryColor() { return this.entityData.get(PRIMARY_COLOR); }
    public int getCoreColor() { return this.entityData.get(CORE_COLOR); }
    public float getAimYaw() { return this.entityData.get(AIM_YAW); }
    public float getAimPitch() { return this.entityData.get(AIM_PITCH); }
    public boolean isLaunched() { return this.entityData.get(LAUNCHED); }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 200.0 * 200.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        if (nbt.hasUUID("Owner")) ownerUuid = nbt.getUUID("Owner");
        damage = nbt.getFloat("Damage");
        delayTicks = nbt.getInt("Delay");
        obliterating = nbt.getBoolean("Oblit");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        if (ownerUuid != null) nbt.putUUID("Owner", ownerUuid);
        nbt.putFloat("Damage", damage);
        nbt.putInt("Delay", delayTicks);
        nbt.putBoolean("Oblit", obliterating);
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
