package slimeknights.tconstruct.smeltery.client;

import com.mojang.serialization.MapCodec;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.resources.Identifier;
import slimeknights.neo.neoforge.fluids.FluidType;
import slimeknights.tconstruct.library.client.RenderUtils;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.smeltery.item.CopperCanItem;

/** Item tint source that colors the fluid layer of the copper can with the color of its contents, fully transparent when empty */
public record CopperCanFluidTint() implements ItemTintSource {
  public static final MapCodec<CopperCanFluidTint> MAP_CODEC = MapCodec.unit(new CopperCanFluidTint());

  @Override
  public int calculate(ItemStack stack, ClientLevel level, LivingEntity entity) {
    Fluid fluid = CopperCanItem.getFluid(stack);
    if (fluid == Fluids.EMPTY) {
      return 0x00FFFFFF;
    }
    FluidStack contents = new FluidStack(fluid, 1000);
    int color = FluidRenderer.getFluidColor(contents);
    if ((color & 0xFFFFFF) == 0xFFFFFF) {
      // fluids without a tint carry their color in the texture, use its average
      color = CACHE.computeIfAbsent(fluid, f -> averageColor(contents));
    }
    return color | 0xFF000000;
  }

  private static final Map<Fluid,Integer> CACHE = new HashMap<>();

  /** Clears the cached colors, call on resource reload */
  public static void clearCache() {
    CACHE.clear();
  }

  /** Average opaque color of the still texture of the fluid, white if it cannot be read */
  private static int averageColor(FluidStack stack) {
    try {
      Identifier sprite = FluidRenderer.getBlockSprite(RenderUtils.getStillTexture(stack, FluidType.of(stack.getFluid()))).contents().name();
      Identifier file = sprite.withPath("textures/" + sprite.getPath() + ".png");
      try (var in = Minecraft.getInstance().getResourceManager().open(file); NativeImage image = NativeImage.read(in)) {
        long r = 0, g = 0, b = 0, n = 0;
        int size = Math.min(image.getWidth(), image.getHeight());
        for (int x = 0; x < image.getWidth(); x++) {
          for (int y = 0; y < size; y++) {
            int abgr = image.getPixel(x, y);
            if ((abgr >>> 24) < 128) continue;
            // getPixel returns ARGB in this version
            b += abgr & 0xFF;
            g += (abgr >> 8) & 0xFF;
            r += (abgr >> 16) & 0xFF;
            n++;
          }
        }
        if (n > 0) {
          return ((int)(r / n) << 16) | ((int)(g / n) << 8) | (int)(b / n);
        }
      }
    } catch (Exception e) {
      TConstruct.LOG.warn("Could not compute the color of {}: {}", stack.getFluid(), e.toString());
    }
    return 0xFFFFFF;
  }

  @Override
  public MapCodec<CopperCanFluidTint> type() {
    return MAP_CODEC;
  }

  public static void register() {
    net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, TConstruct.getResource("copper_can_fluid"), MAP_CODEC);
  }
}
