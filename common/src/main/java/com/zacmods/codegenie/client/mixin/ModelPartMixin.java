package com.zacmods.codegenie.client.mixin;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.geom.ModelPart;

import com.zacmods.codegenie.client.HeadPart;

/** Part names are only known to the parent part, so each parent marks its "head" when the model is built. */
@Mixin(ModelPart.class)
abstract class ModelPartMixin implements HeadPart {
	/** In this Minecraft version these sit next to the head instead of inside it, at the same point. */
	@Unique
	private static final Set<String> CODEGENIE$WITH_HEAD = Set.of("hat", "beak", "red_thing", "nose", "left_ear", "right_ear");

	@Unique
	private boolean codegenie$head;

	@Inject(method = "<init>", at = @At("RETURN"), require = 0)
	private void codegenie$markHeads(List<ModelPart.Cube> cubes, Map<String, ModelPart> children, CallbackInfo ci) {
		if (!children.containsKey("head")) {
			return;
		}

		children.forEach((name, part) -> {
			if (name.equals("head") || CODEGENIE$WITH_HEAD.contains(name)) {
				((HeadPart) (Object) part).codegenie$markHead();
			}
		});
	}

	@Override
	public boolean codegenie$isHead() {
		return this.codegenie$head;
	}

	@Override
	public void codegenie$markHead() {
		this.codegenie$head = true;
	}
}
