package com.example.hell_yeah_stuff.entity;

import net.minecraft.world.phys.Vec3;

public final class HookSurfacePhysics {
    public static final double GAP = 0.3D;
    public static final double MAX_DISTANCE = 30.0D;
    private HookSurfacePhysics() {}

    public static Vec3 tangent(Vec3 direction, Vec3 normal) {
        return direction.subtract(normal.scale(direction.dot(normal)));
    }

    public static Vec3 turn(Vec3 direction, Vec3 oldNormal, Vec3 newNormal) {
        Vec3 axis = oldNormal.cross(newNormal);
        if (axis.lengthSqr() < 1.0E-8D) return tangent(direction, newNormal).normalize();
        axis = axis.normalize();
        double cosine = oldNormal.dot(newNormal);
        double sine = oldNormal.cross(newNormal).length();
        return direction.scale(cosine).add(axis.cross(direction).scale(sine))
                .add(axis.scale(axis.dot(direction) * (1 - cosine))).normalize();
    }

    public static int holdTicks(int barbedLevel) { return 60 + 30 * Math.clamp(barbedLevel, 0, 2); }
    public static Vec3 initialVelocity(Vec3 momentum, Vec3 normal, Vec3 look, int legs) {
        Vec3 along = tangent(momentum, normal);
        if (along.lengthSqr() < 0.01D) {
            // Aiming up a wall cannot create upward momentum from rest.
            along = tangent(look, normal).multiply(1, 0, 1).normalize().scale(0.15D);
        }
        return along.scale(1.0D + 0.12D * Math.clamp(legs, 0, 2));
    }

    public static Vec3 velocity(Vec3 previous, Vec3 normal, Vec3 steering, int legs) {
        Vec3 gravity = tangent(new Vec3(0, -0.02D, 0), normal);
        Vec3 input = tangent(steering, normal).multiply(1, 0, 1).scale(0.004D + 0.002D * Math.clamp(legs, 0, 2));
        Vec3 accelerated = tangent(previous, normal).scale(0.995D).add(gravity).add(input);
        return accelerated.scale(1.0D - friction(previous.horizontalDistance()));
    }

    /** Bounded cotangent-shaped friction; unlike raw cot(x), this has no asymptotes or sign reversals. */
    public static double friction(double distance) {
        double progress = Math.clamp(0.12D + 0.12D * Math.max(0, distance), 0.12D, 1.35D);
        return Math.clamp(0.12D + 0.035D / Math.tan(progress), 0.08D, 0.42D);
    }

    public static Vec3 approach(Vec3 delta, double maxStep) {
        double length = delta.length();
        return length <= maxStep ? delta : delta.scale(maxStep / length);
    }
}