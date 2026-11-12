package slimeknights.tconstruct.library.utils;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.material.MapColor;

/** Texture colors of the dyes. Minecraft 26.4 no longer exposes them on DyeColor, the values are the same as before. */
public final class DyeColors {
  private DyeColors() {}

  /** Color used to tint textures with this dye, as RGB */
  public static int textureColor(DyeColor color) {
    return switch (color) {
      case WHITE -> 0xF9FFFE;
      case ORANGE -> 0xF9801D;
      case MAGENTA -> 0xC74EBD;
      case LIGHT_BLUE -> 0x3AB3DA;
      case YELLOW -> 0xFED83D;
      case LIME -> 0x80C71F;
      case PINK -> 0xF38BAA;
      case GRAY -> 0x474F52;
      case LIGHT_GRAY -> 0x9D9D97;
      case CYAN -> 0x169C9C;
      case PURPLE -> 0x8932B8;
      case BLUE -> 0x3C44AA;
      case BROWN -> 0x835432;
      case GREEN -> 0x5E7C16;
      case RED -> 0xB02E26;
      case BLACK -> 0x1D1D21;
    };
  }

  /** Map color of the dye, as it was on DyeColor before 26.4 */
  public static MapColor mapColor(DyeColor color) {
    return switch (color) {
      case WHITE -> MapColor.SNOW;
      case ORANGE -> MapColor.COLOR_ORANGE;
      case MAGENTA -> MapColor.COLOR_MAGENTA;
      case LIGHT_BLUE -> MapColor.COLOR_LIGHT_BLUE;
      case YELLOW -> MapColor.COLOR_YELLOW;
      case LIME -> MapColor.COLOR_LIGHT_GREEN;
      case PINK -> MapColor.COLOR_PINK;
      case GRAY -> MapColor.COLOR_GRAY;
      case LIGHT_GRAY -> MapColor.COLOR_LIGHT_GRAY;
      case CYAN -> MapColor.COLOR_CYAN;
      case PURPLE -> MapColor.COLOR_PURPLE;
      case BLUE -> MapColor.COLOR_BLUE;
      case BROWN -> MapColor.COLOR_BROWN;
      case GREEN -> MapColor.COLOR_GREEN;
      case RED -> MapColor.COLOR_RED;
      case BLACK -> MapColor.COLOR_BLACK;
    };
  }
}
