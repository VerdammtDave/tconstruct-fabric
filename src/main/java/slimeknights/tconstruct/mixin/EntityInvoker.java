package slimeknights.tconstruct.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes the protected markHurt, which syncs velocity changes to clients */
@Mixin(Entity.class)
public interface EntityInvoker {
  @Invoker("markHurt")
  void tconstruct$markHurt();

  /** Adds the passenger without the checks of startRiding, used to let entities ride players */
  @Invoker("addPassenger")
  void tconstruct$addPassenger(Entity passenger);

  /** Sets the vehicle of the entity directly */
  @org.spongepowered.asm.mixin.gen.Accessor("vehicle")
  void tconstruct$setVehicle(Entity vehicle);
}
