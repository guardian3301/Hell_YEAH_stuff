package com.example.hell_yeah_stuff.entity;

import net.minecraft.world.phys.Vec3;

public final class GrappleSwingPhysicsTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        check(GrappleSwingPhysics.pullFraction(0) == 0.0D, "Unenchanted rope must not shorten");
        check(GrappleSwingPhysics.pullFraction(1) == 0.175D, "Spring I: 17.5 percent");
        check(GrappleSwingPhysics.pullFraction(2) == 0.35D, "Spring II: 35 percent");
        Vec3 bottom = new Vec3(0, -10, 0);
        Vec3 pushed = GrappleSwingPhysics.velocity(bottom, Vec3.ZERO, new Vec3(1, 0, 0), 10);
        check(pushed.x > 0.011D && pushed.x < 0.012D, "WASD acceleration must be reduced threefold");
        Vec3 overdue = new Vec3(0, -12, 0);
        Vec3 catchUp = GrappleSwingPhysics.velocity(overdue, Vec3.ZERO, Vec3.ZERO, 10);
        check(catchUp.length() <= 0.050001D, "Attachment mismatch must not jerk the player toward the anchor");
        Vec3 catchUpPosition = overdue;
        for (int tick = 0; tick < 50; tick++) {
            catchUpPosition = catchUpPosition.add(GrappleSwingPhysics.velocity(
                    catchUpPosition, Vec3.ZERO, Vec3.ZERO, 10));
        }
        check(catchUpPosition.length() <= 10.000001D, "Excess rope length must recover gradually");
        Vec3 coast = GrappleSwingPhysics.velocity(bottom, new Vec3(0.3D, -0.08D, 0), Vec3.ZERO, 10);
        check(coast.x > 0.29D, "Tension must preserve tangential momentum");
        for (double speed : new double[] {0.5D, 0.79D, 0.81D, 1.59D, 1.61D, 2.0D}) {
            Vec3 dragged = new Vec3(speed * 0.91D, 0, 0);
            Vec3 released = GrappleSwingPhysics.velocity(bottom, dragged, Vec3.ZERO, 10);
            Vec3 driven = GrappleSwingPhysics.velocity(bottom, dragged, new Vec3(1, 0, 0), 10);
            double expectedCoast = speed * 0.995D;
            expectedCoast /= Math.sqrt(1.0D + expectedCoast * expectedCoast / 100.0D);
            check(Math.abs(released.x - expectedCoast) < 1.0E-9D,
                    "Inertia recovery must not switch off at speed " + speed);
            check(driven.x >= released.x, "Forward input must not reduce inertia at speed " + speed);
            check(driven.x <= speed + 0.012D, "Input must only add a small acceleration");
        }
        Vec3 fastDriven = GrappleSwingPhysics.velocity(bottom, new Vec3(1.82D, 0, 0),
                new Vec3(1, 0, 0), 10);
        check(Math.abs(fastDriven.x - 2.0D / Math.sqrt(1.04D)) < 1.0E-9D,
                "Input limit must stop acceleration without clamping existing momentum");
        check(bottom.add(coast).length() <= 10.000001D, "Predicted position must stay inside rope radius");
        Vec3 inward = GrappleSwingPhysics.velocity(bottom, new Vec3(0, 0.2D, 0), Vec3.ZERO, 10);
        check(inward.y > 0.19D, "Inward motion must survive");
        Vec3 side = new Vec3(6, -8, 0);
        Vec3 resting = GrappleSwingPhysics.velocity(side, Vec3.ZERO, Vec3.ZERO, 10);
        check(resting.x < 0 && resting.y < 0, "Resting player must move down the arc toward vertical");

        Vec3 position = side;
        Vec3 velocity = Vec3.ZERO;
        boolean crossedBottom = false;
        for (int tick = 0; tick < 3000; tick++) {
            velocity = new Vec3(velocity.x * 0.91D, (velocity.y - 0.08D) * 0.98D, velocity.z * 0.91D);
            velocity = GrappleSwingPhysics.velocity(position, velocity, Vec3.ZERO, 10);
            position = position.add(velocity);
            if (position.x < 0) crossedBottom = true;
            check(Double.isFinite(position.length()), "Simulation must remain finite");
            check(position.length() <= 10.000001D, "Rope must not stretch");
        }
        check(crossedBottom, "Released player must swing through the bottom");
        check(Math.abs(position.x) < 0.15D, "Idle player must settle below the anchor: " + position);
        System.out.println("Grapple swing checks passed");
    }
}