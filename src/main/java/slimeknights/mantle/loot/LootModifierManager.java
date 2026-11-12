package slimeknights.mantle.loot;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.recipe.helper.TagPreference;
import slimeknights.neo.bus.api.EventPriority;
import slimeknights.neo.neoforge.common.NeoForge;
import slimeknights.neo.neoforge.event.AddServerReloadListenersEvent;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.shared.TinkerMaterials;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Fabric replacement for NeoForge global loot modifiers. Loads {@code data/<ns>/loot_modifiers/*.json} and applies them to every loot roll
 * from the LootTable mixin. Supports the modifier types used by Tinkers: {@code mantle:add_entry} and {@code tconstruct:wither_bone}.
 */
public class LootModifierManager extends SimpleJsonResourceReloadListener<JsonElement> {
  public static final String FOLDER = "loot_modifiers";
  private static final Codec<JsonElement> JSON = Codec.PASSTHROUGH.xmap(d -> d.convert(JsonOps.INSTANCE).getValue(), j -> new Dynamic<>(JsonOps.INSTANCE, j));
  public static final LootModifierManager INSTANCE = new LootModifierManager();

  /** Condition on the generated loot, used by add entry post conditions */
  private interface LootPredicate {
    boolean test(List<ItemStack> loot, LootContext context);
  }

  /** A single loaded modifier */
  private interface Modifier {
    void apply(List<ItemStack> loot, LootContext context);
  }

  private volatile List<Modifier> modifiers = List.of();
  private HolderLookup.Provider lookup;

  private LootModifierManager() {
    super(JSON, FileToIdConverter.json(FOLDER));
  }

  public static void init() {
    NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, AddServerReloadListenersEvent.class,
      e -> e.addListener(Mantle.getResource("loot_modifiers"), INSTANCE, lookup -> INSTANCE.lookup = lookup));
  }

  /** Applies all loaded modifiers to the loot, in place */
  public void apply(List<ItemStack> loot, LootContext context) {
    for (Modifier modifier : modifiers) {
      try {
        modifier.apply(loot, context);
      } catch (RuntimeException e) {
        TConstruct.LOG.error("Failed to apply a loot modifier", e);
      }
    }
  }

  @Override
  protected void apply(Map<Identifier, JsonElement> jsons, ResourceManager manager, ProfilerFiller profiler) {
    RegistryOps<JsonElement> ops = lookup == null ? null : RegistryOps.create(JsonOps.INSTANCE, lookup);
    List<Modifier> loaded = new ArrayList<>();
    for (Map.Entry<Identifier, JsonElement> entry : jsons.entrySet()) {
      try {
        Modifier modifier = parse(GsonHelper.convertToJsonObject(entry.getValue(), entry.getKey().toString()), ops);
        if (modifier != null) {
          loaded.add(modifier);
        }
      } catch (RuntimeException e) {
        TConstruct.LOG.error("Failed to load loot modifier {}", entry.getKey(), e);
      }
    }
    this.modifiers = List.copyOf(loaded);
    TConstruct.LOG.info("Loaded {} loot modifiers", loaded.size());
  }

  /** Parses a single modifier file, returns null if it should be skipped */
  private static Modifier parse(JsonObject json, RegistryOps<JsonElement> ops) {
    String type = GsonHelper.getAsString(json, "type");
    List<LootItemCondition> conditions = new ArrayList<>();
    if (json.has("conditions")) {
      for (JsonElement element : GsonHelper.getAsJsonArray(json, "conditions")) {
        JsonObject condition = element.getAsJsonObject().deepCopy();
        // conditions use "condition" as the type key in the NeoForge format, vanilla now expects "type"
        if (condition.has("condition") && !condition.has("type")) {
          condition.add("type", condition.remove("condition"));
        }
        // the NeoForge loot table condition has no equivalent here, wither bones are checked by entity type
        conditions.add(LootItemCondition.DIRECT_CODEC.parse(ops, condition).getOrThrow());
      }
    }
    Modifier body;
    switch (type) {
      case "mantle:add_entry" -> body = parseAddEntry(json, ops);
      case "tconstruct:wither_bone" -> body = witherBone();
      default -> {
        TConstruct.LOG.warn("Unknown loot modifier type {}", type);
        return null;
      }
    }
    return (loot, context) -> {
      for (LootItemCondition condition : conditions) {
        if (!condition.test(context)) {
          return;
        }
      }
      body.apply(loot, context);
    };
  }

  private static Modifier parseAddEntry(JsonObject json, RegistryOps<JsonElement> ops) {
    // post conditions look at the generated loot
    List<LootPredicate> post = new ArrayList<>();
    if (json.has("post_conditions")) {
      for (JsonElement element : GsonHelper.getAsJsonArray(json, "post_conditions")) {
        post.add(parsePost(element.getAsJsonObject(), ops));
      }
    }
    List<LootItemFunction> functions = new ArrayList<>();
    if (json.has("functions")) {
      for (JsonElement element : GsonHelper.getAsJsonArray(json, "functions")) {
        functions.add(LootItemFunctions.DIRECT_CODEC.parse(ops, element).getOrThrow());
      }
    }
    JsonObject entryJson = GsonHelper.getAsJsonObject(json, "entry");
    TagKey<Item> preferenceTag = null;
    LootPoolEntryContainer entry = null;
    if ("mantle:tag_preference".equals(GsonHelper.getAsString(entryJson, "type"))) {
      preferenceTag = TagKey.create(Registries.ITEM, Identifier.parse(GsonHelper.getAsString(entryJson, "tag")));
    } else {
      entry = slimeknights.mantle.data.MantleCodecs.LOOT_ENTRY.parse(ops, entryJson).getOrThrow();
    }
    TagKey<Item> finalTag = preferenceTag;
    LootPoolEntryContainer finalEntry = entry;
    return (loot, context) -> {
      for (LootPredicate predicate : post) {
        if (!predicate.test(loot, context)) {
          return;
        }
      }
      Consumer<ItemStack> consumer = stack -> {
        for (LootItemFunction function : functions) {
          stack = function.apply(stack, context);
        }
        loot.add(stack);
      };
      if (finalTag != null) {
        TagPreference.getPreference(finalTag).ifPresent(item -> consumer.accept(new ItemStack(item)));
      } else {
        finalEntry.expand(context, generator -> generator.createItemStack(consumer, context));
      }
    };
  }

  /** Parses the post conditions {@code mantle:inverted} and {@code mantle:contains_item} */
  private static LootPredicate parsePost(JsonObject json, RegistryOps<JsonElement> ops) {
    String type = GsonHelper.getAsString(json, "type");
    switch (type) {
      case "mantle:inverted" -> {
        LootPredicate base = parsePost(GsonHelper.getAsJsonObject(json, "condition"), ops);
        return (loot, context) -> !base.test(loot, context);
      }
      case "mantle:contains_item" -> {
        int needed = GsonHelper.getAsInt(json, "needed", 1);
        JsonElement ingredient = json.get("ingredient");
        if (ingredient.isJsonPrimitive() && ingredient.getAsString().startsWith("#")) {
          TagKey<Item> tag = TagKey.create(Registries.ITEM, Identifier.parse(ingredient.getAsString().substring(1)));
          return (loot, context) -> count(loot, stack -> stack.is(tag)) >= needed;
        }
        net.minecraft.world.item.crafting.Ingredient parsed = net.minecraft.world.item.crafting.Ingredient.CODEC.parse(ops, ingredient).getOrThrow();
        return (loot, context) -> count(loot, parsed) >= needed;
      }
      default -> throw new IllegalArgumentException("Unknown loot modifier condition " + type);
    }
  }

  private static int count(List<ItemStack> loot, java.util.function.Predicate<ItemStack> predicate) {
    int total = 0;
    for (ItemStack stack : loot) {
      if (predicate.test(stack)) {
        total += stack.getCount();
      }
    }
    return total;
  }

  /** Replaces wither skeleton bones with necrotic bones and compacts the result into normal stacks */
  private static Modifier witherBone() {
    return (loot, context) -> {
      if (!(context.getOptional(LootContextParams.THIS_ENTITY) instanceof net.minecraft.world.entity.Entity e) || !"minecraft:wither_skeleton".equals(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString())) {
        return;
      }
      Item necrotic = TinkerMaterials.necroticBone.get();
      int bones = 0;
      for (int i = loot.size() - 1; i >= 0; i--) {
        ItemStack stack = loot.get(i);
        if (stack.is(Items.BONE) || stack.is(necrotic)) {
          bones += stack.getCount();
          loot.remove(i);
        }
      }
      int max = necrotic.getDefaultMaxStackSize();
      while (bones > 0) {
        int amount = Math.min(max, bones);
        loot.add(new ItemStack(necrotic, amount));
        bones -= amount;
      }
    };
  }
}
