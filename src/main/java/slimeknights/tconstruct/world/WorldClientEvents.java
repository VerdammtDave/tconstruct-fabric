package slimeknights.tconstruct.world;

import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.neo.neoforge.client.event.AddClientReloadListenersEvent;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.particle.SlimeParticle;
import slimeknights.tconstruct.shared.block.SlimeType;
import slimeknights.tconstruct.world.block.FoliageType;
import slimeknights.tconstruct.world.client.SlimeColorReloadListener;
import slimeknights.tconstruct.world.client.SlimeColorizer;
import slimeknights.tconstruct.world.client.TerracubeRenderer;
import slimeknights.tconstruct.world.client.TinkerSlimeRenderer;

import javax.annotation.Nullable;
import java.util.List;

/** Client registrations of the world module: slime foliage colors, mob renderers and particles */
@SuppressWarnings({"unchecked", "rawtypes"})
public final class WorldClientEvents {
  private WorldClientEvents() {}

  /** Registers the resource reload listeners of the slime colors */
  public static void addResourceListeners(AddClientReloadListenersEvent event) {
    event.addListener(TConstruct.getResource("slimeskull_armor_model_cache"), slimeknights.tconstruct.tools.client.SlimeskullArmorModel.RELOAD_LISTENER);
    for (FoliageType type : FoliageType.values()) {
      event.addListener(TConstruct.getResource("slime_colors/" + type.getSerializedName()), new SlimeColorReloadListener(type));
    }
  }

  /** Registers renderers, tints and particles, called during client init after the registries are filled */
  public static void init() {
    slimeknights.tconstruct.world.client.HeadClient.init();
    slimeknights.tconstruct.world.client.HeadClient.initSlimeskull();
    EntityRendererRegistry.register(TinkerWorld.skySlimeEntity.get(), (net.minecraft.client.renderer.entity.EntityRendererProvider) TinkerSlimeRenderer.SKY_SLIME_FACTORY);
    EntityRendererRegistry.register(TinkerWorld.enderSlimeEntity.get(), (net.minecraft.client.renderer.entity.EntityRendererProvider) TinkerSlimeRenderer.ENDER_SLIME_FACTORY);
    EntityRendererRegistry.register(TinkerWorld.terracubeEntity.get(), TerracubeRenderer::new);

    ParticleProviderRegistry.getInstance().register(TinkerWorld.skySlimeParticle.get(), new SlimeParticle.Factory(SlimeType.SKY));
    ParticleProviderRegistry.getInstance().register(TinkerWorld.enderSlimeParticle.get(), new SlimeParticle.Factory(SlimeType.ENDER));
    ParticleProviderRegistry.getInstance().register(TinkerWorld.terracubeParticle.get(), new SlimeParticle.Factory(Items.CLAY_BALL));

    for (FoliageType type : FoliageType.values()) {
      BlockColorRegistry.register(List.of(slimeColor(type, null)),
        TinkerWorld.vanillaSlimeGrass.get(type), TinkerWorld.earthSlimeGrass.get(type), TinkerWorld.skySlimeGrass.get(type),
        TinkerWorld.enderSlimeGrass.get(type), TinkerWorld.ichorSlimeGrass.get(type));
      BlockColorRegistry.register(List.of(slimeColor(type, SlimeColorizer.LOOP_OFFSET)), TinkerWorld.slimeLeaves.get(type));
      BlockColorRegistry.register(List.of(slimeColor(type, null)), TinkerWorld.slimeFern.get(type), TinkerWorld.slimeTallGrass.get(type), TinkerWorld.pottedSlimeFern.get(type));
    }
    BlockColorRegistry.register(List.of(slimeColor(FoliageType.SKY, SlimeColorizer.LOOP_OFFSET)), TinkerWorld.skySlimeVine.get());
    BlockColorRegistry.register(List.of(slimeColor(FoliageType.ENDER, SlimeColorizer.LOOP_OFFSET)), TinkerWorld.enderSlimeVine.get());
  }

  /** Creates a position-aware slime foliage tint source. */
  private static BlockTintSource slimeColor(FoliageType type, @Nullable BlockPos add) {
    return new BlockTintSource() {
      @Override
      public int color(BlockState state) {
        return 0xFF000000 | type.getColor();
      }

      @Override
      public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return 0xFF000000 | getSlimeColorByPos(pos, type, add);
      }

      @Override
      public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return colorInWorld(state, level, pos);
      }
    };
  }

  /** Block colors for a slime type, the position is offset by add if present */
  private static int getSlimeColorByPos(@Nullable BlockPos pos, FoliageType type, @Nullable BlockPos add) {
    if (pos == null) {
      return type.getColor();
    }
    if (add != null) {
      pos = pos.offset(add);
    }
    return SlimeColorizer.getColorForPos(pos, type);
  }
}
