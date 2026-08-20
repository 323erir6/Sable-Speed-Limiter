package ua.ivan.sablespeedlimiter;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class SpeedLimiterConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue MAX_LINEAR_SPEED;
    public static final ModConfigSpec.BooleanValue SMOOTH_ACCELERATION_LIMIT;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Sable physical construction speed limiter settings.")
                .push("speedLimiter");

        MAX_LINEAR_SPEED = builder
                .comment("Maximum linear speed in metres per second. 50 m/s equals 180 km/h.")
                .defineInRange("maxLinearSpeed", 50.0, 1.0, 1000.0);

        SMOOTH_ACCELERATION_LIMIT = builder
                .comment("If true, positive acceleration is smoothly reduced during the last 20% before the speed limit. "
                        + "If false, acceleration stays unchanged until velocity is clamped sharply at the limit.")
                .define("smoothAccelerationLimit", true);

        builder.pop();
        SPEC = builder.build();
    }

    private SpeedLimiterConfig() {
    }
}
