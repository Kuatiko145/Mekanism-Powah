package com.factoryage.powahchargingfactory;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Registers the only custom packet: toggling auto-split from the charging GUI. */
@EventBusSubscriber(modid = ModRegistry.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetwork {

    private ModNetwork() {
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ToggleAutoSplitPayload.TYPE, ToggleAutoSplitPayload.STREAM_CODEC,
                ModNetwork::onToggleAutoSplit);
    }

    private static void onToggleAutoSplit(ToggleAutoSplitPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.level().getBlockEntity(payload.pos()) instanceof ChargingFactoryTile tile
                    && tile.getKind() == ChargingMachineKind.CHARGING
                    && tile.getChargeLineCount() > 1) {
                tile.toggleAutoSplit();
            }
        });
    }
}
