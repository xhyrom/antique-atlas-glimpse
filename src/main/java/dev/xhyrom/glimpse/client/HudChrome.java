package dev.xhyrom.glimpse.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.xhyrom.glimpse.Glimpse;
import dev.xhyrom.glimpse.api.HudMapTransform;
import dev.xhyrom.glimpse.core.GlimpseConstants;
import dev.xhyrom.glimpse.core.HudLayout;
import dev.xhyrom.glimpse.core.HudTextCache;
import folk.sisby.antique_atlas.gui.AtlasRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

public final class HudChrome {
	private static final Identifier PARCHMENT = Glimpse.id("textures/gui/hud_parchment.png");
	private static final Identifier FRAME = Glimpse.id("textures/gui/hud_frame.png");
	private static final int FRAME_TEXTURE_SIZE = 24;
	private static final int FRAME_SLICE = 8;
	private static final int COMPASS_COLOR = 0xFFFFD37A;
	private static final int TAG_FILL = 0xFFE9CC8F;
	private static final int TAG_BORDER = 0xFF4B2C1B;
	private static final int TAG_INK = 0xFF330000;
	private static final float ARROW_SCALE = 1.25F;
	private static final String[] COMPASS_LETTERS = {"N", "E", "S", "W"};
	private static final double[] COMPASS_X = {0.0, 1.0, 0.0, -1.0};
	private static final double[] COMPASS_Y = {-1.0, 0.0, 1.0, 0.0};
	private static final int[] COMPASS_WIDTHS = new int[4];
	private static final HudTextCache TEXT_CACHE = new HudTextCache();
	private static Text lastBadge;
	private static String lastBadgeRaw = "";
	private static final HudTextCache.Measurer TEXT_MEASURER = new HudTextCache.Measurer() {
		@Override
		public int width(String text) {
			return MinecraftClient.getInstance().textRenderer.getWidth(text);
		}

		@Override
		public String trim(String text, int maxWidth) {
			return MinecraftClient.getInstance().textRenderer.trimToWidth(text, maxWidth);
		}
	};

	private HudChrome() {
	}

	public static void resetOnReload() {
		TEXT_CACHE.clear();
		lastBadge = null;
		lastBadgeRaw = "";
		COMPASS_WIDTHS[0] = 0;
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
		int w = outer.width();
		int h = outer.height();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		try {
			if (cached != null) {
				int b = FRAME_SLICE;
				context.drawTexture(cached, outer.x(), outer.y(), w, b, 0.0F, 0.0F, w, b, w, h);
				context.drawTexture(cached, outer.x(), outer.bottom() - b, w, b, 0.0F, h - b, w, b, w, h);
				context.drawTexture(cached, outer.x(), outer.y() + b, b, h - 2 * b, 0.0F, b, b, h - 2 * b, w, h);
				context.drawTexture(cached, outer.right() - b, outer.y() + b, b, h - 2 * b, w - b, b, b, h - 2 * b, w, h);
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
		} finally {
			RenderSystem.disableBlend();
		}
	}

	static void drawCompass(DrawContext context, HudLayout layout, double rotationDegrees) {
		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
		if (COMPASS_WIDTHS[0] == 0) {
			for (int i = 0; i < COMPASS_LETTERS.length; i++) {
				COMPASS_WIDTHS[i] = textRenderer.getWidth(COMPASS_LETTERS[i]);
			}
		}
		double radians = Math.toRadians(rotationDegrees);
		double cos = rotationDegrees == 0.0 ? 1.0 : Math.cos(radians);
		double sin = rotationDegrees == 0.0 ? 0.0 : Math.sin(radians);
		double radius = layout.mapSize() / 2.0 + GlimpseConstants.FRAME_BORDER / 2.0;
		for (int i = 0; i < COMPASS_LETTERS.length; i++) {
			double unitX = COMPASS_X[i] * cos - COMPASS_Y[i] * sin;
			double unitY = COMPASS_X[i] * sin + COMPASS_Y[i] * cos;
			double x = layout.centerX() + unitX * radius;
			double y = layout.centerY() + unitY * radius;
			int textX = (int) Math.round(x - COMPASS_WIDTHS[i] / 2.0);
			int textY = (int) Math.round(y - textRenderer.fontHeight / 2.0);
			drawQueuedText(context, textRenderer, COMPASS_LETTERS[i], textX, textY, COMPASS_COLOR, true);
		}
	}

	static void drawCoordinates(DrawContext context, HudLayout layout, ClientPlayerEntity player) {
		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
		String text = TEXT_CACHE.coordinates(player.getBlockX(), player.getBlockY(), player.getBlockZ(), TEXT_MEASURER);
		int textWidth = TEXT_CACHE.coordinateWidth();
		int width = textWidth + 8;
		int height = textRenderer.fontHeight + 4;
		int x = layout.centerX() - textWidth / 2 - 4;
		int y = layout.outer().bottom() + 3;

		context.fill(x - 1, y - 1, x + width + 1, y + height + 1, TAG_BORDER);
		context.fill(x, y, x + width, y + height, TAG_FILL);
		drawQueuedText(context, textRenderer, text, x + 4, y + 2, TAG_INK, false);
	}

	static void drawBadge(DrawContext context, HudLayout layout, Text badge) {
		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
		if (badge != lastBadge) {
			lastBadge = badge;
			lastBadgeRaw = badge.getString();
		}
		String text = TEXT_CACHE.badge(badge, layout.mapSize(), lastBadgeRaw, TEXT_MEASURER);
		int width = TEXT_CACHE.badgeWidth() + 6;
		int height = textRenderer.fontHeight + 4;
		int x = layout.inner().x() + 3;
		int y = layout.inner().y() + 3;

		context.fill(x - 1, y - 1, x + width + 1, y + height + 1, TAG_BORDER);
		context.fill(x, y, x + width, y + height, TAG_FILL);
		drawQueuedText(context, textRenderer, text, x + 3, y + 2, TAG_INK, false);
	}

	private static void drawQueuedText(DrawContext context, TextRenderer textRenderer, String text,
									   int x, int y, int color, boolean shadow) {
		Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
		textRenderer.draw(text, (float) x, (float) y, color, shadow, matrix, context.getVertexConsumers(),
			TextRenderer.TextLayerType.NORMAL, 0, AtlasRenderer.MAX_LIGHT);
	}

	static void drawPlayerArrow(DrawContext context, HudLayout layout, double rotationDegrees) {
		MatrixStack matrices = context.getMatrices();
		try (GuiQuadBatcher batcher = new GuiQuadBatcher(matrices)) {
			drawPlayerIcon(batcher, matrices, layout.centerX() + 0.75, layout.centerY() + 0.75, rotationDegrees, ARROW_SCALE, 0x66000000);
			drawPlayerIcon(batcher, matrices, layout.centerX(), layout.centerY(), rotationDegrees, ARROW_SCALE, 0xFFFFFFFF);
		}
	}

	/**
	 * Draws the Antique Atlas player sprite (7x8, pointing up at rotation 0),
	 * centred on the given HUD coordinates.
	 */
	static void drawPlayerIcon(GuiQuadBatcher batcher, MatrixStack matrices, double x, double y, double rotationDegrees, float scale, int argb) {
		matrices.push();
		matrices.translate(x, y, 0.0);
		if (rotationDegrees != 0.0) {
			matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) rotationDegrees));
		}
		matrices.scale(scale, scale, 1.0F);
		matrices.translate(-3.5F, -4.0F, 0.0F);
		batcher.quad(AtlasRenderer.PLAYER, 7, 8, 0.0, 0.0, 0.0, 7.0, 8.0, 0.0, 0.0, 7.0, 8.0, argb);
		matrices.pop();
	}
}
