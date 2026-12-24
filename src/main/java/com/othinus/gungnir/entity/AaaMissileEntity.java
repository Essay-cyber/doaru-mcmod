package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * A.A.A. 要塞全弹发射——高速战术追踪导弹。
 * 无法伤害持有主神之枪的「完美魔神」。
 */
public class AaaMissileEntity extends Entity {

    private UUID ownerUuid;
    private int life = 0;

    public AaaMissileEntity(EntityType<? extends AaaMissileEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public AaaMissileEntity(World world, PlayerEntity owner, Vec3d startPos, Vec3d velocity) {
        this(GungnirMod.AAA_MISSILE_ENTITY, world);
        this.ownerUuid = owner.getUuid();
        this.setPosition(startPos.x, startPos.y, startPos.z);
        this.setVelocity(velocity);
    }

    @Override
    protected void initDataTracker(net.minecraft.entity.data.DataTracker.Builder builder) {}

    @Nullable
    private PlayerEntity getOwner() {
        return ownerUuid != null ? this.getWorld().getPlayerByUuid(ownerUuid) : null;
    }

    @Override
    public void tick() {
        super.tick();
        life++;

        Vec3d vel = this.getVelocity();
        if (this.getWorld().isClient()) {
            this.getWorld().addParticle(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
            this.getWorld().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY(), this.getZ(), 0, 0.02, 0);
            this.setPosition(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);
            return;
        }

        ServerWorld world = (ServerWorld) this.getWorld();
        PlayerEntity owner = getOwner();

        // 轻微自动追踪前方 24 格内最近的非魔神敌对/生物目标
        if (life > 3 && life % 2 == 0) {
            Box scan = this.getBoundingBox().expand(22.0);
            List<LivingEntity> candidates = world.getEntitiesByClass(LivingEntity.class, scan,
                    e -> e.isAlive() && e != owner && !GungnirProtection.hasGungnir(e));
            LivingEntity best = null;
            double bestDist = Double.MAX_VALUE;
            for (LivingEntity cand : candidates) {
                double d = cand.squaredDistanceTo(this);
                if (d < bestDist) {
                    bestDist = d;
                    best = cand;
                }
            }
            if (best != null) {
                Vec3d desired = best.getEyePos().subtract(this.getPos()).normalize().multiply(vel.length());
                vel = vel.lerp(desired, 0.28).normalize().multiply(3.4);
                this.setVelocity(vel);
            }
        }

        Vec3d start = this.getPos();
        Vec3d end = start.add(vel);
        BlockHitResult hit = world.raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));

        // 实体碰撞检测
        Box hitBox = new Box(start, end).expand(1.1);
        for (Entity e : world.getOtherEntities(this, hitBox)) {
            if (e != owner && !(e instanceof AaaMissileEntity) && !(e instanceof AaaBeamEntity) && !(e instanceof AaaDrillEntity)) {
                explode(world, owner, e.getPos());
                return;
            }
        }

        if (hit.getType() == HitResult.Type.BLOCK || life >= 90) {
            explode(world, owner, hit.getType() == HitResult.Type.BLOCK ? hit.getPos() : end);
            return;
        }

        this.setPosition(end.x, end.y, end.z);
    }

    private void explode(ServerWorld world, @Nullable PlayerEntity owner, Vec3d pos) {
        // 对半径 5 格内非魔神实体造成高额爆炸伤害
        Box blast = new Box(pos.x - 5, pos.y - 5, pos.z - 5, pos.x + 5, pos.y + 5, pos.z + 5);
        for (Entity e : world.getOtherEntities(this, blast)) {
            if (e == owner || GungnirProtection.isProtectedEntity(e)) continue;
            if (e instanceof LivingEntity living) {
                try {
                    HalfMagicGodHelper.beginAaaPiercingDamage();
                    living.damage(world, owner != null ? world.getDamageSources().playerAttack(owner) : world.getDamageSources().explosion(this, owner), 65.0f);
                } finally {
                    HalfMagicGodHelper.endAaaPiercingDamage();
                }
            }
        }
        world.createExplosion(owner != null ? owner : this, pos.x, pos.y, pos.z, 3.2f, World.ExplosionSourceType.TNT);
        world.spawnParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, 4, 1.2, 1.2, 1.2, 0.0);
        this.discard();
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        if (nbt.containsUuid("Owner")) this.ownerUuid = nbt.getUuid("Owner");
        this.life = nbt.getInt("Life");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        if (this.ownerUuid != null) nbt.putUuid("Owner", this.ownerUuid);
        nbt.putInt("Life", this.life);
    }

    @Override
    public boolean damage(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.damage.DamageSource source, float amount) {
        return false;
    }
}