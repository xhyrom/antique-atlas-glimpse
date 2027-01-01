package dev.xhyrom.glimpse.api;

import dev.xhyrom.glimpse.core.HudMath;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

import java.util.Objects;

/**
 * Projects world coordinates into the HUD viewport. The map transform maps
 * north-up world pixels (1 pixel per block, +Z down) to HUD screen coordinates,
 * centred on the player and rotated so the player's facing direction is up.
 */
public final class HudMapTransform {
	private final HudViewport viewport;
	private final double cosRotation;
	private final double sinRotation;

	public HudMapTransform(HudViewport viewport) {
		this.viewport = Objects.requireNonNull(viewport, "viewport");
		double degrees = viewport.rotationDegrees();
		if (degrees == 0.0) {
			this.cosRotation = 1.0;
			this.sinRotation = 0.0;
		} else {
			double radians = Math.toRadians(degrees);
			this.cosRotation = Math.cos(radians);
			this.sinRotation = Math.sin(radians);
		}
	}

	public HudViewport viewport() {
		return viewport;
	}

	public void push(MatrixStack matrices) {
		matrices.push();
		matrices.translate(viewport.centerX(), viewport.centerY(), 0.0);
		if (viewport.rotationDegrees() != 0.0) {
			matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) viewport.rotationDegrees()));
		}
		matrices.scale((float) viewport.zoom(), (float) viewport.zoom(), 1.0F);
		matrices.translate(-viewport.playerX(), -viewport.playerZ(), 0.0);
	}

	public void pop(MatrixStack matrices) {
		matrices.pop();
	}

	public HudMath.Point project(double worldX, double worldZ) {
		double dx = (worldX - viewport.playerX()) * viewport.zoom();
		double dz = (worldZ - viewport.playerZ()) * viewport.zoom();
		double x = dx * cosRotation - dz * sinRotation;
		double y = dx * sinRotation + dz * cosRotation;
		return new HudMath.Point(viewport.centerX() + x, viewport.centerY() + y);
	}

	/**
	 * Runs {@code action} clipped to the map. Uses {@link DrawContext}'s scissor
	 * stack, so a layer may nest its own clip inside this one.
	 */
	public void withClip(DrawContext context, Runnable action) {
		context.enableScissor(
			viewport.innerX(),
			viewport.innerY(),
			viewport.innerRight(),
			viewport.innerBottom()
		);
		try {
			action.run();
		} finally {
			context.disableScissor();
		}
	}

	public double zoom() {
		return viewport.zoom();
	}

	public double rotationDegrees() {
		return viewport.rotationDegrees();
	}

	public double centerX() {
		return viewport.centerX();
	}

	public double centerY() {
		return viewport.centerY();
	}

	public int innerX() {
		return viewport.innerX();
	}

	public int innerY() {
		return viewport.innerY();
	}

	public int innerSize() {
		return viewport.innerSize();
	}
}
