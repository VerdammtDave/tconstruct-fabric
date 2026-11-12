package slimeknights.tconstruct.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.commons.lang3.function.TriConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.library.tools.item.ModifiableItem;

import java.util.function.BiConsumer;

/** Calls the stack aware item hooks of modifiable tools, which NeoForge provides as item extensions and vanilla's ItemStack does not forward. */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
  @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
  private void tconstruct$destroySpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
    ItemStack self = (ItemStack) (Object) this;
    if (self.getItem() instanceof ModifiableItem tool) {
      cir.setReturnValue(tool.getDestroySpeed(self, state));
    }
  }

  @Inject(method = "isCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
  private void tconstruct$correctTool(BlockState state, CallbackInfoReturnable<Boolean> cir) {
    ItemStack self = (ItemStack) (Object) this;
    if (self.getItem() instanceof ModifiableItem tool) {
      cir.setReturnValue(tool.isCorrectToolForDrops(self, state));
    }
  }

  @Inject(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlotGroup;Lorg/apache/commons/lang3/function/TriConsumer;)V", at = @At("HEAD"), cancellable = true)
  private void tconstruct$modifiersGroup(EquipmentSlotGroup group, TriConsumer<Holder<Attribute>, AttributeModifier, ItemAttributeModifiers.Display> consumer, CallbackInfo ci) {
    ItemStack self = (ItemStack) (Object) this;
    if (self.getItem() instanceof ModifiableItem tool) {
      tool.getDefaultAttributeModifiers(self).forEach(group, consumer);
      ci.cancel();
    }
  }

  @Inject(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V", at = @At("HEAD"), cancellable = true)
  private void tconstruct$modifiersSlot(EquipmentSlot slot, BiConsumer<Holder<Attribute>, AttributeModifier> consumer, CallbackInfo ci) {
    ItemStack self = (ItemStack) (Object) this;
    if (self.getItem() instanceof ModifiableItem tool) {
      tool.getDefaultAttributeModifiers(self).forEach(slot, consumer);
      ci.cancel();
    }
  }
}
