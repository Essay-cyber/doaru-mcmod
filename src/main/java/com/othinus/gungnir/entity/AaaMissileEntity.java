package com.othinus.gungnir.entity;
import net.minecraft.network.syncher.SynchedEntityData;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.util.GungnirProtection;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A.A.A. 要塞全弹发射——高速战术追踪导弹。
 * 无法伤害持有主神之枪的「完美魔神」。
 */
public class AaaMissileEntity extends Entity {

    private UUID ownerUuid;
    private int life = 0;

    public AaaMissileEntity(EntityType<? extends AaaMissileEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public AaaMissileEntity(Level world, Player owner, Vec3 startPos, Vec3 velocity) {
        this(GungnirMod.AAA_MISSILE_ENTITY, world);
        this.ownerUuid = owner.getUUID();
        this.setPos(startPos.x, startPos.y, startPos.z);
        this.setDeltaMovement(velocity);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Nullable
    private Player getOwner() {
        return ownerUuid != null ? this.level().getPlayerByUUID(ownerUuid) : null;
    }

    @Override
    public void tick() {
        super.tick();
        life++;

        Vec3 vel = this.getDeltaMovement();
        if (this.level().isClientSide()) {
            this.level().addParticle(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
            this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY(), this.getZ(), 0, 0.02, 0);
            this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);
            return;
        }

        ServerLevel world = (ServerLevel) this.level();
        Player owner = getOwner();

        // 轻微自动追踪前方 24 格内最近的非魔神敌对/生物目标
        if (life > 3 && life % 2 == 0) {
            AABB scan = this.getBoundingBox().inflate(22.0);
            List<LivingEntity> candidates = world.getEntitiesOfClass(LivingEntity.class, scan,
                    e -> e.isAlive() && e != owner && !GungnirProtection.hasGungnir(e));
            LivingEntity best = null;
            double bestDist = Double.MAX_VALUE;
            for (LivingEntity cand : candidates) {
                double d = cand.distanceToSqr(this);
                if (d < bestDist) {
                    bestDist = d;
                    best = cand;
                }
            }
            if (best != null) {
                Vec3 desired = best.getEyePosition().subtract(this.position()).normalize().scale(vel.length());
                vel = vel.lerp(desired, 0.28).normalize().scale(3.4);
                this.setDeltaMovement(vel);
            }
        }

        Vec3 start = this.position();
        Vec3 end = start.add(vel);
        BlockHitResult hit = world.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));

        // 实体碰撞检测
        AABB hitBox = new AABB(start, end).inflate(1.1);
        for (Entity e : world.getEntities(this, hitBox)) {
            if (e != owner && !(e instanceof AaaMissileEntity) && !(e instanceof AaaBeamEntity) && !(e instanceof AaaDrillEntity)) {
                explode(world, owner, e.position());
                return;
            }
        }

        if (hit.getType() == HitResult.Type.BLOCK || life >= 90) {
            explode(world, owner, hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : end);
            return;
        }

        this.setPos(end.x, end.y, end.z);
    }

    private void explode(ServerLevel world, @Nullable Player owner, Vec3 pos) {
        // 对半径 5 格内非魔神实体造成高额爆炸伤害
        AABB blast = new AABB(pos.x - 5, pos.y - 5, pos.z - 5, pos.x + 5, pos.y + 5, pos.z + 5);
        for (Entity e : world.getEntities(this, blast)) {
            if (e == owner || GungnirProtection.isProtectedEntity(e)) continue;
            if (e instanceof LivingEntity living) {
                try {
                    HalfMagicGodHelper.beginAaaPiercingDamage();
                    living.hurtServer(world, owner != null ? world.damageSources().playerAttack(owner) : world.damageSources().explosion(this, owner), 65.0f);
                } finally {
                    HalfMagicGodHelper.endAaaPiercingDamage();
                }
            }
        }
        world.explode(owner != null ? owner : this, pos.x, pos.y, pos.z, 3.2f, Level.ExplosionInteraction.TNT);
        world.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, 4, 1.2, 1.2, 1.2, 0.0);
        this.discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        if (nbt.hasUUID("Owner")) this.ownerUuid = nbt.getUUID("Owner");
        this.life = nbt.getInt("Life");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        if (this.ownerUuid != null) nbt.putUUID("Owner", this.ownerUuid);
        nbt.putInt("Life", this.life);
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
