package com.zacmods.codegenie.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import com.zacmods.codegenie.client.BigHeads;

/** DK Mode for clothing drawn over a creature with a model of its own (sheep wool, strays, drowned...). */
@Mixin(RenderLayer.class)
abstract class RenderLayerMixin {
	@Inject(method = "coloredCutoutModelCopyLayerRender",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V", shift = At.Shift.AFTER),
			require = 0)
	private static void codegenie$bigHead(EntityModel<?> parent, EntityModel<?> layer, ResourceLocation texture, PoseStack poseStack, MultiBufferSource buffers, int light,
			LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, float partialTick, int color, CallbackInfo ci) {
		BigHeads.apply(layer);
	}
}
