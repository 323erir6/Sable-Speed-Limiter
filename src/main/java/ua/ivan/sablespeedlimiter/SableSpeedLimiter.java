package ua.ivan.sablespeedlimiter;

import dev.ryanhcode.sable.platform.SableEventPlatform;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@Mod(SableSpeedLimiter.MOD_ID)
public final class SableSpeedLimiter {
    public static final String MOD_ID = "sable_speed_limiter";

    public SableSpeedLimiter(IEventBus ignoredModBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, SpeedLimiterConfig.SPEC,
                "sable-speed-limiter-server.toml");

        SableEventPlatform.INSTANCE.onPhysicsTick(SpeedLimiterHandler::beforePhysicsStep);
        SableEventPlatform.INSTANCE.onPostPhysicsTick(SpeedLimiterHandler::afterPhysicsStep);
        NeoForge.EVENT_BUS.addListener(SableSpeedLimiter::onServerStopped);
    }

    private static void onServerStopped(ServerStoppedEvent ignoredEvent) {
        SpeedLimiterHandler.clearSnapshots();
    }
}
