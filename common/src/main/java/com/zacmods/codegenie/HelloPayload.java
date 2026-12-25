package com.zacmods.codegenie;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client on join: "this server has Code Genie", so the client can show its how-to toast. */
public final class HelloPayload implements CustomPacketPayload {
	public static final HelloPayload INSTANCE = new HelloPayload();
	public static final CustomPacketPayload.Type<HelloPayload> TYPE =
			new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(CodeGenie.MOD_ID, "hello"));
	public static final StreamCodec<ByteBuf, HelloPayload> CODEC = StreamCodec.unit(INSTANCE);

	private HelloPayload() {
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
