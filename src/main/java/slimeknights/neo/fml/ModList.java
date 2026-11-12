package slimeknights.neo.fml;

import net.fabricmc.loader.api.FabricLoader;

/** Emulation of NeoForge's ModList on top of FabricLoader */
public final class ModList {
  private static final ModList INSTANCE = new ModList();

  private ModList() {}

  public static ModList get() {
    return INSTANCE;
  }

  /** Calls the consumer with a container for every loaded mod */
  public void forEachModContainer(java.util.function.BiConsumer<String, ModContainer> consumer) {
    for (net.fabricmc.loader.api.ModContainer mod : FabricLoader.getInstance().getAllMods()) {
      String id = mod.getMetadata().getId();
      consumer.accept(id, new ModContainer(id));
    }
  }

  public java.util.Optional<ModContainer> getModContainerById(String modId) {
    return FabricLoader.getInstance().isModLoaded(modId) ? java.util.Optional.of(new ModContainer(modId)) : java.util.Optional.empty();
  }

  public boolean isLoaded(String modId) {
    return FabricLoader.getInstance().isModLoaded(modId);
  }
}
