package dev.xhyrom.glimpse.client;

import com.mojang.blaze3d.systems.RenderSystem;
import folk.sisby.antique_atlas.gui.AtlasRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/**
 * Reusable immediate GUI quad batcher used for markers, friend icons and
 * player arrows. Blend and shader state are set once per batch; a new buffer is
 * only started when the texture or its dimensions change.
 */
final class GuiQuadBatcher implements AutoCloseable {
	private final MatrixStack matrices;
	private Identifier currentTexture;
	private int currentTextureWidth;
	private int currentTextureHeight;
	private BufferBuilder buffer;

	GuiQuadBatcher(MatrixStack matrices) {
		this.matrices = matrices;
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShader(GameRenderer::getPositionColorTexLightmapProgram);
	}

	void quad(Identifier texture, int textureWidth, int textureHeight, double x, double y, double z,
			  double width, double height, double u, double v, double regionWidth, double regionHeight, int argb) {
		if (buffer == null || !texture.equals(currentTexture)
			|| textureWidth != currentTextureWidth || textureHeight != currentTextureHeight) {
			flush();
			currentTexture = texture;
			currentTextureWidth = textureWidth;
			currentTextureHeight = textureHeight;
			RenderSystem.setShaderTexture(0, texture);
			buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR_TEXTURE_LIGHT);
		}
		float u1 = (float) (u / textureWidth);
		float u2 = (float) ((u + regionWidth) / textureWidth);
		float v1 = (float) (v / textureHeight);
		float v2 = (float) ((v + regionHeight) / textureHeight);
		float x1 = (float) x;
		float y1 = (float) y;
		float x2 = (float) (x + width);
		float y2 = (float) (y + height);
		float zf = (float) z;
		Matrix4f matrix = matrices.peek().getPositionMatrix();
		VertexConsumer consumer = buffer;
		consumer.vertex(matrix, x1, y1, zf).color(argb).texture(u1, v1).light(AtlasRenderer.MAX_LIGHT);
		consumer.vertex(matrix, x1, y2, zf).color(argb).texture(u1, v2).light(AtlasRenderer.MAX_LIGHT);
		consumer.vertex(matrix, x2, y2, zf).color(argb).texture(u2, v2).light(AtlasRenderer.MAX_LIGHT);
		consumer.vertex(matrix, x2, y1, zf).color(argb).texture(u2, v1).light(AtlasRenderer.MAX_LIGHT);
	}

	private void flush() {
		if (buffer == null) return;
		BuiltBuffer built = buffer.endNullable();
		if (built != null) BufferRenderer.drawWithGlobalProgram(built);
		buffer = null;
	}

	@Override
	public void close() {
		flush();
		RenderSystem.disableBlend();
	}
}
