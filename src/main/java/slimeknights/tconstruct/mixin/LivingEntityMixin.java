package slimeknights.tconstruct.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.Map;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import slimeknights.neo.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.neo.neoforge.common.NeoForge;
import slimeknights.neo.neoforge.event.entity.living.LivingDamageEvent;
import slimeknights.neo.neoforge.event.entity.living.LivingDeathEvent;
import slimeknights.neo.neoforge.event.entity.living.LivingEvent;
import slimeknights.neo.neoforge.event.entity.living.LivingExperienceDropEvent;
import slimeknights.neo.neoforge.event.entity.living.LivingFallEvent;
import slimeknights.neo.neoforge.event.entity.living.LivingGetProjectileEvent;
import slimeknights.neo.neoforge.event.entity.living.LivingIncomingDamageEvent;
import slimeknights.neo.neoforge.event.entity.living.LivingKnockBackEvent;
import slimeknights.neo.neoforge.event.entity.living.MobEffectEvent;
import slimeknights.neo.neoforge.event.tick.EntityTickEvent;

/** Fires the NeoForge style living entity events that Fabric API does not offer, so the converted event handlers keep working. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
  @WrapMethod(method = "hurtServer")
  private boolean tconstruct$incomingDamage(ServerLevel level, DamageSource source, float amount, Operation<Boolean> original) {
    LivingIncomingDamageEvent event = NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent((LivingEntity) (Object) this, source, amount));
    if (event.isCanceled()) {
      return false;
    }
    return original.call(level, source, event.getAmount());
  }

  @WrapMethod(method = "actuallyHurt")
  private void tconstruct$damage(ServerLevel level, DamageSource source, float amount, Operation<Void> original) {
    LivingEntity self = (LivingEntity) (Object) this;
    LivingDamageEvent.Pre pre = NeoForge.EVENT_BUS.post(new LivingDamageEvent.Pre(self, source, amount, amount));
    float damage = pre.getNewDamage();
    original.call(level, source, damage);
    NeoForge.EVENT_BUS.post(new LivingDamageEvent.Post(self, source, amount, damage));
  }

  @WrapMethod(method = "die")
  private void tconstruct$die(DamageSource source, Operation<Void> original) {
    LivingDeathEvent event = NeoForge.EVENT_BUS.post(new LivingDeathEvent((LivingEntity) (Object) this, source));
    if (!event.isCanceled()) {
      original.call(source);
    }
  }

  @WrapMethod(method = "causeFallDamage")
  private boolean tconstruct$fall(double distance, float multiplier, DamageSource source, Operation<Boolean> original) {
    LivingFallEvent event = NeoForge.EVENT_BUS.post(new LivingFallEvent((LivingEntity) (Object) this, (float) distance, multiplier));
    if (event.isCanceled()) {
      return false;
    }
    return original.call((double) event.getDistance(), event.getDamageMultiplier(), source);
  }

  /** Fired before the loot drops so the handlers still see the equipment of the dying entity, like Chrysophilite does */
  @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
  private void tconstruct$livingDrops(ServerLevel level, DamageSource source, CallbackInfo ci) {
    NeoForge.EVENT_BUS.post(new slimeknights.neo.neoforge.event.entity.living.LivingDropsEvent((LivingEntity) (Object) this, source, new java.util.ArrayList<>(), source.getEntity() instanceof Player));
  }

  @Inject(method = "jumpFromGround", at = @At("TAIL"))
  private void tconstruct$jump(CallbackInfo ci) {
    NeoForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent((LivingEntity) (Object) this));
  }

  @WrapMethod(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V")
  private void tconstruct$knockback(double strength, double x, double z, DamageSource source, float extra, boolean flag, Operation<Void> original) {
    LivingKnockBackEvent event = NeoForge.EVENT_BUS.post(new LivingKnockBackEvent((LivingEntity) (Object) this, (float) strength, x, z));
    if (!event.isCanceled()) {
      original.call((double) event.getStrength(), event.getRatioX(), event.getRatioZ(), source, extra, flag);
    }
  }

  @ModifyReturnValue(method = "getVisibilityPercent", at = @At("RETURN"))
  private double tconstruct$visibility(double original, ServerLevel level, Entity looking) {
    LivingEvent.LivingVisibilityEvent event = NeoForge.EVENT_BUS.post(new LivingEvent.LivingVisibilityEvent((LivingEntity) (Object) this, original, looking));
    return Math.max(0, event.getVisibilityModifier());
  }

  @WrapOperation(method = "dropExperience", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getExperienceReward(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)I"))
  private int tconstruct$experience(LivingEntity self, ServerLevel level, Entity attacker, Operation<Integer> original) {
    int reward = original.call(self, level, attacker);
    LivingExperienceDropEvent event = NeoForge.EVENT_BUS.post(new LivingExperienceDropEvent(self, reward, reward, attacker instanceof Player player ? player : null));
    return event.isCanceled() ? 0 : event.getDroppedExperience();
  }

  @ModifyReturnValue(method = "getProjectile", at = @At("RETURN"))
  private ItemStack tconstruct$projectile(ItemStack projectile, ItemStack weapon) {
    return NeoForge.EVENT_BUS.post(new LivingGetProjectileEvent((LivingEntity) (Object) this, weapon, projectile)).getProjectileItemStack();
  }

  @ModifyReturnValue(method = "canBeAffected", at = @At("RETURN"))
  private boolean tconstruct$effectApplicable(boolean original, MobEffectInstance effect) {
    MobEffectEvent.Applicable event = NeoForge.EVENT_BUS.post(new MobEffectEvent.Applicable((LivingEntity) (Object) this, effect));
    return switch (event.getResult()) {
      case DO_NOT_APPLY -> false;
      case APPLY -> true;
      default -> original;
    };
  }

  @Inject(method = "onEffectAdded", at = @At("TAIL"))
  private void tconstruct$effectAdded(MobEffectInstance effect, Entity source, CallbackInfo ci) {
    NeoForge.EVENT_BUS.post(new MobEffectEvent.Added((LivingEntity) (Object) this, effect, null, source));
  }

  @Shadow
  @Final
  private Map<EquipmentSlot, ItemStack> lastEquipmentItems;

  @Inject(method = "handleEquipmentChanges", at = @At("HEAD"))
  private void tconstruct$equipment(Map<EquipmentSlot, ItemStack> changes, CallbackInfo ci) {
    LivingEntity self = (LivingEntity) (Object) this;
    for (Map.Entry<EquipmentSlot, ItemStack> entry : changes.entrySet()) {
      ItemStack from = lastEquipmentItems.getOrDefault(entry.getKey(), ItemStack.EMPTY);
      NeoForge.EVENT_BUS.post(new LivingEquipmentChangeEvent(self, entry.getKey(), from, entry.getValue()));
    }
  }

  @Inject(method = "tick", at = @At("TAIL"))
  private void tconstruct$tick(CallbackInfo ci) {
    NeoForge.EVENT_BUS.post(new EntityTickEvent.Post((LivingEntity) (Object) this));
  }
}
