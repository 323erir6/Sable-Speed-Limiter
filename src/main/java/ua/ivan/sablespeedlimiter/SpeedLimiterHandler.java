package ua.ivan.sablespeedlimiter;

import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import org.joml.Vector3d;

import java.util.IdentityHashMap;
import java.util.Map;

/** Applies a server-authoritative linear speed limit after every Sable physics substep. */
public final class SpeedLimiterHandler {
    private static final double SMOOTH_ZONE_START = 0.8;
    private static final double EPSILON = 1.0E-9;
    private static final Vector3d ZERO_ANGULAR_CHANGE = new Vector3d();

    private static final Map<SubLevelPhysicsSystem, Map<ServerSubLevel, Vector3d>> PREVIOUS_VELOCITIES =
            new IdentityHashMap<>();

    private SpeedLimiterHandler() {
    }

    public static void clearSnapshots() {
        PREVIOUS_VELOCITIES.clear();
    }

    public static void beforePhysicsStep(SubLevelPhysicsSystem physicsSystem, double ignoredTimeStep) {
        ServerSubLevelContainer container = container(physicsSystem);
        if (container == null) return;

        Map<ServerSubLevel, Vector3d> previous = PREVIOUS_VELOCITIES.computeIfAbsent(
                physicsSystem, ignored -> new IdentityHashMap<>());
        previous.keySet().removeIf(ServerSubLevel::isRemoved);

        for (ServerSubLevel subLevel : container.getAllSubLevels()) {
            if (subLevel.isRemoved()) continue;
            RigidBodyHandle handle = physicsSystem.getPhysicsHandle(subLevel);
            handle.getLinearVelocity(previous.computeIfAbsent(subLevel, ignored -> new Vector3d()));
        }
    }

    public static void afterPhysicsStep(SubLevelPhysicsSystem physicsSystem, double ignoredTimeStep) {
        ServerSubLevelContainer container = container(physicsSystem);
        if (container == null) return;

        Map<ServerSubLevel, Vector3d> previous = PREVIOUS_VELOCITIES.get(physicsSystem);
        double maximumSpeed = SpeedLimiterConfig.MAX_LINEAR_SPEED.get();
        boolean smooth = SpeedLimiterConfig.SMOOTH_ACCELERATION_LIMIT.get();
        Vector3d current = new Vector3d();
        Vector3d correction = new Vector3d();

        for (ServerSubLevel subLevel : container.getAllSubLevels()) {
            if (subLevel.isRemoved()) continue;

            RigidBodyHandle handle = physicsSystem.getPhysicsHandle(subLevel);
            handle.getLinearVelocity(current);
            double currentSpeed = current.length();
            if (!Double.isFinite(currentSpeed) || currentSpeed <= EPSILON) continue;

            double targetSpeed = Math.min(currentSpeed, maximumSpeed);
            Vector3d oldVelocity = previous == null ? null : previous.get(subLevel);

            if (smooth && oldVelocity != null) {
                double oldSpeed = oldVelocity.length();
                if (Double.isFinite(oldSpeed) && currentSpeed > oldSpeed + EPSILON) {
                    double smoothStart = maximumSpeed * SMOOTH_ZONE_START;
                    if (oldSpeed >= smoothStart) {
                        double progress = Math.clamp(
                                (oldSpeed - smoothStart) / (maximumSpeed - smoothStart), 0.0, 1.0);
                        double smoothStep = progress * progress * (3.0 - 2.0 * progress);
                        double retainedAcceleration = 1.0 - smoothStep;
                        double softenedSpeed = oldSpeed
                                + (currentSpeed - oldSpeed) * retainedAcceleration;
                        targetSpeed = Math.min(targetSpeed, softenedSpeed);
                    }
                }
            }

            if (targetSpeed >= currentSpeed - EPSILON) continue;

            correction.set(current)
                    .mul(targetSpeed / currentSpeed)
                    .sub(current);
            handle.addLinearAndAngularVelocity(correction, ZERO_ANGULAR_CHANGE);
        }
    }

    private static ServerSubLevelContainer container(SubLevelPhysicsSystem physicsSystem) {
        SubLevelContainer container = SubLevelContainer.getContainer(physicsSystem.getLevel());
        return container instanceof ServerSubLevelContainer serverContainer ? serverContainer : null;
    }
}
