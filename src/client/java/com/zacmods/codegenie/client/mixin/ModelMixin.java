package com.zacmods.codegenie.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.Model;

import com.zacmods.codegenie.client.BigHeads;

/**
 * DK Mode for every creature with a "head" part (villagers, cows, creepers...). Model#setupAnim resets
 * the pose (since 1.21.9 it's here, not in EntityModel); scaling right after it lets the subclass
 * animate a big head. {@code require = 0}: if this method isn't there, only humanoids get big heads.
 */
@Mixin(Model.class)
abstract class ModelMixin {
	@Inject(method = "setupAnim(Ljava/lang/Object;)V", at = @At("TAIL"), require = 0)
	private void codegenie$bigHead(Object state, CallbackInfo ci) {
		BigHeads.apply((Model<?>) (Object) this);
	}
}
