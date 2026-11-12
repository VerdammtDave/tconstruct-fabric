package slimeknights.tconstruct.world.client;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.object.skull.PiglinHeadModel;
import net.minecraft.client.model.object.skull.SkullModel;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.SkullBlock;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.tools.client.SlimeskullArmorModel;
import slimeknights.tconstruct.tools.data.material.MaterialIds;
import slimeknights.tconstruct.world.TinkerHeadType;

import java.util.EnumMap;
import java.util.Map;

/** Client side registration of the Tinkers head blocks: model layers, textures and the lookups used by the skull renderer mixin */
public final class HeadClient {
  private HeadClient() {}

  /** Texture of each head type */
  private static final Map<TinkerHeadType,Identifier> TEXTURES = new EnumMap<>(TinkerHeadType.class);

  /** Registers the model layers and the textures */
  public static void init() {
    LayerDefinition normalHead = SkullModel.createMobHeadLayer();
    LayerDefinition customHead = SkullModelHelper.createHeadLayer(0, 0, 32, 16);
    LayerDefinition headOverlayCustom = SkullModelHelper.createHeadHatLayer(0, 16, 32, 32);
    layer(TinkerHeadType.BLAZE, normalHead);
    layer(TinkerHeadType.ENDERMAN, customHead);
    layer(TinkerHeadType.STRAY, headOverlayCustom);
    // zombie
    layer(TinkerHeadType.HUSK, SkullModelHelper.createHeadLayer(0, 0, 64, 64));
    layer(TinkerHeadType.DROWNED, headOverlayCustom);
    // spiders
    LayerDefinition spiderHead = SkullModelHelper.createHeadLayer(32, 4, 64, 32);
    layer(TinkerHeadType.SPIDER, spiderHead);
    layer(TinkerHeadType.CAVE_SPIDER, spiderHead);
    // piglin
    LayerDefinition piglinHead = LayerDefinition.create(PiglinHeadModel.createHeadModel(), 64, 64);
    layer(TinkerHeadType.PIGLIN_BRUTE, piglinHead);
    layer(TinkerHeadType.ZOMBIFIED_PIGLIN, piglinHead);
    // crafted
    layer(TinkerHeadType.VENOMBONE, customHead);
    layer(TinkerHeadType.BLAZING_BONE, customHead);
    layer(TinkerHeadType.NECRONIUM, customHead);
    ModelLayerRegistry.registerModelLayer(SkullModelHelper.FLUID_CANNON, () -> headOverlayCustom);

    TEXTURES.put(TinkerHeadType.BLAZE, Identifier.parse("textures/entity/blaze/blaze.png"));
    TEXTURES.put(TinkerHeadType.ENDERMAN, TConstruct.getResource("textures/entity/skull/enderman.png"));
    TEXTURES.put(TinkerHeadType.STRAY, TConstruct.getResource("textures/entity/skull/stray.png"));
    TEXTURES.put(TinkerHeadType.HUSK, Identifier.parse("textures/entity/zombie/husk.png"));
    TEXTURES.put(TinkerHeadType.DROWNED, TConstruct.getResource("textures/entity/skull/drowned.png"));
    TEXTURES.put(TinkerHeadType.SPIDER, Identifier.parse("textures/entity/spider/spider.png"));
    TEXTURES.put(TinkerHeadType.CAVE_SPIDER, Identifier.parse("textures/entity/spider/cave_spider.png"));
    TEXTURES.put(TinkerHeadType.PIGLIN_BRUTE, Identifier.parse("textures/entity/piglin/piglin_brute.png"));
    TEXTURES.put(TinkerHeadType.ZOMBIFIED_PIGLIN, Identifier.parse("textures/entity/piglin/zombified_piglin.png"));
    TEXTURES.put(TinkerHeadType.VENOMBONE, TConstruct.getResource("textures/entity/skull/venombone.png"));
    TEXTURES.put(TinkerHeadType.BLAZING_BONE, TConstruct.getResource("textures/entity/skull/blazing_bone.png"));
    TEXTURES.put(TinkerHeadType.NECRONIUM, TConstruct.getResource("textures/entity/skull/necronium.png"));
  }

  /** Registers the slimeskull layer on humanoid renderers and the head models shown under the slimeskull helmet */
  @SuppressWarnings({"rawtypes", "unchecked"})
  public static void initSlimeskull() {
    net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
      if (renderer.getModel() instanceof net.minecraft.client.model.HumanoidModel) {
        helper.register(new slimeknights.tconstruct.tools.client.SlimeskullLayer(renderer));
      }
    });
    // vanilla heads
    SlimeskullArmorModel.registerHeadModel(MaterialIds.dragonScale, modelSet -> new DragonSkullModel(modelSet.bakeLayer(net.minecraft.client.model.geom.ModelLayers.DRAGON_SKULL)), Identifier.parse("textures/entity/enderdragon/dragon.png"));
    SlimeskullArmorModel.registerHeadModel(MaterialIds.gunpowder, net.minecraft.client.model.geom.ModelLayers.CREEPER_HEAD, Identifier.parse("textures/entity/creeper/creeper.png"));
    SlimeskullArmorModel.registerHeadModel(MaterialIds.bone, net.minecraft.client.model.geom.ModelLayers.SKELETON_SKULL, Identifier.parse("textures/entity/skeleton/skeleton.png"));
    SlimeskullArmorModel.registerHeadModel(MaterialIds.necroticBone, net.minecraft.client.model.geom.ModelLayers.WITHER_SKELETON_SKULL, Identifier.parse("textures/entity/skeleton/wither_skeleton.png"));
    SlimeskullArmorModel.registerHeadModel(MaterialIds.leather, net.minecraft.client.model.geom.ModelLayers.ZOMBIE_HEAD, Identifier.parse("textures/entity/zombie/zombie.png"));
    SlimeskullArmorModel.registerPiglinHeadModel(MaterialIds.gold, net.minecraft.client.model.geom.ModelLayers.PIGLIN_HEAD, Identifier.parse("textures/entity/piglin/piglin.png"));
    // our heads
    head(TinkerHeadType.BLAZE, MaterialIds.blaze);
    head(TinkerHeadType.ENDERMAN, MaterialIds.enderPearl);
    head(TinkerHeadType.STRAY, MaterialIds.ice);
    head(TinkerHeadType.HUSK, MaterialIds.iron);
    head(TinkerHeadType.DROWNED, MaterialIds.copper);
    head(TinkerHeadType.SPIDER, MaterialIds.string);
    head(TinkerHeadType.CAVE_SPIDER, MaterialIds.darkthread);
    head(TinkerHeadType.PIGLIN_BRUTE, MaterialIds.roseGold);
    head(TinkerHeadType.ZOMBIFIED_PIGLIN, MaterialIds.pigIron);
    head(TinkerHeadType.VENOMBONE, MaterialIds.venombone);
    head(TinkerHeadType.BLAZING_BONE, MaterialIds.blazingBone);
    head(TinkerHeadType.NECRONIUM, MaterialIds.necronium);
    SlimeskullArmorModel.registerHeadModel(MaterialIds.knightmetal, SkullModelHelper.FLUID_CANNON, TConstruct.getResource("textures/entity/skull/fluid_cannon.png"));
  }

  private static void head(TinkerHeadType type, slimeknights.tconstruct.library.materials.definition.MaterialId material) {
    if (type.isPiglin()) {
      SlimeskullArmorModel.registerPiglinHeadModel(material, SkullModelHelper.HEAD_LAYERS.get(type), TEXTURES.get(type));
    } else {
      SlimeskullArmorModel.registerHeadModel(material, SkullModelHelper.HEAD_LAYERS.get(type), TEXTURES.get(type));
    }
  }

  private static void layer(TinkerHeadType type, LayerDefinition definition) {
    ModelLayerRegistry.registerModelLayer(SkullModelHelper.HEAD_LAYERS.get(type), () -> definition);
  }

  /** Creates the model for a Tinkers head, or null if the type is not one of ours. Called from the skull renderer mixin */
  public static SkullModelBase createModel(EntityModelSet modelSet, SkullBlock.Type type) {
    if (type instanceof TinkerHeadType head) {
      ModelLayerLocation location = SkullModelHelper.HEAD_LAYERS.get(head);
      return head.isPiglin() ? new PiglinHeadModel(modelSet.bakeLayer(location)) : new SkullModel(modelSet.bakeLayer(location));
    }
    return null;
  }

  /** Gets the render type of a Tinkers head, or null if the type is not one of ours */
  public static RenderType renderType(SkullBlock.Type type) {
    if (type instanceof TinkerHeadType head) {
      return RenderTypes.entityCutout(TEXTURES.get(head));
    }
    return null;
  }
}
