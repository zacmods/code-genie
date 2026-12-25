package com.zacmods.codegenie.client;

import java.util.Map;
import java.util.WeakHashMap;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

import com.zacmods.codegenie.CodeGenie;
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

	/** Whether a humanoid's head really grows when it's posed with DK Mode on, and shrinks back with it off. */
	static boolean worksOnHumanoids() {
		ModelPart root = LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64).bakeRoot();
		HumanoidModel<HumanoidRenderState> model = new HumanoidModel<>(root);
		return works(root, () -> model.setupAnim(new HumanoidRenderState()));
	}

	/** The same for any other creature: a bare model with nothing but a head. */
	static boolean worksOnCreatures() {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
		ModelPart root = LayerDefinition.create(mesh, 64, 64).bakeRoot();
		EntityModel<EntityRenderState> model = new EntityModel<>(root) {
		};
		return works(root, () -> model.setupAnim(new EntityRenderState()));
	}

	private static boolean works(ModelPart root, Runnable pose) {
		boolean before = enabled;

		try {
			enabled = true;
			pose.run();
			boolean grew = root.getChild("head").xScale == SCALE;
			enabled = false;
			pose.run();
			return grew && root.getChild("head").xScale == 1.0F;
		} catch (RuntimeException e) {
			CodeGenie.LOGGER.debug("DK Mode check failed", e);
			return false;
		} finally {
			enabled = before;
		}
	}
}
