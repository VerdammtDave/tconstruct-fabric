package slimeknights.tconstruct.gadgets;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.phys.Vec3;
import slimeknights.mantle.registration.object.EnumObject;
import slimeknights.neo.neoforge.registries.DeferredHolder;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.TinkerModule;
import slimeknights.tconstruct.library.utils.SlimeBounceHandler;
import slimeknights.tconstruct.shared.block.SlimeType;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import slimeknights.mantle.registration.object.ItemObject;
import slimeknights.tconstruct.gadgets.block.FoodCakeBlock;
import slimeknights.tconstruct.gadgets.block.FoodCakeBlock.EffectCombination;
import slimeknights.tconstruct.gadgets.block.InvertedCakeBlock;
import slimeknights.tconstruct.gadgets.block.PunjiBlock;
import slimeknights.tconstruct.gadgets.entity.DispenseFancyArmorStand;
import slimeknights.tconstruct.gadgets.entity.EFLNEntity;
import slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity;
import slimeknights.tconstruct.gadgets.entity.FancyItemFrameEntity;
import slimeknights.tconstruct.gadgets.entity.FrameType;
import slimeknights.tconstruct.gadgets.entity.GlowballEntity;
import slimeknights.tconstruct.gadgets.entity.shuriken.FlintShurikenEntity;
import slimeknights.tconstruct.gadgets.entity.shuriken.QuartzShurikenEntity;
import slimeknights.tconstruct.gadgets.item.EFLNItem;
import slimeknights.tconstruct.gadgets.item.FancyArmorStandItem;
import slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity.StandType;
import slimeknights.tconstruct.gadgets.item.FancyItemFrameItem;
import slimeknights.tconstruct.gadgets.item.GlowBallItem;
import slimeknights.tconstruct.gadgets.item.PiggyBackPackItem;
import slimeknights.tconstruct.gadgets.item.ShootProjectileDispenserBehavior;
import slimeknights.tconstruct.gadgets.item.ShurikenItem;
import slimeknights.tconstruct.shared.TinkerFood;
import slimeknights.tconstruct.world.block.FoliageType;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;

/**
 * Slime boots and the slime sling, known from Tinkers' Construct 2. The boots stop fall damage and bounce the wearer,
 * the sling flings the player away from the block they aim at.
 */
@SuppressWarnings("unused")
public final class TinkerGadgets extends TinkerModule {
  /** Creative tab for the gadgets */
  public static final DeferredHolder<CreativeModeTab, CreativeModeTab> tabGadgets = CREATIVE_TABS.register(
    "gadgets", () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0).title(TConstruct.makeTranslation("itemGroup", "gadgets"))
                                    .icon(() -> new ItemStack(TinkerGadgets.slimeBoots.get(SlimeType.EARTH)))
                                    .displayItems((params, output) -> {
                                      output.accept(TinkerGadgets.punji);
                                      TinkerGadgets.itemFrame.values().forEach(output::accept);
                                      TinkerGadgets.armorStand.values().forEach(output::accept);
                                      output.accept(TinkerGadgets.piggyBackpack);
                                      TinkerGadgets.cake.values().forEach(output::accept);
                                      output.accept(TinkerGadgets.magmaCake);
                                      output.accept(TinkerGadgets.glowBall);
                                      output.accept(TinkerGadgets.efln);
                                      output.accept(TinkerGadgets.quartzShuriken);
                                      output.accept(TinkerGadgets.flintShuriken);
                                      TinkerGadgets.slimeBoots.values().forEach(output::accept);
                                      TinkerGadgets.slimeSling.values().forEach(output::accept);
                                    })
                                    .build());

  /** Asset of the worn boots model, tinted through the dyed color of the item */
  private static final ResourceKey<EquipmentAsset> SLIME_BOOTS_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, TConstruct.getResource("slime_boots"));

  public static final EnumObject<SlimeType, Item> slimeBoots = ITEMS.registerEnum(SlimeType.values(), "slime_boots", type -> new Item(
    itemProps().stacksTo(1)
               .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.FEET).setAsset(SLIME_BOOTS_ASSET).build())
               .component(DataComponents.DYED_COLOR, new DyedItemColor(type.getColor()))));
  public static final EnumObject<SlimeType, Item> slimeSling = ITEMS.registerEnum(SlimeType.values(), "slimesling", type -> new SlimeSlingItem(unstackableProps()));


  /* Blocks */
  public static final ItemObject<PunjiBlock> punji = BLOCKS.register("punji", () -> new PunjiBlock(builder(MapColor.PLANT, BlockSoundSets.GRASS).strength(3.0F).speedFactor(0.4F).noOcclusion().pushReaction(PushReaction.POPPED)), TOOLTIP_BLOCK_ITEM);

  /* Items */
  public static final ItemObject<PiggyBackPackItem> piggyBackpack = ITEMS.register("piggy_backpack", () -> new PiggyBackPackItem(itemProps().stacksTo(16).equippable(EquipmentSlot.CHEST)));
  public static final EnumObject<FrameType, FancyItemFrameItem> itemFrame = ITEMS.registerEnum(FrameType.values(), "item_frame", type -> new FancyItemFrameItem(itemProps(), (world, pos, dir) -> new FancyItemFrameEntity(world, pos, dir, type)));
  public static final EnumObject<StandType, FancyArmorStandItem> armorStand = ITEMS.registerEnum(StandType.values(), "armor_stand", type -> new FancyArmorStandItem(itemProps().stacksTo(16), type));
  public static final EnumObject<FrameType, Block> itemFrameModel = BLOCKS.registerEnumNoItem(FrameType.values(), "item_frame_model", type -> new Block(builder(BlockSoundSets.GLASS).noOcclusion()));
  public static final EnumObject<FrameType, Block> itemFrameMapModel = BLOCKS.registerEnumNoItem(FrameType.values(), "item_frame_map_model", type -> new Block(builder(BlockSoundSets.GLASS).noOcclusion()));

  // throwballs and shurikens
  public static final ItemObject<GlowBallItem> glowBall = ITEMS.register("glow_ball", () -> new GlowBallItem(itemProps().stacksTo(16)));
  public static final ItemObject<EFLNItem> efln = ITEMS.register("efln_ball", () -> new EFLNItem(itemProps().stacksTo(16)));
  public static final ItemObject<ShurikenItem> quartzShuriken = ITEMS.register("quartz_shuriken", () -> new ShurikenItem(itemProps().stacksTo(16), QuartzShurikenEntity::new));
  public static final ItemObject<ShurikenItem> flintShuriken = ITEMS.register("flint_shuriken", () -> new ShurikenItem(itemProps().stacksTo(16), FlintShurikenEntity::new));

  private static java.util.List<FoodCakeBlock.FoodEffect> getCakeEffects(FoliageType type) {
    return switch (type) {
      case EARTH -> java.util.List.of(new FoodCakeBlock.FoodEffect(() -> new net.minecraft.world.effect.MobEffectInstance(slimeknights.tconstruct.shared.TinkerEffects.holder(slimeknights.tconstruct.shared.TinkerEffects.bouncy), 30 * 20, 0), 1.0f));
      case SKY   -> java.util.List.of(new FoodCakeBlock.FoodEffect(() -> new net.minecraft.world.effect.MobEffectInstance(slimeknights.tconstruct.shared.TinkerEffects.holder(slimeknights.tconstruct.shared.TinkerEffects.doubleJump), 30 * 20, 0), 1.0f));
      case ICHOR -> java.util.List.of(new FoodCakeBlock.FoodEffect(() -> new net.minecraft.world.effect.MobEffectInstance(slimeknights.tconstruct.shared.TinkerEffects.holder(slimeknights.tconstruct.shared.TinkerEffects.antigravity), 30 * 20, 0), 1.0f));
      case ENDER -> java.util.List.of(new FoodCakeBlock.FoodEffect(() -> new net.minecraft.world.effect.MobEffectInstance(slimeknights.tconstruct.shared.TinkerEffects.holder(slimeknights.tconstruct.shared.TinkerEffects.returning), 30 * 20, 0), 1.0f));
      case BLOOD -> java.util.List.of(new FoodCakeBlock.FoodEffect(() -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 3 * 50, 0), 1.0f));
    };
  }

  private static BlockBehaviour.Properties cakeProps() {
    return builder(BlockSoundSets.WOOL).forceSolidOn().strength(0.5F).sound(BlockSoundSets.WOOL).pushReaction(PushReaction.POPPED);
  }

  // foods
  public static final EnumObject<FoliageType, FoodCakeBlock> cake = BLOCKS.registerEnum(FoliageType.values(), "cake", type -> {
    if (type == FoliageType.ICHOR) {
      return new InvertedCakeBlock(cakeProps(), TinkerFood.ICHOR_CAKE, EffectCombination.BLOCK, getCakeEffects(type));
    }
    return new FoodCakeBlock(cakeProps(), TinkerFood.getCake(type), type == FoliageType.ENDER ? EffectCombination.ADD : EffectCombination.BLOCK, getCakeEffects(type));
  }, UNSTACKABLE_BLOCK_ITEM);
  public static final ItemObject<FoodCakeBlock> magmaCake = BLOCKS.register("magma_cake", () -> new FoodCakeBlock(cakeProps(), TinkerFood.MAGMA_CAKE, EffectCombination.BLOCK,
    java.util.List.of(new FoodCakeBlock.FoodEffect(() -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 30 * 20, 0), 1.0f))), UNSTACKABLE_BLOCK_ITEM);

  /* Entities */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public static final DeferredHolder<EntityType<?>, EntityType<FancyItemFrameEntity>> itemFrameEntity = (DeferredHolder) ENTITIES.register("item_frame", () ->
    EntityType.Builder.<FancyItemFrameEntity>of(FancyItemFrameEntity::new, MobCategory.MISC).noLootTable().sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(Integer.MAX_VALUE));
  @SuppressWarnings({"unchecked", "rawtypes"})
  public static final DeferredHolder<EntityType<?>, EntityType<FancyArmorStandEntity>> armorStandEntity = (DeferredHolder) ENTITIES.register("armor_stand", () ->
    EntityType.Builder.of(FancyArmorStandEntity::new, MobCategory.MISC).sized(0.5F, 1.975F).clientTrackingRange(10));
  @SuppressWarnings({"unchecked", "rawtypes"})
  public static final DeferredHolder<EntityType<?>, EntityType<GlowballEntity>> glowBallEntity = (DeferredHolder) ENTITIES.register("glow_ball", () ->
    EntityType.Builder.<GlowballEntity>of(GlowballEntity::new, MobCategory.MISC).noLootTable().sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10));
  @SuppressWarnings({"unchecked", "rawtypes"})
  public static final DeferredHolder<EntityType<?>, EntityType<EFLNEntity>> eflnEntity = (DeferredHolder) ENTITIES.register("efln_ball", () ->
    EntityType.Builder.<EFLNEntity>of(EFLNEntity::new, MobCategory.MISC).noLootTable().sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10));
  @SuppressWarnings({"unchecked", "rawtypes"})
  public static final DeferredHolder<EntityType<?>, EntityType<QuartzShurikenEntity>> quartzShurikenEntity = (DeferredHolder) ENTITIES.register("quartz_shuriken", () ->
    EntityType.Builder.<QuartzShurikenEntity>of(QuartzShurikenEntity::new, MobCategory.MISC).noLootTable().sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10));
  @SuppressWarnings({"unchecked", "rawtypes"})
  public static final DeferredHolder<EntityType<?>, EntityType<FlintShurikenEntity>> flintShurikenEntity = (DeferredHolder) ENTITIES.register("flint_shuriken", () ->
    EntityType.Builder.<FlintShurikenEntity>of(FlintShurikenEntity::new, MobCategory.MISC).noLootTable().sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10));

  /* Effects */
  public static final DeferredHolder<net.minecraft.world.effect.MobEffect, PiggyBackPackItem.CarryPotionEffect> carryEffect = MOB_EFFECTS.register("carry", PiggyBackPackItem.CarryPotionEffect::new);

  /** Setup after registration: compost, dispenser behaviors and default attributes */
  public static void setup() {
    // compostable through the data component, the cakes always add a level
    net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents.MODIFY.register(context -> {
      java.util.function.Consumer<Item> compost = item -> context.modify(item, builder ->
        builder.set(DataComponents.COMPOSTABLE, new net.minecraft.world.item.component.Compostable(
          ResourceKey.create(net.minecraft.core.registries.Registries.CONTEXT_INT_PROVIDER, net.minecraft.resources.Identifier.withDefaultNamespace("compostable/always_add_one")))));
      cake.forEach(block -> compost.accept(block.asItem()));
      compost.accept(magmaCake.get().asItem());
    });
    DispenserBlock.registerBehavior(glowBall, new ShootProjectileDispenserBehavior(glowBallEntity.get()));
    DispenserBlock.registerBehavior(efln, new ShootProjectileDispenserBehavior(eflnEntity.get()));
    DispenserBlock.registerBehavior(flintShuriken, new ShootProjectileDispenserBehavior(flintShurikenEntity.get()));
    DispenserBlock.registerBehavior(quartzShuriken, new ShootProjectileDispenserBehavior(quartzShurikenEntity.get()));
    armorStand.forEach((type, item) -> DispenserBlock.registerBehavior(item, new DispenseFancyArmorStand(type)));
    net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(armorStandEntity.get(), LivingEntity.createLivingAttributes());
  }

  /** Highest fall distance of every player since they left the ground, the vanilla value is already reset when the landing is detected */
  private static final Map<UUID, Float> FALL_DISTANCE = new HashMap<>();

  /** Checks if the stack is one of the slime boots */
  public static boolean isSlimeBoots(ItemStack stack) {
    return !stack.isEmpty() && slimeBoots.values().contains(stack.getItem());
  }

  /** Registers the events of the boots */
  public static void init() {
    // wearing the boots removes fall damage, unless sneaking
    ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
      if (source.is(DamageTypeTags.IS_FALL) && !entity.isShiftKeyDown() && isSlimeBoots(entity.getItemBySlot(EquipmentSlot.FEET))) {
        return false;
      }
      return true;
    });
    // landing on the ground bounces the wearer back up
    ServerTickEvents.END_SERVER_TICK.register(server -> {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
        UUID id = player.getUUID();
        if (!isSlimeBoots(player.getItemBySlot(EquipmentSlot.FEET))) {
          FALL_DISTANCE.remove(id);
          continue;
        }
        if (!player.onGround()) {
          FALL_DISTANCE.merge(id, (float) player.fallDistance, Math::max);
          continue;
        }
        Float fell = FALL_DISTANCE.remove(id);
        if (fell != null && fell > 2 && !player.isShiftKeyDown()) {
          bounce(player, fell);
        }
      }
    });
  }

  /** Throws the player up again after landing */
  private static void bounce(ServerPlayer player, float fallDistance) {
    Vec3 motion = player.getDeltaMovement();
    // speed of the fall, a bit less so the bounce dies out
    double up = Math.min(1.9, 0.9 * Math.sqrt(0.16 * fallDistance));
    Vec3 bounce = new Vec3(motion.x, up, motion.z);
    player.setDeltaMovement(bounce);
    ((slimeknights.tconstruct.mixin.EntityInvoker) player).tconstruct$markHurt();
    player.fallDistance = 0;
    SlimeBounceHandler.addBounceHandler(player, bounce);
    player.level().playSound(null, player.getX(), player.getY(), player.getZ(), net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("block.slime_block.fall")), SoundSource.PLAYERS, 1.0f, 1.0f);
  }
}
