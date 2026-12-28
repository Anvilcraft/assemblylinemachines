package me.haydenb.assemblylinemachines.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public class GUIHelper {

	public static void fillAreaWithIcon(TextureAtlasSprite icon, int x, int y, int width, int height) {
		RenderSystem.setShader(GameRenderer::getPositionTexShader);
		Tesselator t = Tesselator.getInstance();
		BufferBuilder b = t.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);

		float zLevel = 0;

		int iconWidth = icon.contents().width();
		int iconHeight = icon.contents().height();

		int fullCols = width / iconWidth;
		int fullRows = height / iconHeight;

		float minU = icon.getU0();
		float maxU = icon.getU1();
		float minV = icon.getV0();
		float maxV = icon.getV1();

		int excessWidth = width % iconWidth;
		int excessHeight = height % iconHeight;

		float partialMaxU = minU + (maxU - minU) * ((float) excessWidth / iconWidth);
		float partialMaxV = minV + (maxV - minV) * ((float) excessHeight / iconHeight);

		int xNow;
		int yNow;
		for (int row = 0; row < fullRows; row++) {
			yNow = y + row * iconHeight;
			for (int col = 0; col < fullCols; col++) {
				xNow = x + col * iconWidth;
				drawRect(b, xNow, yNow, iconWidth, iconHeight, zLevel, minU, minV, maxU, maxV);
			}
			if (excessWidth != 0) {
				xNow = x + fullCols * iconWidth;
				drawRect(b, xNow, yNow, iconWidth, iconHeight, zLevel, minU, minV, maxU, maxV);
			}
		}
		if (excessHeight != 0) {
			for (int col = 0; col < fullCols; col++) {
				xNow = x + col * iconWidth;
				yNow = y + fullRows * iconHeight;
				drawRect(b, xNow, yNow, iconWidth, excessHeight, zLevel, minU, minV, maxU, partialMaxV);
			}
			if (excessWidth != 0) {
				xNow = x + fullCols * iconWidth;
				yNow = y + fullRows * iconHeight;
				drawRect(b, xNow, yNow, excessWidth, excessHeight, zLevel, minU, minV, partialMaxU, partialMaxV);
			}
		}

		BufferUploader.drawWithShader(b.buildOrThrow());
	}

	private static void drawRect(BufferBuilder b, float x, float y, float width, float height, float z, float u, float v, float maxU, float maxV) {
		b.addVertex(x, y + height, z).setUv(u, maxV);
		b.addVertex(x + width, y + height, z).setUv(maxU, maxV);
		b.addVertex(x + width, y, z).setUv(maxU, v);
		b.addVertex(x, y, z).setUv(u, v);
	}
}
