package com.example.hell_yeah_stuff.entity;

import com.example.hell_yeah_stuff.registry.ModEnchantments;
import com.example.hell_yeah_stuff.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.ItemAbilities;
import java.util.UUID;

/** Only an embedded or returning hook owns the stack. A slide is a transient marker. */
public class AcquelebristicHookEntity extends Entity {
    private static final int ATTACHED = 0, SLIDING = 1, RETURNING = 2;
    private static final EntityDataAccessor<ItemStack> STACK = SynchedEntityData.defineId(AcquelebristicHookEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(AcquelebristicHookEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(AcquelebristicHookEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(AcquelebristicHookEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Direction> FACE = SynchedEntityData.defineId(AcquelebristicHookEntity.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Boolean> OFFHAND = SynchedEntityData.defineId(AcquelebristicHookEntity.class, EntityDataSerializers.BOOLEAN);
    private boolean clientStarted, clientFinished;
    private Vec3 slideVelocity = Vec3.ZERO;
    private UUID ownerId, targetId;
    private Vec3 targetLocalPoint;
    private int age;
    private Vec3 lastCenter;
    private Vec3 normal;
    private ItemStack heldHook;
    private double distance;
    private BlockPos lastBlock;

    public AcquelebristicHookEntity(EntityType<? extends AcquelebristicHookEntity> type, Level level) { super(type, level); }
    public AcquelebristicHookEntity(Level level, LivingEntity owner, ItemStack stack) {
        this(ModEntities.ACQUELEBRISTIC_HOOK.get(), level);
        ownerId = owner.getUUID();
        entityData.set(OWNER, owner.getId());
        entityData.set(STACK, stack);
        setPos(owner.position());
    }
    public ItemStack stack() { return entityData.get(STACK); }
    public boolean isSliding() { return entityData.get(MODE) == SLIDING && !clientFinished; }
    public boolean isAttached() { return entityData.get(MODE) == ATTACHED; }
    public boolean isReturning() { return entityData.get(MODE) == RETURNING; }
    public Entity owner() { return level().getEntity(entityData.get(OWNER)); }
    public Entity target() { return level().getEntity(entityData.get(TARGET)); }
    public InteractionHand slideHand() { return entityData.get(OFFHAND) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND; }
    @Override public boolean shouldBeSaved() { return !isSliding() && super.shouldBeSaved(); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STACK, ItemStack.EMPTY);
        builder.define(MODE, ATTACHED); builder.define(OWNER, -1); builder.define(TARGET, -1);
        builder.define(FACE, Direction.UP); builder.define(OFFHAND, false);
    }
    public void attach(LivingEntity target) {
        targetId = target.getUUID();
        entityData.set(TARGET, target.getId());
        targetLocalPoint = target.position().subtract(position());
        follow(target);
    }
    public static boolean canSlide(Player player) {
        return player.isShiftKeyDown() && player.isAlive() && !player.isPassenger() && !player.isSpectator()
                && !player.getAbilities().flying && !player.isFallFlying() && !player.isSwimming();
    }

    public static void trySlide(ServerPlayer player, InteractionHand hand) {
        ServerLevel level = player.serverLevel();
        if (!level.getEntitiesOfClass(AcquelebristicHookEntity.class, player.getBoundingBox().inflate(8),
                h -> h.isSliding() && h.owner() == player).isEmpty()) return;
        Vec3 center = player.getBoundingBox().getCenter();
        BlockHitResult nearest = null;
        for (Direction face : Direction.Plane.HORIZONTAL) {
            BlockHitResult hit = contact(player, center, Vec3.atLowerCornerOf(face.getNormal()));
            if (hit != null && (nearest == null || center.distanceToSqr(hit.getLocation())
                    < center.distanceToSqr(nearest.getLocation()))) nearest = hit;
        }
        if (nearest == null) return;
        ItemStack held = player.getItemInHand(hand);
        held.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        if (held.isEmpty()) return;
        var hook = new AcquelebristicHookEntity(level, player, held.copy());
        hook.heldHook = held;
        hook.entityData.set(MODE, SLIDING);
        hook.entityData.set(OFFHAND, hand == InteractionHand.OFF_HAND);
        hook.entityData.set(FACE, nearest.getDirection());
        hook.normal = Vec3.atLowerCornerOf(nearest.getDirection().getNormal());
        hook.lastCenter = center;
        hook.setPos(center);
        level.addFreshEntity(hook);
    }
    private void follow(LivingEntity target) {
        // Preserve the point where the item hit, rather than re-anchoring it to a guessed
        // body coordinate. Rotate its target-local horizontal offset with the target.
        if (targetLocalPoint == null) targetLocalPoint = new Vec3(0, -target.getBbHeight() * 0.4D, target.getBbWidth() * 0.45D);
        double angle = Math.toRadians(target.yBodyRot - target.yBodyRotO);
        Vec3 offset = targetLocalPoint.yRot((float) angle);
        setPos(target.position().add(offset));
        setYRot(target.yBodyRot);
    }
    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        Entity owner = ownerId == null ? null : server.getEntity(ownerId);
        if (owner != null) entityData.set(OWNER, owner.getId());
        age++;
        if (isAttached()) {
            Entity target = targetId == null ? null : server.getEntity(targetId);
            if (target instanceof LivingEntity living && living.isAlive()) {
                follow(living);
                entityData.set(TARGET, living.getId());
                if (age % 20 == 0) living.hurt(owner instanceof LivingEntity attacker
                        ? damageSources().mobAttack(attacker) : damageSources().generic(),
                        2.5F + 0.5F * ModEnchantments.level(stack(), Enchantments.SHARPNESS));
                if (!living.isAlive()) targetId = null;
            } else {
                if (target != null) targetId = null;
                entityData.set(TARGET, -1);
            }
            if (age >= HookSurfacePhysics.holdTicks(ModEnchantments.level(stack(), ModEnchantments.BARBED_STEEL))) release(owner);
        } else if (isSliding()) {
            if (!(owner instanceof ServerPlayer player) || !canSlide(player) || age > 1200
                    || player.getItemInHand(slideHand()) != heldHook || heldHook.isEmpty()) { discard(); return; }
            trackSlide(player);
        } else {
            if (owner == null || !owner.isAlive() || owner.isSpectator()) { drop(); return; }
            int loyalty = ModEnchantments.level(stack(), Enchantments.LOYALTY);
            Vec3 delta = owner.getEyePosition().subtract(position());
            if (delta.length() < 1.0D) {
                if (owner instanceof Player player && player.getInventory().add(stack())) { discard(); return; }
                drop(); return;
            }
            setPos(getX(), getY() + delta.y * 0.015D * loyalty, getZ());
            setDeltaMovement(getDeltaMovement().scale(0.95D).add(delta.normalize().scale(0.05D * loyalty)));
            setPos(position().add(getDeltaMovement()));
        }
    }
    private static double radius(Player player, Vec3 faceNormal) {
        return (faceNormal.y == 0 ? player.getBbWidth() : player.getBbHeight()) * 0.5D;
    }

    // Check the path received via vanilla movement packets. Never push the player back to the marker.
    private void trackSlide(ServerPlayer player) {
        Vec3 center = player.getBoundingBox().getCenter();
        if (center.distanceToSqr(lastCenter) > 64 || center.y > lastCenter.y + 0.001D) {
            discard();
            return;
        }
        setPos(center);
        Vec3 displacement = center.subtract(lastCenter);
        double travel = HookSurfacePhysics.tangent(displacement, normal).length();
        int steps = Math.max(1, (int) Math.ceil(displacement.length() / 0.125D));
        for (int i = 0; i <= steps; i++) {
            if (i != 0) distance += travel / steps;
            if (distance > HookSurfacePhysics.MAX_DISTANCE) { discard(); return; }
            Vec3 sample = lastCenter.lerp(center, (double) i / steps);
            BlockHitResult hit = surface(player, sample, normal, displacement);
            if (hit == null) { discard(); return; }
            normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
            if (travel > 1.0E-5D) convert(player, hit);
        }
        lastCenter = center;
        player.fallDistance = 0;
    }

    private static BlockHitResult contact(Player player, Vec3 center, Vec3 faceNormal) {
        double reach = radius(player, faceNormal) + HookSurfacePhysics.GAP + 0.15D;
        BlockHitResult hit = player.level().clip(new ClipContext(center, center.subtract(faceNormal.scale(reach)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK && !hit.isInside()
                && Vec3.atLowerCornerOf(hit.getDirection().getNormal()).equals(faceNormal)
                ? hit : null;
    }

    public void tickClientSlide(Player player) {
        if (!isSliding() || !level().isClientSide) return;
        if (!player.isAlive() || player.isPassenger() || player.isSpectator()
                || !player.getItemInHand(slideHand()).is(stack().getItem())) {
            stopSlide();
            return;
        }
        int legs = Math.clamp(ModEnchantments.level(stack(), ModEnchantments.STRONG_LEGS), 0, 2);
        if (!clientStarted) {
            clientStarted = true;
            normal = Vec3.atLowerCornerOf(entityData.get(FACE).getNormal());
            clientPoint = anchorPoint().add(normal.scale(HookSurfacePhysics.GAP));
            slideVelocity = HookSurfacePhysics.initialVelocity(player.getDeltaMovement(), normal, player.getLookAngle(), legs);
        }
        if (player.isShiftKeyDown()) { finishSlide(player, legs); return; }
        Vec3 center = player.getBoundingBox().getCenter();
        Vec3 correction = clientPoint.add(normal.scale(radius(player, normal))).subtract(center);
        if (correction.lengthSqr() > 64) { stopSlide(); return; }
        if (correction.lengthSqr() > 0.45D * 0.45D) {
            // Approach the point gradually. Do not advance the contact through unloaded/obstructed space.
            if (++missedContacts > 20) { stopSlide(); return; }
            player.setDeltaMovement(HookSurfacePhysics.approach(correction, 0.45D));
            return;
        }
        missedContacts = 0;
        if (distance >= HookSurfacePhysics.MAX_DISTANCE - 0.001D) { finishSlide(player, legs); return; }
        slideVelocity = HookSurfacePhysics.velocity(slideVelocity, normal, player.getLookAngle(), legs);
        direction = slideVelocity.normalize();
        // Small substeps allow diagonal movement and transitions around voxel corners.
        double travel = Math.min(slideVelocity.length(), HookSurfacePhysics.MAX_DISTANCE - distance);
        int steps = Math.max(1, (int) Math.ceil(travel / 0.08D));
        double step = travel / steps;
        for (int i = 0; i < steps; i++) {
            Vec3 next = clientPoint.add(direction.scale(step));
            BlockHitResult hit = cast(clientPoint, next.add(direction.scale(0.31D)));
            if (hit.getType() == HitResult.Type.MISS) hit = cast(next, next.subtract(normal.scale(0.65D)));
            if (hit.getType() == HitResult.Type.MISS) {
                // Look back beneath the previous face to wrap onto a convex edge.
                hit = cast(next.subtract(normal.scale(0.65D)), clientPoint.subtract(normal.scale(0.65D)));
            }
            if (hit.getType() == HitResult.Type.MISS) { finishSlide(player, legs); return; }
            Vec3 newNormal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
            if (normal.dot(newNormal) < 0.99D) {
                direction = HookSurfacePhysics.turn(direction, normal, newNormal);
                slideVelocity = direction.scale(slideVelocity.length());
            }
            normal = newNormal;
            if (entityData.get(FACE) != hit.getDirection()) entityData.set(FACE, hit.getDirection());
            Vec3 adjusted = hit.getLocation().add(normal.scale(HookSurfacePhysics.GAP));
            double travelled = clientPoint.distanceTo(adjusted);
            if (distance + travelled > HookSurfacePhysics.MAX_DISTANCE) {
                clientPoint = clientPoint.add(HookSurfacePhysics.approach(adjusted.subtract(clientPoint), HookSurfacePhysics.MAX_DISTANCE - distance));
                distance = HookSurfacePhysics.MAX_DISTANCE;
                break;
            }
            distance += travelled;
            clientPoint = adjusted;
            if (!hit.getBlockPos().equals(lastBlock)) {
                lastBlock = hit.getBlockPos();
                slideVelocity = slideVelocity.scale(1.0D - HookSurfacePhysics.friction(distance));
            }
        }
        // Keep the player's collision box 0.3 blocks clear of the contacted face.
        Vec3 movement = clientPoint.add(normal.scale(radius(player, normal))).subtract(center);
        if (!level().noCollision(player, player.getBoundingBox().move(movement))) {
            finishSlide(player, legs); return;
        }
        // Vanilla moves before applying gravity. The next tick starts from our own tangential velocity.
        player.setDeltaMovement(HookSurfacePhysics.approach(movement, travel + 0.45D));
        player.fallDistance = 0;
    }
    private void convert(ServerPlayer player, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        if (pos.equals(lastBlock)) return;
        lastBlock = pos;
        if (!level().mayInteract(player, pos) || !player.mayBuild()) return;
        BlockState state = level().getBlockState(pos);
        if (state.hasBlockEntity() || state.getDestroySpeed(level(), pos) < 0) return;
        BlockState replacement = state.getToolModifiedState(new UseOnContext(player, slideHand(), hit),
                ItemAbilities.AXE_STRIP, false);
        if (replacement == null) {
            if (state.is(Blocks.STONE)) replacement = Blocks.COBBLESTONE.defaultBlockState();
            else if (state.is(Blocks.DEEPSLATE)) replacement = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
            else if (state.is(Blocks.STONE_BRICKS)) replacement = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
            else if (state.is(Blocks.DEEPSLATE_BRICKS)) replacement = Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
            else if (state.is(Blocks.DEEPSLATE_TILES)) replacement = Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
            else if (state.is(Blocks.NETHER_BRICKS)) replacement = Blocks.CRACKED_NETHER_BRICKS.defaultBlockState();
            else if (state.is(Blocks.POLISHED_BLACKSTONE_BRICKS)) replacement = Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        }
        if (replacement != null) level().setBlock(pos, replacement, 3);
    }
    private void finishSlide(Player player, int legs) {
        player.setDeltaMovement(slideVelocity);
        if (legs > 0) {
            player.setDeltaMovement(slideVelocity.add(normal.scale(0.5D + legs * 0.15D)));
            player.fallDistance = 0;
        }
        stopSlide();
    }
    private void stopSlide() {
        clientFinished = true;
        // The sliding entity is a transient marker only. The real hook never leaves the hand.
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.example.hell_yeah_stuff.network.HookSlideStopPayload(getId()));
    }
    private void release(Entity owner) {
        if (ModEnchantments.level(stack(), Enchantments.LOYALTY) > 0 && owner != null && owner.isAlive() && !owner.isSpectator()) {
            entityData.set(MODE, RETURNING);
            entityData.set(TARGET, -1);
            playSound(net.minecraft.sounds.SoundEvents.TRIDENT_RETURN, 1.0F, 1.0F);
            setDeltaMovement(Vec3.ZERO);
        } else drop();
    }
    private void drop() { if (!stack().isEmpty()) spawnAtLocation(stack()); discard(); }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("Stack", stack().save(registryAccess()));
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        if (targetId != null) tag.putUUID("Target", targetId);
        tag.putInt("Mode", entityData.get(MODE)); tag.putInt("Age", age);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(STACK, ItemStack.parseOptional(registryAccess(), tag.getCompound("Stack")));
        ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        targetId = tag.hasUUID("Target") ? tag.getUUID("Target") : null;
        age = tag.getInt("Age");
        entityData.set(MODE, tag.getInt("Mode"));
        // Legacy slide saves contain a snapshot of an item already in the player's hand.
        if (isSliding()) age = 1201;
    }
}