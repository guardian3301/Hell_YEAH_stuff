package com.example.hell_yeah_stuff.entity;

import net.minecraft.world.phys.Vec3;

public final class HookSurfacePhysicsTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        Vec3 top = new Vec3(0, 1, 0);
        Vec3 side = new Vec3(1, 0, 0);
        Vec3 diagonal = new Vec3(1, 0, 1).normalize();
        Vec3 turned = HookSurfacePhysics.turn(diagonal, top, side);
        check(Math.abs(turned.dot(side)) < 1.0E-9, "Corner motion must stay tangent to new face");
        check(turned.y < 0 && turned.z > 0, "Diagonal must wrap downward and retain sideways motion");
        check(Math.abs(turned.length() - 1) < 1.0E-9, "Corner must preserve direction length");
        Vec3 restored = HookSurfacePhysics.turn(turned, side, top);
        check(restored.distanceTo(diagonal) < 1.0E-9, "Reverse corner must restore diagonal");
        for (Vec3 normal : new Vec3[] {top, side, top.scale(-1), side.scale(-1), new Vec3(0, 0, 1)}) {
            Vec3 projected = HookSurfacePhysics.tangent(new Vec3(1, -2, 3), normal);
            check(Math.abs(projected.dot(normal)) < 1.0E-9, "Projection must stay on every plane");
        }
        check(HookSurfacePhysics.holdTicks(0) == 60, "Base attachment must last 3 seconds");
        check(HookSurfacePhysics.holdTicks(1) == 90, "Barbed I must add 1.5 seconds");
        check(HookSurfacePhysics.holdTicks(2) == 120, "Barbed II must add 3 seconds");
        check(HookSurfacePhysics.initialVelocity(diagonal, top, side, 2).length()
                > HookSurfacePhysics.initialVelocity(diagonal, top, side, 1).length(), "Legs must increase speed per level");
        check(HookSurfacePhysics.initialVelocity(Vec3.ZERO, side, top, 0).y == 0, "Looking up cannot lift from rest");
        check(HookSurfacePhysics.initialVelocity(top, side, side, 0).equals(top), "Keep the incoming vertical impulse");
        check(HookSurfacePhysics.approach(new Vec3(0, 0, 4), 0.45D).length() <= 0.450001D, "No entry snap");
        check(HookSurfacePhysics.velocity(Vec3.ZERO, top, Vec3.ZERO, 0).equals(Vec3.ZERO), "Floor supports gravity");
        check(HookSurfacePhysics.GAP == 0.3D, "Surface gap must be 0.3 blocks");
        check(HookSurfacePhysics.MAX_DISTANCE == 30, "Travel budget must be 30 blocks");
        check(HookSurfacePhysics.friction(10) < HookSurfacePhysics.friction(0), "Cotangent friction initially releases the fresh hook bite");
        check(HookSurfacePhysics.friction(20) > HookSurfacePhysics.friction(10), "Surface friction ramps up after the cotangent minimum");
        for (double distance = 0; distance <= 30; distance += 0.1D) {
            double friction = HookSurfacePhysics.friction(distance);
            check(friction >= 0 && friction < 1, "Cotangent-shaped friction must remain finite and never reverse motion");
        }
        Vec3 rising = new Vec3(0, 0.7D, 0);
        Vec3 wall = new Vec3(1, 0, 0);
        Vec3 initial = HookSurfacePhysics.velocity(rising, wall, Vec3.ZERO, 0);
        check(initial.y > 0 && initial.y < rising.y, "Upward momentum must survive and slow under gravity");
        for (int i = 0; i < 60; i++) rising = HookSurfacePhysics.velocity(rising, wall, Vec3.ZERO, 0);
        check(rising.y < 0, "Upward travel must eventually become downward sliding");
        Vec3 climbing = top.scale(0.5D);
        for (int i = 0; i < 40; i++) climbing = HookSurfacePhysics.velocity(climbing, wall, top, 2);
        check(climbing.y < 0, "Strong Legs and upward aim cannot sustain a climb");
        Vec3 falling = HookSurfacePhysics.velocity(Vec3.ZERO, wall, Vec3.ZERO, 0);
        check(Math.abs(falling.y + 0.02D) < 1.0E-9, "Slide gravity must be one quarter of standard gravity");
        System.out.println("Hook surface checks passed");
    }
}