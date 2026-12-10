package com.example.hell_yeah_stuff.entity;

import net.minecraft.world.phys.Vec3;

/** Stateless rope solver; velocity includes Minecraft's gravity and air drag. */
public final class GrappleSwingPhysics {
    private static final double INPUT_FORCE = 0.035D / 3.0D;
    private static final double INPUT_SPEED = 1.3D;
    private static final double MAX_ROPE_CORRECTION = 0.05D;
    private static final double REST_SPEED = 0.06D;

    public static double pullFraction(int level) {
        return Math.max(0, Math.min(2, level)) * 0.175D;
    }

    public static Vec3 velocity(Vec3 offset, Vec3 velocity, Vec3 input, double ropeLength) {
        double distance = offset.length();
        if (distance < 1.0E-6D) return velocity;
        Vec3 outward = offset.scale(1.0D / distance);
        boolean active = input.lengthSqr() > 1.0E-4D;
        boolean taut = distance >= ropeLength - 0.1D;
        Vec3 tangent = velocity.subtract(outward.scale(velocity.dot(outward)));

        if (taut) {
            if (active || tangent.lengthSqr() > REST_SPEED * REST_SPEED) {
                // Undo vanilla horizontal air drag before projecting onto the arc.
                // Momentum recovery is independent of the input acceleration limit.
                Vec3 restored = new Vec3(velocity.x / 0.91D, velocity.y, velocity.z / 0.91D);
                Vec3 restoredTangent = restored.subtract(outward.scale(restored.dot(outward)));
                velocity = outward.scale(velocity.dot(outward))
                        .add(restoredTangent.scale(active ? 1.0D : 0.995D));
            } else {
                // Only resting players are damped and gently guided below the anchor.
                Vec3 down = new Vec3(0.0D, -1.0D, 0.0D);
                Vec3 centering = down.subtract(outward.scale(down.dot(outward))).scale(0.02D);
                velocity = outward.scale(velocity.dot(outward)).add(tangent.scale(0.85D)).add(centering);
            }
        }
        if (active) {
            Vec3 push = input.normalize().scale(INPUT_FORCE);
            push = push.subtract(outward.scale(push.dot(outward)));
            Vec3 momentum = velocity.subtract(outward.scale(velocity.dot(outward)));
            // Fade only acceleration along existing motion; never clamp existing momentum.
            // Opposite input still lets the player brake deliberately.
            if (momentum.dot(push) > 0.0D) {
                push = push.scale(Math.max(0.0D, 1.0D - momentum.length() / INPUT_SPEED));
            }
            velocity = velocity.add(push);
        }

        // A stale anchor snapshot or moving anchor must not retract excess length in one tick.
        double constraintLength = Math.max(ropeLength, distance - MAX_ROPE_CORRECTION);
        if (offset.add(velocity).lengthSqr() > constraintLength * constraintLength) {
            // Remove only outward motion. Inward pull and tangential momentum survive.
            double radial = velocity.dot(outward);
            if (radial > 0.0D) velocity = velocity.subtract(outward.scale(radial));
            // Geometric radius correction, without a spring force or a position teleport.
            Vec3 next = offset.add(velocity);
            if (next.lengthSqr() > constraintLength * constraintLength) {
                velocity = next.normalize().scale(constraintLength).subtract(offset);
            }
        }
        return velocity;
    }

    private GrappleSwingPhysics() {}
}