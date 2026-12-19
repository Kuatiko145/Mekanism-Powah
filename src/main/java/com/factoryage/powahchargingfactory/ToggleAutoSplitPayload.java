package com.factoryage.powahchargingfactory;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client -> server request to toggle a multi-line charging factory's auto-split state. */
public record ToggleAutoSplitPayload(BlockPos pos) implements CustomPacketPayload {

    public static final Type<ToggleAutoSplitPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(ModRegistry.MODID, "toggle_auto_split"));

    public static final StreamCodec<ByteBuf, ToggleAutoSplitPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ToggleAutoSplitPayload::pos, ToggleAutoSplitPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
