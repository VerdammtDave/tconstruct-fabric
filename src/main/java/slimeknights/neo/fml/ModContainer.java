package slimeknights.neo.fml;

import net.fabricmc.loader.api.FabricLoader;
import slimeknights.neo.fml.config.ModConfig;
import slimeknights.neo.neoforge.common.ModConfigSpec;

/** Emulation of FML's ModContainer: only config registration is supported. */
public class ModContainer {
  private final String modId;

  public ModContainer(String modId) {
    this.modId = modId;
  }

  public slimeknights.neo.bus.api.IEventBus getEventBus() {
    return slimeknights.mantle.Mantle.MOD_BUS;
  }

  public String getNamespace() {
    return modId;
  }

  public String getModId() {
    return modId;
  }

  /** Registers the config and immediately loads its values from config/&lt;modid&gt;-&lt;type&gt;.json */
  public void registerConfig(ModConfig.Type type, ModConfigSpec spec) {
    spec.load(FabricLoader.getInstance().getConfigDir().resolve(modId + "-" + type.name().toLowerCase(java.util.Locale.ROOT) + ".json"));
  }
}
