package slimeknights.mantle;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import slimeknights.mantle.recipe.MantleRecipes;
import slimeknights.neo.bus.api.IEventBus;
import slimeknights.neo.bus.api.SimpleEventBus;
import slimeknights.neo.neoforge.common.conditions.NeoBuiltinConditions;

/** Central object for the Mantle subset. On Fabric there is no separate Mantle mod, TConstruct calls {@link #init()}. */
public class Mantle {
  public static final String modId = "mantle";
  public static final Logger logger = LogManager.getLogger("Mantle");
  /** Common tags use the common namespace. */
  public static final String COMMON = "c";

  /** Mod event bus replacement, only used for listeners that still target the NeoForge style bus */
  public static final IEventBus MOD_BUS = new SimpleEventBus();

  private static boolean initialized = false;

  private Mantle() {}

  /** Registers all Mantle content. Safe to call multiple times. */
  public static synchronized void init() {
    if (initialized) {
      return;
    }
    initialized = true;
    NeoBuiltinConditions.register();
    MantleRecipes.init(MOD_BUS);
    // loads the data in data/*/mantle/fluid_transfer (filling and emptying bottles and similar containers)
    slimeknights.mantle.fluid.transfer.FluidContainerTransferManager.INSTANCE.init();
  }

  /** Gets a resource location for Mantle. */
  public static Identifier getResource(String name) {
    return Identifier.fromNamespaceAndPath(modId, name);
  }

  /** Gets a resource location for the common namespace. */
  public static Identifier commonResource(String name) {
    return Identifier.fromNamespaceAndPath(COMMON, name);
  }

  /** Makes a translation key for the given name. */
  public static String makeDescriptionId(String base, String name) {
    return Util.makeDescriptionId(base, getResource(name));
  }

  /** Makes a translation text component for the given name. */
  public static MutableComponent makeComponent(String base, String name) {
    return Component.translatable(makeDescriptionId(base, name));
  }

  /** Makes a formatted translation text component for the given name. */
  public static MutableComponent makeComponent(String base, String name, Object... args) {
    return Component.translatable(makeDescriptionId(base, name), args);
  }
}
