package slimeknights.tconstruct.client;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Minecraft 26.4 keeps entity and block entity renderers in client registries, Fabric API no longer wraps that.
 * These two methods are the replacement for the old EntityRendererRegistry and BlockEntityRendererRegistry.
 */
public final class ClientRenderers {
  private ClientRenderers() {}

  /** Registers the renderer for an entity type */
  public static <T extends Entity> void entity(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
    Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
  }

  /** Registers the renderer for a block entity type */
  public static <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntity(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
    Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
  }
}
