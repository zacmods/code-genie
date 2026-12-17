package com.zacmods.codegenie.client;

import java.util.Map;
import java.util.WeakHashMap;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;

import com.zacmods.codegenie.client.mixin.ModelPartAccessor;

/**
 * DK Mode: after vanilla poses an entity model each frame, blow its "head" part up.
 * Vanilla resets every part's pose (scale included) at the start of the next pose,
 * so turning DK Mode off needs no clean-up.
 */
public final class BigHeads {
	public static final float SCALE = 2.25F;

	/** Set by the server (see {@code DkModePayload}); only affects what this client sees. */
	public static volatile boolean enabled = false;

	/** Each model's "head" part (wherever it sits in the model), found once. Render thread only. */
	private static final Map<Model<?>, Holder> HEADS = new WeakHashMap<>();

	private record Holder(@Nullable ModelPart head) {
	}

	private BigHeads() {
	}

	public static void apply(Model<?> model) {
		if (!enabled || !(model instanceof EntityModel<?>)) {
			return;
		}

		ModelPart head = HEADS.computeIfAbsent(model, m -> new Holder(findHead(m.root()))).head();

		if (head != null) {
			head.xScale = SCALE;
			head.yScale = SCALE;
			head.zScale = SCALE;
		}
	}

	private static @Nullable ModelPart findHead(ModelPart root) {
		ModelPart[] found = new ModelPart[1];
		((ModelPartAccessor) (Object) root).codegenie$addAllChildren((name, part) -> {
			if (found[0] == null && name.equals("head")) {
				found[0] = part;
			}
		});
		return found[0];
	}
}
