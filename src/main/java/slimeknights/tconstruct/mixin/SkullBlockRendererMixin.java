package slimeknights.tconstruct.mixin;

import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.SkullBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.world.client.HeadClient;

/** Teaches the vanilla skull renderer about the Tinkers head types, for both the block entity and the item renderer */
@Mixin(SkullBlockRenderer.class)
public abstract class SkullBlockRendererMixin {
  @Inject(method = "createModel", at = @At("HEAD"), cancellable = true)
  private static void tconstruct$model(EntityModelSet modelSet, SkullBlock.Type type, CallbackInfoReturnable<SkullModelBase> cir) {
    SkullModelBase model = HeadClient.createModel(modelSet, type);
    if (model != null) {
      cir.setReturnValue(model);
    }
  }

  @Inject(method = "getSkullRenderType", at = @At("HEAD"), cancellable = true)
  private static void tconstruct$renderType(SkullBlock.Type type, Identifier texture, CallbackInfoReturnable<RenderType> cir) {
    RenderType renderType = HeadClient.renderType(type);
    if (renderType != null) {
      cir.setReturnValue(renderType);
    }
  }
}
