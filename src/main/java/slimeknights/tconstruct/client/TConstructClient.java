package slimeknights.tconstruct.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import slimeknights.neo.neoforge.network.handling.IPayloadContext;
import slimeknights.neo.neoforge.network.registration.PayloadRegistrar;


import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import slimeknights.mantle.client.render.InventoryBlockEntityRenderer;
import slimeknights.neo.bus.api.EventPriority;
import slimeknights.neo.neoforge.client.event.AddClientReloadListenersEvent;
import slimeknights.neo.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
import slimeknights.neo.neoforge.client.event.RegisterItemModelsEvent;
import slimeknights.neo.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import slimeknights.neo.neoforge.client.event.RegisterSelectItemModelPropertyEvent;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfoLoader;
import slimeknights.tconstruct.library.client.materials.MaterialTooltipCache;
import slimeknights.tconstruct.library.client.model.DynamicTextureLoader;
import slimeknights.tconstruct.library.client.model.TinkerItemProperties;
import slimeknights.tconstruct.library.client.model.tools.MaterialItemModel;
import slimeknights.tconstruct.library.client.model.tools.ToolItemModel;
import slimeknights.tconstruct.library.client.modifiers.DyedModifierModel;
import slimeknights.tconstruct.library.client.modifiers.MaterialModifierModel;
import slimeknights.tconstruct.library.client.modifiers.ModifierIconManager;
import slimeknights.tconstruct.library.client.modifiers.ModifierModelManager;
import slimeknights.tconstruct.library.client.modifiers.ModifierModelManager.ModifierModelRegistrationEvent;
import slimeknights.tconstruct.library.client.modifiers.ModifierModelMapManager;
import slimeknights.tconstruct.library.client.modifiers.NormalModifierModel;
import slimeknights.tconstruct.library.client.modifiers.PotionModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.BannerModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.CompoundModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.ConditionalModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.MaterialHasFallbackModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.ModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.TraitModel;
import slimeknights.tconstruct.library.client.modifiers.model.TrimModifierModel;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tables.client.inventory.CraftingStationScreen;
import slimeknights.tconstruct.tables.client.inventory.ModifierWorktableScreen;
import slimeknights.tconstruct.tables.client.inventory.PartBuilderScreen;
import slimeknights.tconstruct.tables.client.inventory.TinkerChestScreen;
import slimeknights.tconstruct.tables.client.inventory.TinkerStationScreen;
import slimeknights.tconstruct.tools.TinkerModifiers;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.client.material.CombatFishingHookRenderer;
import slimeknights.tconstruct.tools.client.material.ThrownShurikenRenderer;
import slimeknights.tconstruct.tools.client.material.ThrownToolRenderer;

import static slimeknights.tconstruct.TConstruct.getResource;

/** Client entry point: registers item models, resource listeners, screens and renderers with Fabric. */
@SuppressWarnings({"rawtypes", "unchecked"})
public class TConstructClient implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    registerItemModels();
    registerModifierModels();
    registerResourceListeners();
    registerScreens();
    registerRenderers();
    TinkerFluidModels.register();
    installPacketHandlers();
    if (Boolean.getBoolean("tconstruct.autotest")) {
      DevAutoTest.init();
    }
    String mpRole = System.getProperty("tconstruct.mp");
    if (mpRole != null) {
      MpTest.init(mpRole);
    }
    TConstruct.LOG.info("Tinkers' Construct (Fabric Port) Client geladen");
  }

  /** Wires the client receivers that the PayloadRegistrar shim collected while the packets were registered */
  private static void installPacketHandlers() {
    for (PayloadRegistrar.ClientHandler handler : PayloadRegistrar.CLIENT_HANDLERS) {
      ClientPlayNetworking.registerGlobalReceiver(handler.type(), (payload, context) ->
        handler.handler().handle(payload, new ClientContext(context.player())));
    }
  }

  /** Context for packets received on the client */
  private record ClientContext(Player localPlayer) implements IPayloadContext {
    @Override
    public Player player() {
      return localPlayer;
    }

    @Override
    public PacketFlow flow() {
      return PacketFlow.CLIENTBOUND;
    }

    @Override
    public void reply(CustomPacketPayload payload) {
      ClientPlayNetworking.send(payload);
    }
  }

  private static void registerItemModels() {
    slimeknights.tconstruct.smeltery.client.render.TankItemFluidSpecialRenderer.register();
    slimeknights.tconstruct.smeltery.client.CopperCanFluidTint.register();
    slimeknights.tconstruct.world.WorldClientEvents.init();
    // every particle type needs a client provider since 26.4
    net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(slimeknights.tconstruct.shared.TinkerCommons.fluidParticle.get(), new slimeknights.tconstruct.shared.client.FluidParticle.Factory());
    var particles = net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance();
    particles.register(slimeknights.tconstruct.tools.TinkerTools.axeAttackParticle.get(), slimeknights.tconstruct.library.client.particle.AttackParticle.Factory::new);
    particles.register(slimeknights.tconstruct.tools.TinkerTools.hammerAttackParticle.get(), slimeknights.tconstruct.library.client.particle.AttackParticle.Factory::new);
    particles.register(slimeknights.tconstruct.tools.TinkerTools.bonkAttackParticle.get(), slimeknights.tconstruct.library.client.particle.AttackParticle.Factory::new);
    slimeknights.tconstruct.gadgets.GadgetClientEvents.init();
    slimeknights.mantle.client.book.BookRecipes.init();
    net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { slimeknights.tconstruct.library.client.recipe.ClientRecipeCache.clear(); slimeknights.tconstruct.library.utils.FuelUtil.clearClientTimes(); });
    slimeknights.tconstruct.library.client.book.TinkerBook.initBook();
    // armor texture loaders
    {
      var loader = slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier.LOADER;
      loader.register(getResource("fixed"), slimeknights.tconstruct.library.client.armor.texture.FixedArmorTextureSupplier.LOADER);
      loader.register(getResource("dyed"), slimeknights.tconstruct.library.client.armor.texture.DyedArmorTextureSupplier.LOADER);
      loader.register(getResource("first_present"), slimeknights.tconstruct.library.client.armor.texture.FirstArmorTextureSupplier.LOADER);
      loader.register(getResource("material"), slimeknights.tconstruct.library.client.armor.texture.MaterialArmorTextureSupplier.Material.LOADER);
      loader.register(getResource("persistent_data"), slimeknights.tconstruct.library.client.armor.texture.MaterialArmorTextureSupplier.PersistentData.LOADER);
      loader.register(getResource("trim"), slimeknights.tconstruct.library.client.armor.texture.TrimArmorTextureSupplier.LOADER);
      loader.register(getResource("material_has_fallback"), slimeknights.tconstruct.library.client.armor.texture.MaterialHasFallbackTextureSupplier.LOADER);
      loader.register(getResource("mossy"), slimeknights.tconstruct.library.client.armor.texture.MossyArmorTextureSupplier.LOADER);
    }
    new RegisterItemModelsEvent().register(MaterialItemModel.Unbaked.ID, MaterialItemModel.Unbaked.MAP_CODEC);
    new RegisterItemModelsEvent().register(ToolItemModel.Unbaked.ID, ToolItemModel.Unbaked.MAP_CODEC);
    // retextured items (tables, chests): without retexturing support they render as their plain base model, which has the default textures
    new RegisterItemModelsEvent().register(slimeknights.mantle.Mantle.getResource("retextured_item"),
      com.mojang.serialization.codecs.RecordCodecBuilder.<net.minecraft.client.renderer.item.CuboidItemModelWrapper.Unbaked>mapCodec(instance -> instance.group(
        net.minecraft.resources.Identifier.CODEC.fieldOf("model").forGetter(net.minecraft.client.renderer.item.CuboidItemModelWrapper.Unbaked::model)
      ).apply(instance, model -> new net.minecraft.client.renderer.item.CuboidItemModelWrapper.Unbaked(model, java.util.Optional.empty(), java.util.List.of()))));
    TinkerItemProperties.registerConditionalProperties(new RegisterConditionalItemModelPropertyEvent());
    TinkerItemProperties.registerRangeProperties(new RegisterRangeSelectItemModelPropertyEvent());
    TinkerItemProperties.registerSelectProperties(new RegisterSelectItemModelPropertyEvent());
  }

  private static void registerModifierModels() {
    // data driven modifier model types
    ModifierModel.LOADER.register(getResource("empty"), ModifierModel.EMPTY.getLoader());
    ModifierModel.LOADER.register(getResource("compound"), CompoundModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("conditional"), ConditionalModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("trait"), TraitModel.LOADER);
    ModifierModel.LOADER.register(getResource("basic"), NormalModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("dyed"), DyedModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("material"), MaterialModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("potion"), PotionModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("armor_trim"), TrimModifierModel.Armor.LOADER);
    ModifierModel.LOADER.register(getResource("custom_trim"), TrimModifierModel.Custom.LOADER);
    ModifierModel.LOADER.register(getResource("banner"), BannerModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("material_has_fallback"), MaterialHasFallbackModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("mossy"), slimeknights.tconstruct.tools.client.MossyModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("fluid"), slimeknights.tconstruct.library.client.modifiers.model.FluidModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("tank"), slimeknights.tconstruct.library.client.modifiers.model.TankModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("slimeskull"), slimeknights.tconstruct.tools.client.SlimeskullModifierModel.LOADER);

    // legacy modifier models, resolved by name when the model files are loaded
    TConstruct.MOD_EVENT_BUS.addListener(EventPriority.NORMAL, false, ModifierModelRegistrationEvent.class, event -> {
      event.registerModel(getResource("normal"), NormalModifierModel.UNBAKED_INSTANCE);
      event.registerModel(getResource("material"), MaterialModifierModel.UNBAKED_INSTANCE);
      event.registerModel(getResource("dyed"), DyedModifierModel.UNBAKED_INSTANCE);
      event.registerModel(getResource("potion"), PotionModifierModel.UNBAKED_INSTANCE);
      event.registerModel(getResource("overslime"), slimeknights.tconstruct.tools.client.OverslimeModifierModel.UNBAKED_INSTANCE);
      event.registerModel(getResource("trim"), slimeknights.tconstruct.library.client.modifiers.TrimModifierModel.UNBAKED_INSTANCE);
      event.registerModel(getResource("fluid"), slimeknights.tconstruct.library.client.modifiers.FluidModifierModel.UNBAKED_INSTANCE);
      event.registerModel(getResource("tank"), slimeknights.tconstruct.library.client.modifiers.TankModifierModel.UNBAKED_INSTANCE);
      event.registerModel(getResource("smashing_fluid"), new slimeknights.tconstruct.library.client.modifiers.FluidModifierModel.Unbaked(slimeknights.tconstruct.tools.modules.ranged.ammo.SmashingModule.TANK_HELPER));
    });
  }

  private static void registerResourceListeners() {
    AddClientReloadListenersEvent event = new AddClientReloadListenersEvent();
    DynamicTextureLoader.init(event);
    ModifierModelManager.init(event);
    event.addListener(getResource("modifier_model_maps"), ModifierModelMapManager.INSTANCE);
    MaterialTooltipCache.init();
    event.addListener(getResource("material_render_info"), MaterialRenderInfoLoader.INSTANCE);
    ModifierIconManager.onResourceManagerRegister(event);
    slimeknights.mantle.client.render.FaucetFluid.initialize(event);
    slimeknights.mantle.client.render.ChannelFluids.initialize(event);
    // block entity fluid cuboids (tanks, gauges, casting blocks, ...) and rendered items (tables, basins)
    event.addListener(slimeknights.mantle.Mantle.getResource("block_fluids"), slimeknights.mantle.client.render.FluidCuboid.REGISTRY);
    event.addListener(slimeknights.mantle.Mantle.getResource("render_items"), slimeknights.mantle.client.render.RenderItem.REGISTRY);
    event.addListener(slimeknights.mantle.Mantle.getResource("render_item_states"), slimeknights.mantle.client.render.RenderItem.STATE_REGISTRY);
    slimeknights.tconstruct.world.WorldClientEvents.addResourceListeners(event);
    event.addListener(slimeknights.mantle.Mantle.getResource("book_loader"), new slimeknights.mantle.client.book.BookLoader());
    slimeknights.tconstruct.library.client.armor.ArmorModelManager.init(event);
    event.addListener(getResource("trim_armor_texture_cache"), slimeknights.tconstruct.library.client.armor.texture.TrimArmorTextureSupplier.CACHE_INVALIDATOR);
  }

  private static void registerSmelteryScreens() {
    slimeknights.tconstruct.client.ClientRenderers.menu(slimeknights.tconstruct.smeltery.TinkerSmeltery.melterContainer.get(), slimeknights.tconstruct.smeltery.client.screen.MelterScreen::new);
    slimeknights.tconstruct.client.ClientRenderers.menu(slimeknights.tconstruct.smeltery.TinkerSmeltery.smelteryContainer.get(), slimeknights.tconstruct.smeltery.client.screen.HeatingStructureScreen::new);
    slimeknights.tconstruct.client.ClientRenderers.menu(slimeknights.tconstruct.smeltery.TinkerSmeltery.alloyerContainer.get(), slimeknights.tconstruct.smeltery.client.screen.AlloyerScreen::new);
  }

  private static void registerSmelteryRenderers() {
    var props = net.minecraft.world.level.block.state.properties.BlockStateProperties.class;
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(slimeknights.tconstruct.smeltery.TinkerSmeltery.tank.get(), slimeknights.tconstruct.smeltery.client.render.TankBlockEntityRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(slimeknights.tconstruct.smeltery.TinkerSmeltery.lantern.get(), slimeknights.tconstruct.smeltery.client.render.TankBlockEntityRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(slimeknights.tconstruct.smeltery.TinkerSmeltery.alloyer.get(), slimeknights.tconstruct.smeltery.client.render.TankBlockEntityRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(slimeknights.tconstruct.smeltery.TinkerSmeltery.faucet.get(), slimeknights.tconstruct.smeltery.client.render.FaucetBlockEntityRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(slimeknights.tconstruct.smeltery.TinkerSmeltery.channel.get(), slimeknights.tconstruct.smeltery.client.render.ChannelBlockEntityRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(slimeknights.tconstruct.smeltery.TinkerSmeltery.gauge.get(), slimeknights.tconstruct.smeltery.client.render.GaugeBlockEntityRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(slimeknights.tconstruct.smeltery.TinkerSmeltery.table.get(), slimeknights.tconstruct.smeltery.client.render.CastingBlockEntityRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(slimeknights.tconstruct.smeltery.TinkerSmeltery.basin.get(), slimeknights.tconstruct.smeltery.client.render.CastingBlockEntityRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(slimeknights.tconstruct.smeltery.TinkerSmeltery.proxyTank.get(), slimeknights.tconstruct.smeltery.client.render.ProxyTankBlockEntityRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity((net.minecraft.world.level.block.entity.BlockEntityType) slimeknights.tconstruct.smeltery.TinkerSmeltery.smeltery.get(), (BlockEntityRendererProvider) slimeknights.tconstruct.smeltery.client.render.HeatingStructureBlockEntityRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity((net.minecraft.world.level.block.entity.BlockEntityType) slimeknights.tconstruct.smeltery.TinkerSmeltery.foundry.get(), (BlockEntityRendererProvider) slimeknights.tconstruct.smeltery.client.render.HeatingStructureBlockEntityRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(slimeknights.tconstruct.smeltery.TinkerSmeltery.melter.get(), context -> new slimeknights.tconstruct.smeltery.client.render.TankInventoryBlockEntityRenderer<>(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, context));
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(slimeknights.tconstruct.smeltery.TinkerSmeltery.castingTank.get(), context -> new slimeknights.tconstruct.smeltery.client.render.TankInventoryBlockEntityRenderer<>(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, context));
  }

  private static void registerScreens() {
    registerSmelteryScreens();
    slimeknights.tconstruct.client.ClientRenderers.menu(TinkerTables.craftingStationContainer.get(), CraftingStationScreen::new);
    slimeknights.tconstruct.client.ClientRenderers.menu(TinkerTables.tinkerStationContainer.get(), TinkerStationScreen::new);
    slimeknights.tconstruct.client.ClientRenderers.menu(TinkerTables.partBuilderContainer.get(), PartBuilderScreen::new);
    slimeknights.tconstruct.client.ClientRenderers.menu(TinkerTables.modifierWorktableContainer.get(), ModifierWorktableScreen::new);
    slimeknights.tconstruct.client.ClientRenderers.menu(TinkerTables.tinkerChestContainer.get(), TinkerChestScreen::new);
  }

  private static void registerRenderers() {
    registerSmelteryRenderers();
    BlockEntityRendererProvider tableRenderer = InventoryBlockEntityRenderer::new;
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(TinkerTables.craftingStationTile.get(), tableRenderer);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(TinkerTables.tinkerStationTile.get(), tableRenderer);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(TinkerTables.modifierWorktableTile.get(), tableRenderer);
    slimeknights.tconstruct.client.ClientRenderers.blockEntity(TinkerTables.partBuilderTile.get(), tableRenderer);

    slimeknights.tconstruct.client.ClientRenderers.entity(TinkerTools.indestructibleItem.get(), ItemEntityRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.entity(TinkerTools.fishingHook.get(), CombatFishingHookRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.entity(TinkerTools.materialArrow.get(), ThrownToolRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.entity(TinkerModifiers.fluidSpitEntity.get(), slimeknights.tconstruct.tools.client.FluidEffectProjectileRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.entity(TinkerTools.thrownShuriken.get(), ThrownShurikenRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.entity(TinkerTools.thrownTool.get(), ThrownToolRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.entity(TinkerModifiers.fireball.get(), context -> new ThrownItemRenderer<>(context, 0.75f, true));
  }
}
