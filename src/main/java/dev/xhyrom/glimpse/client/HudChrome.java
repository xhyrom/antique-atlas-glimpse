package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.Glimpse;
import dev.xhyrom.glimpse.api.HudMapTransform;
import dev.xhyrom.glimpse.core.GlimpseConstants;
import dev.xhyrom.glimpse.core.HudLayout;
import dev.xhyrom.glimpse.core.HudMath;
import com.mojang.blaze3d.systems.RenderSystem;
import folk.sisby.antique_atlas.gui.AtlasRenderer;
import folk.sisby.antique_atlas.util.DrawBatcher;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

final class HudChrome {
	private static final Identifier PARCHMENT = Glimpse.id("textures/gui/hud_parchment.png");
	private static final Identifier FRAME = Glimpse.id("textures/gui/hud_frame.png");
	private static final int FRAME_TEXTURE_SIZE = 24;
	private static final int FRAME_SLICE = 8;
	private static final int COMPASS_COLOR = 0xFFFFD37A;
	private static final int TAG_FILL = 0xFFE9CC8F;
	private static final int TAG_BORDER = 0xFF4B2C1B;
	private static final int TAG_INK = 0xFF330000;
	private static final float ARROW_SCALE = 1.25F;

	private HudChrome() {
	}

	static void drawBackdrop(DrawContext context, HudLayout layout, HudMapTransform map) {
		HudLayout.Rect inner = layout.inner();
		Identifier cached = HudBackdrop.parchment(inner.width(), inner.height());
		if (cached != null) {
			context.drawTexture(cached, inner.x(), inner.y(), inner.width(), inner.height(), 0.0F, 0.0F, inner.width(), inner.height(), inner.width(), inner.height());
			return;
		}
		int tile = GlimpseConstants.PARCHMENT_TILE;
		for (int y = inner.y(); y < inner.bottom(); y += tile) {
			int height = Math.min(tile, inner.bottom() - y);
			for (int x = inner.x(); x < inner.right(); x += tile) {
				int width = Math.min(tile, inner.right() - x);
				context.drawTexture(PARCHMENT, x, y, width, height, 0.0F, 0.0F, width, height, tile, tile);
			}
		}
	}

	static void drawFrame(DrawContext context, HudLayout layout) {
		HudLayout.Rect outer = layout.outer();
		Identifier cached = HudBackdrop.frame(outer.width(), outer.height());
		if (cached != null) {
			RenderSystem.enableBlend();
			RenderSystem.defaultBlendFunc();
			try {
				context.drawTexture(cached, outer.x(), outer.y(), outer.width(), outer.height(), 0.0F, 0.0F, outer.width(), outer.height(), outer.width(), outer.height());
			} finally {
				RenderSystem.disableBlend();
			}
			return;
		}
		int[] destX = {outer.x(), outer.x() + FRAME_SLICE, outer.right() - FRAME_SLICE, outer.right()};
		int[] destY = {outer.y(), outer.y() + FRAME_SLICE, outer.bottom() - FRAME_SLICE, outer.bottom()};
		int[] src = {0, FRAME_SLICE, FRAME_TEXTURE_SIZE - FRAME_SLICE, FRAME_TEXTURE_SIZE};

		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 3; col++) {
				if (row == 1 && col == 1) continue;
				int dx = destX[col];
				int dy = destY[row];
				int dw = destX[col + 1] - dx;
				int dh = destY[row + 1] - dy;
				int sx = src[col];
				int sy = src[row];
				int sw = src[col + 1] - sx;
				int sh = src[row + 1] - sy;
				context.drawTexture(FRAME, dx, dy, dw, dh, sx, sy, sw, sh, FRAME_TEXTURE_SIZE, FRAME_TEXTURE_SIZE);
			}
		}
	}

	static void drawCompass(DrawContext context, HudLayout layout, double rotationDegrees) {
		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
		String[] letters = {"N", "E", "S", "W"};
		double radius = layout.mapSize() / 2.0 + GlimpseConstants.FRAME_BORDER / 2.0;

		for (int i = 0; i < letters.length; i++) {
			HudMath.Point unit = HudMath.compassUnit(i, rotationDegrees);
			double x = layout.centerX() + unit.x() * radius;
			double y = layout.centerY() + unit.y() * radius;
			int textX = (int) Math.round(x - textRenderer.getWidth(letters[i]) / 2.0);
			int textY = (int) Math.round(y - textRenderer.fontHeight / 2.0);
			context.drawText(textRenderer, letters[i], textX, textY, COMPASS_COLOR, true);
		}
	}

	static void drawCoordinates(DrawContext context, HudLayout layout, ClientPlayerEntity player) {
		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
		String text = player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ();
		int textWidth = textRenderer.getWidth(text);
		int width = textWidth + 8;
		int height = textRenderer.fontHeight + 4;
		int x = layout.centerX() - textWidth / 2 - 4;
		int y = layout.outer().bottom() + 3;

		context.fill(x - 1, y - 1, x + width + 1, y + height + 1, TAG_BORDER);
		context.fill(x, y, x + width, y + height, TAG_FILL);
		context.drawText(textRenderer, text, x + 4, y + 2, TAG_INK, false);
	}

	static void drawBadge(DrawContext context, HudLayout layout, Text badge) {
		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
		String text = textRenderer.trimToWidth(badge.getString(), Math.max(0, layout.mapSize() - 14));
		int width = textRenderer.getWidth(text) + 6;
		int height = textRenderer.fontHeight + 4;
		int x = layout.inner().x() + 3;
		int y = layout.inner().y() + 3;

		context.fill(x - 1, y - 1, x + width + 1, y + height + 1, TAG_BORDER);
		context.fill(x, y, x + width, y + height, TAG_FILL);
		context.drawText(textRenderer, text, x + 3, y + 2, TAG_INK, false);
	}

	static void drawPlayerArrow(DrawContext context, HudLayout layout, double rotationDegrees) {
		drawPlayerIcon(context, layout.centerX() + 0.75, layout.centerY() + 0.75, rotationDegrees, ARROW_SCALE, 0x66000000);
		drawPlayerIcon(context, layout.centerX(), layout.centerY(), rotationDegrees, ARROW_SCALE, 0xFFFFFFFF);
	}

	/**
	 * Draws the Antique Atlas player sprite (7x8, pointing up at rotation 0),
	 * centred on the given HUD coordinates.
	 */
	static void drawPlayerIcon(DrawContext context, double x, double y, double rotationDegrees, float scale, int argb) {
		MatrixStack matrices = context.getMatrices();
		matrices.push();
		matrices.translate(x, y, 0.0);
		matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) rotationDegrees));
		matrices.scale(scale, scale, 1.0F);
		matrices.translate(-3.5F, -4.0F, 0.0F);
		DrawBatcher.drawSingle(matrices, null, AtlasRenderer.PLAYER, 7, 8, AtlasRenderer.MAX_LIGHT, 0, 0, 0.0F, 7, 8, 0, 0, 7, 8, argb, true);
		matrices.pop();
	}
}
