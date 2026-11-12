package slimeknights.tconstruct.library.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.tconstruct.library.recipe.partbuilder.Pattern;

/** Compatibility helpers for the NeoForge 26.1 GUI extraction pipeline. */
public class GuiUtil {
  public static boolean isHovered(int checkX, int checkY, int x, int y, int width, int height) {
    return checkX >= x && checkY >= y && checkX < x + width && checkY < y + height;
  }

  public static void drawBackground(GuiGraphicsExtractor graphics, AbstractContainerScreen<?> screen, Identifier background) {
    graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, background, screen.leftPos, screen.topPos, 0, 0, screen.imageWidth, screen.imageHeight, 256, 256);
  }

  public static void renderHighlight(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
    graphics.fill(x, y, x + width, y + height, 0x80FFFFFF);
  }

  public static void renderPattern(GuiGraphicsExtractor graphics, Pattern pattern, int x, int y) {
    TextureAtlas blocksAtlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
    TextureAtlasSprite sprite = blocksAtlas.getSprite(pattern.getTexture());
    graphics.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, sprite, x, y, 16, 16);
  }

  public static void renderFluidTank(GuiGraphicsExtractor graphics, AbstractContainerScreen<?> screen, FluidStack fluid, int capacity, int x, int y, int width, int height, int z) {
    renderFluidTank(graphics, screen, fluid, fluid.getAmount(), capacity, x, y, width, height, z);
  }

  public static void renderFluidTank(GuiGraphicsExtractor graphics, AbstractContainerScreen<?> screen, FluidStack fluid, int amount, int capacity, int x, int y, int width, int height, int z) {
    if (!fluid.isEmpty() && capacity > 0) {
      int fluidHeight = Math.min(height * amount / capacity, height);
      renderTiledFluid(graphics, screen, fluid, x, y + height - fluidHeight, width, fluidHeight, z);
    }
  }

  public static void renderTiledFluid(GuiGraphicsExtractor graphics, AbstractContainerScreen<?> screen, FluidStack fluid, int x, int y, int width, int height, int z) {
    if (fluid.isEmpty() || width <= 0 || height <= 0) {
      return;
    }
    // callers pass screen relative coordinates
    x += screen.leftPos;
    y += screen.topPos;
    slimeknights.neo.neoforge.fluids.FluidType type = slimeknights.neo.neoforge.fluids.FluidType.of(fluid.getFluid());
    TextureAtlasSprite sprite = slimeknights.mantle.client.render.FluidRenderer.getBlockSprite(RenderUtils.getStillTexture(fluid, type));
    int color = RenderUtils.getFluidColor(fluid, type);
    if ((color & 0xFF000000) == 0) {
      color |= 0xFF000000;
    }
    // tile the 16x16 sprite over the area, clipped by a scissor so partial tiles do not overflow
    graphics.enableScissor(x, y, x + width, y + height);
    for (int ty = y + height - 16; ty > y - 16; ty -= 16) {
      for (int tx = x; tx < x + width; tx += 16) {
        graphics.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, sprite, tx, ty, 16, 16, color);
      }
    }
    graphics.disableScissor();
  }

  public static void drawProgressUp(GuiGraphicsExtractor graphics, slimeknights.mantle.client.screen.ScalableElementScreen bar, int x, int y, float progress) {
    bar.drawScaledYUp(graphics, x, y, (int)(bar.h * progress));
  }
}
