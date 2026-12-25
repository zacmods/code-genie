package com.zacmods.codegenie.client;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.RabbitModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

import com.zacmods.codegenie.CodeGenie;

/**
 * DK Mode: after vanilla poses a creature's model each frame, blow its head up.
 *
 * <p>Before 1.21.2, models don't share a common root part and don't all reset their pose every
 * frame. So the head is found through the model's own fields (see {@link HeadPart}), and it's put
 * back to normal size the first time a model is drawn after DK Mode is switched off.
 */
public final class BigHeads {
	public static final float SCALE = 2.25F;

	/** Set by the server (see {@code DkModePayload}); only affects what this client sees. */
	public static volatile boolean enabled = false;

	/** The heads of each model drawn while DK Mode was on. Render thread only. */
	private static final Map<EntityModel<?>, Heads> HEADS = new WeakHashMap<>();

	private static final class Heads {
		final List<ModelPart> parts;
		boolean big = false;

		Heads(List<ModelPart> parts) {
			this.parts = parts;
		}
	}

	private BigHeads() {
	}

	/** Called every time a creature's model (or its clothing) has been posed and is about to be drawn. */
	public static void apply(EntityModel<?> model) {
		boolean on = enabled;
		Heads heads = HEADS.get(model);

		if (heads == null) {
			if (!on) {
				return;
			}

			heads = new Heads(findHeads(model));
			HEADS.put(model, heads);
		}

		if (on || heads.big) {
			for (ModelPart head : heads.parts) {
				setScale(head, on ? SCALE : 1.0F);
			}

			heads.big = on;
		}
	}

	private static void setScale(ModelPart part, float scale) {
		part.xScale = scale;
		part.yScale = scale;
		part.zScale = scale;
	}

	/** Every part marked as a head in the model's fields, however deep it sits. */
	private static List<ModelPart> findHeads(EntityModel<?> model) {
		Set<ModelPart> found = Collections.newSetFromMap(new IdentityHashMap<>());

		for (Class<?> type = model.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
			for (Field field : type.getDeclaredFields()) {
				if (field.getType() != ModelPart.class || Modifier.isStatic(field.getModifiers())) {
					continue;
				}

				try {
					field.setAccessible(true);

					if (field.get(model) instanceof ModelPart part) {
						part.getAllParts().filter(BigHeads::isHead).forEach(found::add);
					}
				} catch (ReflectiveOperationException | RuntimeException e) {
					CodeGenie.LOGGER.debug("DK Mode can't read {}", field, e);
				}
			}
		}

		// A head inside another head already grows with it.
		List<ModelPart> heads = new ArrayList<>(found);

		for (ModelPart head : found) {
			head.getAllParts().filter(part -> part != head).forEach(heads::remove);
		}

		return heads;
	}

	private static boolean isHead(ModelPart part) {
		return ((HeadPart) (Object) part).codegenie$isHead();
	}

	/** Tries DK Mode on and off on a few freshly made vanilla models. "ok", or what went wrong. */
	static String selfTest() {
		try {
			String result = test("humanoid", new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64).bakeRoot()), 2)
					+ test("cow", new CowModel<>(CowModel.createBodyLayer().bakeRoot()), 1)
					+ test("rabbit", new RabbitModel<>(RabbitModel.createBodyLayer().bakeRoot()), 4);
			return result.isEmpty() ? "ok" : result.trim();
		} catch (RuntimeException e) {
			return e.toString();
		}
	}

	private static String test(String name, EntityModel<?> model, int expected) {
		boolean before = enabled;

		try {
			enabled = true;
			apply(model);
			List<ModelPart> heads = HEADS.get(model).parts;
			boolean grew = heads.size() == expected && heads.stream().allMatch(head -> head.xScale == SCALE);
			enabled = false;
			apply(model);
			boolean shrank = heads.stream().allMatch(head -> head.xScale == 1.0F);
			return grew && shrank ? "" : name + " (heads: " + heads.size() + ", grew: " + grew + ", shrank: " + shrank + ") ";
		} finally {
			enabled = before;
			HEADS.remove(model);
		}
	}
}
