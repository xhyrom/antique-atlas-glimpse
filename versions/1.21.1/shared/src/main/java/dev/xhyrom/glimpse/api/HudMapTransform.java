package dev.xhyrom.glimpse.api;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.xhyrom.glimpse.core.HudMath;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;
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

	public HudMapTransform(HudViewport viewport) {
		this.viewport = Objects.requireNonNull(viewport, "viewport");
	}

	public HudViewport viewport() {
		return viewport;
	}

	public void push(MatrixStack matrices) {
		matrices.push();
		matrices.translate(viewport.centerX(), viewport.centerY(), 0.0);
		matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) viewport.rotationDegrees()));
		matrices.scale((float) viewport.zoom(), (float) viewport.zoom(), 1.0F);
		matrices.translate(-viewport.playerX(), -viewport.playerZ(), 0.0);
	}

	public void pop(MatrixStack matrices) {
		matrices.pop();
	}

	public HudMath.Point project(double worldX, double worldZ) {
		HudMath.Point base = new HudMath.Point(
			(worldX - viewport.playerX()) * viewport.zoom(),
			(worldZ - viewport.playerZ()) * viewport.zoom()
		);
		HudMath.Point rotated = HudMath.rotate(base.x(), base.y(), viewport.rotationDegrees());
		return new HudMath.Point(viewport.centerX() + rotated.x(), viewport.centerY() + rotated.y());
	}

	public void withClip(Runnable action) {
		Window window = MinecraftClient.getInstance().getWindow();
		int[] scissor = HudMath.viewportScissor(
			viewport.innerX(),
			viewport.innerY(),
			viewport.innerSize(),
			window.getScaleFactor(),
			window.getFramebufferHeight()
		);
		RenderSystem.enableScissor(scissor[0], scissor[1], scissor[2], scissor[3]);
		try {
			action.run();
		} finally {
			RenderSystem.disableScissor();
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
