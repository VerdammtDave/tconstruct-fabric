package slimeknights.tconstruct.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.neo.neoforge.common.NeoForge;
import slimeknights.neo.neoforge.event.entity.player.AttackEntityEvent;
import slimeknights.neo.neoforge.event.entity.player.PlayerEvent;

import java.util.Optional;

/** Player hooks: break speed and attack events */
@Mixin(Player.class)
public abstract class PlayerMixin {
  @ModifyReturnValue(method = "getDestroySpeed", at = @At("RETURN"))
  private float tconstruct$breakSpeed(float original, BlockState state) {
    PlayerEvent.BreakSpeed event = NeoForge.EVENT_BUS.post(new PlayerEvent.BreakSpeed((Player) (Object) this, state, Optional.empty(), original, original));
    return event.isCanceled() ? -1 : event.getNewSpeed();
  }

  @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
  private void tconstruct$attack(Entity target, CallbackInfo ci) {
    if (NeoForge.EVENT_BUS.post(new AttackEntityEvent((Player) (Object) this, target)).isCanceled()) {
      ci.cancel();
      return;
    }
    // modifiable tools handle the whole attack themselves (NeoForge's onLeftClickEntity item hook)
    Player self = (Player) (Object) this;
    net.minecraft.world.item.ItemStack held = self.getMainHandItem();
    if (held.getItem() instanceof slimeknights.tconstruct.library.tools.item.ModifiableItem tool && tool.onLeftClickEntity(held, self, target)) {
      ci.cancel();
    }
  }
}
