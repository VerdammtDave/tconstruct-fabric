package slimeknights.tconstruct.client;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.Registry;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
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
    // the registry refuses the same object twice, several types may share one (non capturing) lambda, so register a fresh wrapper
    EntityRendererProvider<T> unique = context -> provider.create(context);
    Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), unique);
  }

  /** Registers the renderer for a block entity type */
  public static <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntity(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
    BlockEntityRendererProvider<T, S> unique = context -> provider.create(context);
    Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), unique);
  }

  /** Registers the screen of a menu type, 26.4 keeps the screens in a client registry */
  public static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void menu(MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> constructor) {
    MenuScreens.ScreenConstructor<M, U> unique = (menu, inventory, title) -> constructor.create(menu, inventory, title);
    Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type), unique);
  }
}
