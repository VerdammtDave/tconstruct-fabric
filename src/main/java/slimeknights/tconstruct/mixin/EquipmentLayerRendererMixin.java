package slimeknights.tconstruct.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.library.client.armor.ArmorModelManager;
import slimeknights.tconstruct.library.client.armor.ArmorModelManager.ArmorModelDispatcher;

import java.util.function.Function;

/** Replaces the textures and tints of the equipment layers of Tinkers armor, the replacement for NeoForge's client item extensions for armor */
@Mixin(EquipmentLayerRenderer.class)
public abstract class EquipmentLayerRendererMixin {

  /** Marks the layer type of the render, the dispatcher needs it for the tint */
  @Inject(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I", at = @At("HEAD"))
  private void tconstruct$layerType(EquipmentClientInfo.LayerType layerType, net.minecraft.resources.ResourceKey<?> asset, net.minecraft.client.model.Model<?> model, Object state, ItemStack stack, com.mojang.blaze3d.vertex.PoseStack poseStack,
                                    net.minecraft.client.renderer.SubmitNodeCollector collector, int light, Identifier playerTexture, int outline, int order, CallbackInfoReturnable<Integer> cir) {
    ArmorModelDispatcher dispatcher = ArmorModelManager.dispatcherFor(stack);
    if (dispatcher != null) {
      dispatcher.getGenericArmorModel(stack, layerType, null);
    }
  }

  @WrapOperation(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I",
    at = @At(value = "INVOKE", target = "Ljava/util/function/Function;apply(Ljava/lang/Object;)Ljava/lang/Object;", ordinal = 0))
  private Object tconstruct$texture(Function<Object,Object> lookup, Object key, Operation<Object> original, @Local(argsOnly = true) ItemStack stack,
                                    @Local(argsOnly = true) EquipmentClientInfo.LayerType layerType, @Local EquipmentClientInfo.Layer layer) {
    Object result = original.call(lookup, key);
    ArmorModelDispatcher dispatcher = ArmorModelManager.dispatcherFor(stack);
    if (dispatcher != null && result instanceof Identifier texture) {
      Identifier replaced = dispatcher.getArmorTexture(stack, layerType, layer, texture);
      // layers without a texture of ours point at paths that do not exist, show nothing instead of the missing texture
      if (net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(replaced).isEmpty()) {
        return slimeknights.tconstruct.TConstruct.getResource("textures/tinker_armor/empty.png");
      }
      return replaced;
    }
    return result;
  }

  @WrapOperation(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I",
    at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/EquipmentLayerRenderer;getColorForLayer(Lnet/minecraft/client/resources/model/EquipmentClientInfo$Layer;I)I"))
  private int tconstruct$tint(EquipmentClientInfo.Layer layer, int dyed, Operation<Integer> original, @Local(argsOnly = true) ItemStack stack) {
    int color = original.call(layer, dyed);
    ArmorModelDispatcher dispatcher = ArmorModelManager.dispatcherFor(stack);
    if (dispatcher != null) {
      return dispatcher.getArmorLayerTintColor(stack, layer, 0, color);
    }
    return color;
  }
}
