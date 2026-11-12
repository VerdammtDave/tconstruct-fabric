package slimeknights.neo.neoforge.common;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Opens menus that read a block position from the opening buffer, like NeoForge's ServerPlayer#openMenu(provider, pos). */
public final class MenuHelper {
  private MenuHelper() {}

  /** Opens a menu whose factory reads extra data that is written by the given consumer */
  public static void openMenu(Player player, MenuProvider provider, java.util.function.Consumer<RegistryFriendlyByteBuf> writer) {
    if (!(player instanceof ServerPlayer serverPlayer)) {
      return;
    }
    serverPlayer.openMenu(new ExtendedMenuProvider<RegistryFriendlyByteBuf>() {
      @Override
      public RegistryFriendlyByteBuf getScreenOpeningData(ServerPlayer opener) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), opener.registryAccess());
        writer.accept(buf);
        return buf;
      }

      @Override
      public Component getDisplayName() {
        return provider.getDisplayName();
      }

      @Override
      public AbstractContainerMenu createMenu(int id, Inventory inventory, Player menuPlayer) {
        return provider.createMenu(id, inventory, menuPlayer);
      }
    });
  }

  public static void openMenu(Player player, MenuProvider provider, BlockPos pos) {
    if (!(player instanceof ServerPlayer serverPlayer)) {
      return;
    }
    serverPlayer.openMenu(new ExtendedMenuProvider<RegistryFriendlyByteBuf>() {
      @Override
      public RegistryFriendlyByteBuf getScreenOpeningData(ServerPlayer opener) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), opener.registryAccess());
        buf.writeBlockPos(pos);
        return buf;
      }

      @Override
      public Component getDisplayName() {
        return provider.getDisplayName();
      }

      @Override
      public AbstractContainerMenu createMenu(int id, Inventory inventory, Player menuPlayer) {
        return provider.createMenu(id, inventory, menuPlayer);
      }
    });
  }
}
