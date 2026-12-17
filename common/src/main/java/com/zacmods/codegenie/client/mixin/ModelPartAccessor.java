package com.zacmods.codegenie.client.mixin;

import java.util.function.BiConsumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.client.model.geom.ModelPart;

/** Lists every part of a model by name, so DK Mode can find the "head" part however deep it sits. */
@Mixin(ModelPart.class)
public interface ModelPartAccessor {
	@Invoker("addAllChildren")
	void codegenie$addAllChildren(BiConsumer<String, ModelPart> consumer);
}
