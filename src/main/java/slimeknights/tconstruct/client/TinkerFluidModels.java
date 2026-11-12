package slimeknights.tconstruct.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import slimeknights.tconstruct.TConstruct;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Registers the rendering of the mod fluids. The textures and colors come from the same fluid texture JSON files the original mod uses
 * ({@code assets/tconstruct/mantle/fluid_texture/<fluid>.json}), they are read from the mod file when the client starts.
 */
final class TinkerFluidModels {
  private TinkerFluidModels() {}

  static void register() {
    FabricLoader.getInstance().getModContainer(TConstruct.MOD_ID).ifPresent(container -> {
      int count = 0;
      for (Fluid fluid : BuiltInRegistries.FLUID) {
        Identifier id = BuiltInRegistries.FLUID.getKey(fluid);
        if (!id.getNamespace().equals(TConstruct.MOD_ID) || !(fluid instanceof FlowingFluid flowing) || flowing.getSource() != fluid) {
          continue;
        }
        Path path = container.findPath("assets/" + id.getNamespace() + "/mantle/fluid_texture/" + id.getPath() + ".json").orElse(null);
        if (path == null) {
          continue;
        }
        try (Reader reader = Files.newBufferedReader(path)) {
          JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
          Identifier still = Identifier.parse(json.get("still").getAsString());
          Identifier flowingTexture = Identifier.parse(json.get("flowing").getAsString());
          int color = json.has("color") ? (int) Long.parseLong(json.get("color").getAsString(), 16) : 0xFFFFFFFF;
          if ((color & 0xFF000000) == 0) {
            color |= 0xFF000000;
          }
          int tint = color;
          FluidModel.Unbaked model = new FluidModel.Unbaked(new Material(still), new Material(flowingTexture), new Material(flowingTexture), new BlockTintSource() {
            @Override
            public int color(BlockState state) {
              return tint;
            }
          });
          FluidRenderingRegistry.register(flowing.getSource(), flowing.getFlowing(), model);
          count++;
        } catch (Exception e) {
          TConstruct.LOG.error("Failed to read the fluid texture of {}", id, e);
        }
      }
      TConstruct.LOG.info("Registered the rendering of {} fluids", count);
    });
  }
}
