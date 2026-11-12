package slimeknights.mantle.fluid.transfer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.JsonOps;
import lombok.Setter;
import lombok.extern.log4j.Log4j2;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import slimeknights.neo.neoforge.common.NeoForge;
import slimeknights.neo.neoforge.common.conditions.ICondition;
import slimeknights.neo.neoforge.common.conditions.ICondition.IContext;
import slimeknights.neo.neoforge.event.AddServerReloadListenersEvent;
import slimeknights.neo.neoforge.event.OnDatapackSyncEvent;
import slimeknights.neo.bus.api.EventPriority;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.data.gson.GenericRegisteredSerializer;
import slimeknights.mantle.util.JsonHelper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/** Logic for filling and emptying fluid containers that are not fluid handlers */
@Log4j2
public class FluidContainerTransferManager extends SimpleJsonResourceReloadListener<JsonElement> {
  /** Map of all modifier types that are expected to load in data packs */
  public static final GenericRegisteredSerializer<IFluidContainerTransfer> TRANSFER_LOADERS = new GenericRegisteredSerializer<>();
  /** Folder for saving the logic */
  public static final String FOLDER = "mantle/fluid_transfer";
  /** GSON instance */
  public static final Gson GSON = (new GsonBuilder())
    .registerTypeAdapter(Identifier.class, slimeknights.mantle.data.gson.IdentifierSerializer.resourceLocation(slimeknights.mantle.Mantle.modId))
    .registerTypeHierarchyAdapter(IFluidContainerTransfer.class, TRANSFER_LOADERS)
    .setPrettyPrinting()
    .disableHtmlEscaping()
    .create();
  static {
    TRANSFER_LOADERS.registerDeserializer(EmptyFluidContainerTransfer.ID, EmptyFluidContainerTransfer.DESERIALIZER);
    TRANSFER_LOADERS.registerDeserializer(EmptyFluidWithNBTTransfer.ID, EmptyFluidWithNBTTransfer.DESERIALIZER);
    TRANSFER_LOADERS.registerDeserializer(EmptyPotionTransfer.ID, (json, type, context) -> EmptyPotionTransfer.DESERIALIZER.deserialize(json.getAsJsonObject()));
    TRANSFER_LOADERS.registerDeserializer(FillFluidContainerTransfer.ID, FillFluidContainerTransfer.DESERIALIZER);
    TRANSFER_LOADERS.registerDeserializer(FillFluidWithNBTTransfer.ID, FillFluidWithNBTTransfer.DESERIALIZER);
  }
  /** Singleton instance of the manager */
  public static final FluidContainerTransferManager INSTANCE = new FluidContainerTransferManager();

  /** List of loaded transfer logic, only exists serverside */
  private List<IFluidContainerTransfer> transfers = Collections.emptyList();

  /** Set of all items that match a recipe, exists on both sides */
  @Setter @Nullable
  private Set<Item> containerItems = Collections.emptySet();

  /** Condition context for tags */
  private IContext context = IContext.EMPTY;

  private FluidContainerTransferManager() {
    super(JsonHelper.JSON_ELEMENT_CODEC, FileToIdConverter.json(FOLDER));
  }

  /** Lazily initializes the set of container items */
  protected Set<Item> getContainerItems() {
    if (this.containerItems == null) {
      List<Item> builder = new ArrayList<>();
      Consumer<Item> consumer = builder::add;
      for (IFluidContainerTransfer transfer : transfers) {
        transfer.addRepresentativeItems(consumer);
      }
      this.containerItems = Set.copyOf(builder);
    }
    return this.containerItems;
  }

  /** For internal use only */
  public void init() {
    NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, AddServerReloadListenersEvent.class, e -> {
      e.addListener(Mantle.getResource("fluid_container_transfer"), this);
      this.context = e.getConditionContext();
    });
    NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, OnDatapackSyncEvent.class, e -> {
      FluidContainerTransferPacket packet = new FluidContainerTransferPacket(this.getContainerItems());
      // the transfer data is only needed by clients that open the smeltery screens, it is synced with the other data in the network layer
    });
  }

  /** Loads transfer from JSON */
  @Nullable
  private IFluidContainerTransfer loadFluidTransfer(Identifier key, JsonObject json) {
    try {
      if (conditionsMatch(json)) {
        return GSON.fromJson(json, IFluidContainerTransfer.class);
      }
    } catch (JsonSyntaxException e) {
      log.error("Failed to load fluid container transfer info from {}", key, e);
    }
    return null;
  }

  /** Checks NeoForge 26 condition arrays on this transfer JSON. */
  private boolean conditionsMatch(JsonObject json) {
    JsonElement conditions = json.has("neoforge:conditions") ? json.get("neoforge:conditions") : json.get("conditions");
    if (conditions == null) {
      return true;
    }
    return ICondition.LIST_CODEC.parse(JsonOps.INSTANCE, conditions)
      .getOrThrow(JsonSyntaxException::new)
      .stream()
      .allMatch(condition -> condition.test(context));
  }
  @Override
  protected void apply(Map<Identifier,JsonElement> splashList, ResourceManager manager, ProfilerFiller profiler) {
    long time = System.nanoTime();
    this.transfers = splashList.entrySet().stream()
                               .map(entry -> loadFluidTransfer(entry.getKey(), entry.getValue().getAsJsonObject()))
                               .filter(Objects::nonNull)
                               .toList();
    this.containerItems = null;
    log.info("Loaded {} dynamic modifiers in {} ms", transfers.size(), (System.nanoTime() - time) / 1000000f);
  }

  /**
   * Checks if the given stack could possibly match, used client side to determine if the fluid transfer falls back to opening the UI
   * @param item  Item to check
   * @return  True if a match is possible, basically just checks item ID
   */
  public boolean mayHaveTransfer(ItemLike item) {
    return getContainerItems().contains(item.asItem());
  }

  /**
   * Checks if the given stack could possibly match, used client side to determine if the fluid transfer falls back to opening the UI
   * @param stack  Stack to check
   * @return  True if a match is possible, basically just checks item ID
   */
  public boolean mayHaveTransfer(ItemStack stack) {
    return getContainerItems().contains(stack.getItem());
  }

  /** Fluid inside a filled container and the item left over after emptying it */
  public record ContainedFluid(FluidStack fluid, ItemStack remainder) {}

  /** Finds out which fluid a filled container item holds, through the transfers that empty it or the transfers that fill it. Null if it is not a known filled container */
  @Nullable
  public ContainedFluid getContainedFluid(ItemStack stack) {
    if (!mayHaveTransfer(stack) && !getResultItems().contains(stack.getItem())) {
      return null;
    }
    for (IFluidContainerTransfer transfer : transfers) {
      if (transfer instanceof EmptyFluidContainerTransfer empty && empty.matches(stack, FluidStack.EMPTY)) {
        return new ContainedFluid(empty.containedFluid(stack), empty.remainingItem(stack));
      }
      if (transfer instanceof FillFluidContainerTransfer fill && fill.isFilledContainer(stack)) {
        return new ContainedFluid(fill.filledFluid(), fill.emptiedItem());
      }
    }
    return null;
  }

  /** Items that filling transfers create */
  private java.util.Set<Item> getResultItems() {
    java.util.Set<Item> items = new java.util.HashSet<>();
    for (IFluidContainerTransfer transfer : transfers) {
      if (transfer instanceof FillFluidContainerTransfer fill) {
        items.add(fill.resultItem());
      }
    }
    return items;
  }

  /** Gets the transfer for the given item and fluid, or null if its not a valid item and fluid */
  @Nullable
  public IFluidContainerTransfer getTransfer(ItemStack stack, FluidStack fluid) {
    for (IFluidContainerTransfer transfer : transfers) {
      if (transfer.matches(stack, fluid)) {
        return transfer;
      }
    }
    return null;
  }
}
