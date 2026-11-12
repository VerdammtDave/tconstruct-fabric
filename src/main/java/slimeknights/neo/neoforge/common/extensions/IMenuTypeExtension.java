package slimeknights.neo.neoforge.common.extensions;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import slimeknights.neo.neoforge.network.IContainerFactory;

/** Creates menu types that carry extra buffer data, backed by Fabric's ExtendedMenuType. */
public final class IMenuTypeExtension {
  private IMenuTypeExtension() {}

  /** Codec passing the raw buffer contents through with a length prefix, so factories read what the opener wrote */
  private static final StreamCodec<RegistryFriendlyByteBuf, RegistryFriendlyByteBuf> RAW = new StreamCodec<>() {
    @Override
    public RegistryFriendlyByteBuf decode(RegistryFriendlyByteBuf buf) {
      int length = buf.readVarInt();
      return new RegistryFriendlyByteBuf(buf.readBytes(length), buf.registries(), buf.ids());
    }

    @Override
    public void encode(RegistryFriendlyByteBuf buf, RegistryFriendlyByteBuf data) {
      buf.writeVarInt(data.readableBytes());
      buf.writeBytes(data, data.readerIndex(), data.readableBytes());
    }
  };

  public static <T extends AbstractContainerMenu> MenuType<T> create(IContainerFactory<T> factory) {
    return new ExtendedMenuType<T, RegistryFriendlyByteBuf>(factory::create, RAW);
  }
}
