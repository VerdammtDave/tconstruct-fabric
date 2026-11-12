package slimeknights.mantle.client.book.structure;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.mantle.client.book.structure.level.TemplateLevel;

/** Draws the structure preview of the book as an isometric block view out of filled shapes */
public class StructurePreviewRenderer {
  private StructurePreviewRenderer() {}

  /**
   * Renders the structure as an isometric 3D preview. Blocks are drawn back to front and bottom to top, each as a cube with a lit top and two shaded sides.
   */
  public static void render(GuiGraphicsExtractor graphics, TemplateLevel world, StructureInfo info,
                            int areaX, int areaY, int areaWidth, int areaHeight) {
    int sL = Math.max(1, info.structureLength);
    int sW = Math.max(1, info.structureWidth);
    int sH = Math.max(1, info.structureHeight);

    // half width of a cube, the cube is w wide on each side of its center and h = w / 2 tall for the top rhombus
    float w = Math.min(areaWidth / (float) (sL + sW), areaHeight / ((sL + sW) * 0.5f + sH + 1f));
    w = Math.max(2f, w);
    float h = w / 2f;
    float centerX = areaX + areaWidth / 2f;
    // the structure spans (sL + sW) * h downwards plus sH * w upwards, center it vertically
    float totalHeight = (sL + sW) * h + sH * w;
    float originY = areaY + (areaHeight - totalHeight) / 2f + sH * w;

    graphics.fill(areaX, areaY, areaX + areaWidth, areaY + areaHeight, 0x66000000);
    graphics.enableScissor(areaX, areaY, areaX + areaWidth, areaY + areaHeight);

    for (int by = 0; by < sH; by++) {
      for (int sum = sL + sW - 2; sum >= 0; sum--) {
        for (int bx = 0; bx < sL; bx++) {
          int bz = sum - bx;
          if (bz < 0 || bz >= sW) {
            continue;
          }
          BlockPos pos = new BlockPos(bx, by, bz);
          if (!info.test(pos)) {
            continue;
          }
          BlockState state = world.getBlockState(pos);
          if (state.isAir()) {
            continue;
          }
          int color = state.getMapColor(world, new BlockPos(bx, 0, bz)).col;
          if (color == 0) {
            color = 0x777777;
          }
          // a little variation so equal blocks stay distinguishable
          float variation = 0.94f + 0.06f * (((bx * 7 + by * 13 + bz * 5) & 3) / 3f);
          float cx = centerX + (bx - bz) * w;
          float cy = originY + (bx + bz) * h - by * w;
          drawCube(graphics, cx, cy, w, h, color, variation);
        }
      }
    }
    graphics.disableScissor();
  }

  private static int shade(int color, float factor) {
    int r = Math.min(255, (int) (((color >> 16) & 0xFF) * factor));
    int g = Math.min(255, (int) (((color >> 8) & 0xFF) * factor));
    int b = Math.min(255, (int) ((color & 0xFF) * factor));
    return 0xFF000000 | (r << 16) | (g << 8) | b;
  }

  /** Draws one cube with the center of its top face at (cx, cy) */
  private static void drawCube(GuiGraphicsExtractor graphics, float cx, float cy, float w, float h, int color, float variation) {
    int top = shade(color, 1.0f * variation);
    int left = shade(color, 0.72f * variation);
    int right = shade(color, 0.52f * variation);
    int edge = shade(color, 0.35f);
    // top face: scanlines of a rhombus
    int rows = Math.max(1, Math.round(2 * h));
    for (int row = 0; row < rows; row++) {
      float t = (row + 0.5f) / rows;
      float half = w * (1f - Math.abs(2f * t - 1f));
      int y = Math.round(cy - h + row * (2 * h / rows));
      graphics.fill(Math.round(cx - half), y, Math.round(cx + half), y + 1, top);
    }
    // side faces: one pixel wide columns under the lower edges of the rhombus
    int columns = Math.max(1, Math.round(w));
    for (int col = 0; col < columns; col++) {
      float t = (col + 0.5f) / columns;
      int yTop = Math.round(cy + t * h);
      int height = Math.max(1, Math.round(w));
      int xl = Math.round(cx - w + col);
      graphics.fill(xl, yTop, xl + 1, yTop + height, left);
      int xr = Math.round(cx + w - col - 1);
      graphics.fill(xr, yTop, xr + 1, yTop + height, right);
    }
    // outline of the front edge
    graphics.fill(Math.round(cx), Math.round(cy + h), Math.round(cx) + 1, Math.round(cy + h + w), edge);
  }
}
