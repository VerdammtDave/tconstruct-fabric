package slimeknights.tconstruct;

import net.fabricmc.api.ModInitializer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import slimeknights.mantle.Mantle;
import slimeknights.neo.bus.api.IEventBus;
import slimeknights.neo.neoforge.capabilities.RegisterCapabilitiesEvent;
import slimeknights.neo.neoforge.common.NeoForge;
import slimeknights.neo.neoforge.event.entity.EntityAttributeModificationEvent;
import slimeknights.neo.neoforge.network.event.RegisterPayloadHandlersEvent;
import slimeknights.neo.neoforge.registries.RegistryEvents;
import slimeknights.neo.fml.event.lifecycle.FMLCommonSetupEvent;
import slimeknights.tconstruct.common.Sounds;
import slimeknights.tconstruct.common.TinkerModule;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.common.config.Config;
import slimeknights.tconstruct.common.network.TinkerNetwork;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.tools.definition.ToolDefinitionLoader;
import slimeknights.tconstruct.library.tools.layout.StationSlotLayoutLoader;
import slimeknights.tconstruct.shared.TinkerAttributes;
import slimeknights.tconstruct.shared.TinkerCommons;
import slimeknights.tconstruct.shared.TinkerEffects;
import slimeknights.tconstruct.shared.TinkerMaterials;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tools.TinkerModifiers;
import slimeknights.tconstruct.tools.TinkerToolParts;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.logic.DoubleJumpHandler;
import slimeknights.tconstruct.tools.logic.InteractionHandler;
import slimeknights.tconstruct.tools.logic.ModifierEvents;
import slimeknights.tconstruct.tools.logic.ToolEvents;
import slimeknights.tconstruct.library.tools.capability.TinkerDataCapability.ComputableDataKey;
import slimeknights.tconstruct.library.tools.capability.TinkerDataCapability.TinkerDataKey;
import slimeknights.tconstruct.library.utils.Util;

import java.util.Locale;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Fabric entry point of the Tinkers' Construct port. The static helpers match the original class, since the whole
 * code base uses them. Module initialization order is explicit, see {@link #onInitialize()}.
 */
public class TConstruct implements ModInitializer {
  public static final String MOD_ID = "tconstruct";
  public static final Logger LOG = LogManager.getLogger(MOD_ID);
  public static final Random RANDOM = new Random();
  /** Replacement for the NeoForge mod event bus */
  public static final IEventBus MOD_EVENT_BUS = Mantle.MOD_BUS;

  /* Instance of this mod, used for grabbing prototype fields */
  public static TConstruct instance;

  @Override
  public void onInitialize() {
    instance = this;
    // Mantle subset (conditions, ingredients, recipe types) must be registered first
    Mantle.init();
    slimeknights.mantle.loot.MantleLoot.init();
    slimeknights.tconstruct.common.TinkerDispenserBehaviors.init();
    TinkerMaterials.registerPredicates();
    slimeknights.tconstruct.world.worldgen.WorldgenRegistry.init();

    Config.init();
    MaterialRegistry.init();

    // initialize modules, done this way rather than with annotations to give us control over the order
    IEventBus bus = MOD_EVENT_BUS;
    bus.register(Sounds.class);
    bus.register(new slimeknights.tconstruct.shared.TinkerIngredients());
    bus.register(new TinkerCommons());
    new TinkerEffects();
    bus.register(new TinkerMaterials());
    bus.register(new TinkerAttributes());
    bus.register(new TinkerTables());
    bus.register(new TinkerModifiers());
    bus.register(new TinkerTools());
    bus.register(new slimeknights.tconstruct.smeltery.TinkerSmeltery());
    bus.register(new slimeknights.tconstruct.fluids.TinkerFluids());
    bus.register(new slimeknights.tconstruct.world.TinkerWorld());
    bus.register(new slimeknights.tconstruct.gadgets.TinkerGadgets());
    // classes that are only referenced by the modules above still need their static registrations to exist before the events fire
    forceLoad(TinkerToolParts.class);

    // init deferred registers
    TinkerModule.initRegisters();
    NeoForge.EVENT_BUS.register(ToolEvents.class);
    NeoForge.EVENT_BUS.register(ModifierEvents.class);
    NeoForge.EVENT_BUS.register(InteractionHandler.class);
    NeoForge.EVENT_BUS.register(DoubleJumpHandler.class);

    TinkerNetwork.setup();
    TinkerTags.init();

    // fill the registries, then run the setup phase
    RegistryEvents.fireAll(bus);
    TinkerNetwork.registerPackets(new RegisterPayloadHandlersEvent());
    slimeknights.tconstruct.common.BlockEntityTypeHelper.applySigns();
    slimeknights.tconstruct.world.TinkerWorld.setupFlammability();
    slimeknights.tconstruct.world.TinkerWorld.setupStripping();
    slimeknights.tconstruct.world.TinkerWorld.setupCompost();
    slimeknights.tconstruct.world.TinkerWorld.setupEntities();
    slimeknights.tconstruct.gadgets.TinkerGadgets.setup();
    slimeknights.tconstruct.world.worldgen.WorldgenBiomes.init();
    bus.post(new EntityAttributeModificationEvent());
    ToolDefinitionLoader.init();
    StationSlotLayoutLoader.init();
    bus.post(new FMLCommonSetupEvent());
    // capability providers are added to the bus during the setup phase, so they must be collected after it
    bus.post(new RegisterCapabilitiesEvent());

    // data pack listeners (materials, modifiers, tool definitions, slot layouts, ...) register themselves in response to this event
    NeoForge.EVENT_BUS.post(new slimeknights.neo.neoforge.event.AddServerReloadListenersEvent());
    FabricHooks.register();
    if (Boolean.getBoolean("tconstruct.mptest")) {
      slimeknights.tconstruct.common.MpServerTest.init();
    }
    slimeknights.tconstruct.gadgets.TinkerGadgets.init();
    if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("craftingtweaks")) {
      slimeknights.tconstruct.plugin.craftingtweaks.CraftingTweaksPlugin.onConstruct();
    }
    // tools with a tank are fluid containers for the fluid interaction of the smeltery and buckets
    for (net.minecraft.world.item.Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
      if (item instanceof slimeknights.tconstruct.library.tools.item.ModifiableItem) {
        slimeknights.neo.neoforge.capabilities.FluidCapabilities.registerItem(item, stack -> {
          Object cap = new slimeknights.tconstruct.library.tools.capability.ToolCapabilityProvider(stack).getCapability(slimeknights.tconstruct.library.tools.capability.fluid.ToolFluidCapability.FLUID_ITEM, null);
          return cap instanceof slimeknights.neo.neoforge.fluids.capability.IFluidHandlerItem handler ? handler : null;
        });
      }
    }
    LOG.info("Tinkers' Construct (Fabric Port) geladen");
  }

  /** Loads a class so its static initializers (registrations) run */
  private static void forceLoad(Class<?> clazz) {
    try {
      Class.forName(clazz.getName(), true, clazz.getClassLoader());
    } catch (ClassNotFoundException e) {
      throw new IllegalStateException(e);
    }
  }

  /* Utils */

  /** Gets a resource location for Tinkers */
  public static Identifier getResource(String name) {
    return Identifier.fromNamespaceAndPath(MOD_ID, name);
  }

  /** Gets a data key for the capability, mainly used for modifier markers */
  public static <T> TinkerDataKey<T> createKey(String name) {
    return TinkerDataKey.of(getResource(name));
  }

  /** Gets a data key for the capability, mainly used for modifier markers */
  public static <T> ComputableDataKey<T> createKey(String name, Supplier<T> constructor) {
    return ComputableDataKey.of(getResource(name), constructor);
  }

  /** Returns the given Resource prefixed with tinkers resource location. */
  public static String resourceString(String res) {
    return String.format("%s:%s", MOD_ID, res);
  }

  /** Prefixes the given unlocalized name with tinkers prefix. */
  public static String prefix(String name) {
    return MOD_ID + "." + name.toLowerCase(Locale.US);
  }

  /** Makes a Tinker's description ID */
  public static String makeDescriptionId(String type, String name) {
    return type + "." + MOD_ID + "." + name;
  }

  /** Makes a translation key for the given name */
  public static String makeTranslationKey(String base, String name) {
    return Util.makeTranslationKey(base, getResource(name));
  }

  /** Makes a translation text component for the given name */
  public static MutableComponent makeTranslation(String base, String name) {
    return Component.translatable(makeTranslationKey(base, name));
  }

  /** Makes a translation text component for the given name */
  public static MutableComponent makeTranslation(String base, String name, Object... arguments) {
    return Component.translatable(makeTranslationKey(base, name), arguments);
  }

  /**
   * Called in the constructor of internal classes that addons wrongly extend. Kept for source compatibility.
   */
  public static void sealTinkersClass(Object self, String base, String solution) {
    String name = self.getClass().getName();
    if (!name.startsWith("slimeknights.tconstruct.")) {
      throw new IllegalStateException(base + " being extended from invalid package " + name + ". " + solution);
    }
  }
}
