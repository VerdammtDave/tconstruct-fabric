package slimeknights.tconstruct.mixin;

import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.neo.neoforge.common.NeoForge;
import slimeknights.neo.neoforge.event.entity.ProjectileImpactEvent;

/** Projectile impact event */
@Mixin(Projectile.class)
public abstract class ProjectileMixin {
  @Inject(method = "onHit", at = @At("HEAD"), cancellable = true)
  private void tconstruct$impact(HitResult hit, CallbackInfo ci) {
    if (NeoForge.EVENT_BUS.post(new ProjectileImpactEvent((Projectile) (Object) this, hit)).isCanceled()) {
      ci.cancel();
    }
  }
}
