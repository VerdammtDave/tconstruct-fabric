package slimeknights.tconstruct.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.material.Fluids;
import slimeknights.neo.neoforge.fluids.FluidStack;
import slimeknights.neo.neoforge.fluids.capability.IFluidHandler;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.modifiers.fluid.FluidEffectContext;
import slimeknights.tconstruct.library.modifiers.fluid.FluidEffectManager;

/** Dev harness: applies a fluid effect to a cow */
final class FluidEffectAutoTest {
  private FluidEffectAutoTest() {}

  static void run(Minecraft mc) {
    var server = mc.getSingleplayerServer();
    if (server == null) {
      return;
    }
    server.execute(() -> {
      try {
        var player = server.getPlayerList().getPlayers().get(0);
        var level = player.level();
        net.minecraft.world.entity.LivingEntity cow = (net.minecraft.world.entity.LivingEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("cow")).create(level, EntitySpawnReason.COMMAND);
        cow.setPos(player.getX() + 3, player.getY(), player.getZ());
        level.addFreshEntity(cow);
        var effects = FluidEffectManager.INSTANCE.find(Fluids.LAVA);
        TConstruct.LOG.info("AUTOTEST: lava effects {} entity effects {}", effects, effects == null ? null : effects.hasEntityEffects());
        if (effects != null) {
          float before = cow.getHealth();
          int used = effects.applyToEntity(new FluidStack(Fluids.LAVA, 1000), 1f, new FluidEffectContext.Entity(level, player, player, null, cow, cow), IFluidHandler.FluidAction.EXECUTE);
          TConstruct.LOG.info("AUTOTEST: lava on cow used {} health {} -> {} onFire {}", used, before, cow.getHealth(), cow.isOnFire());
        }
        var water = FluidEffectManager.INSTANCE.find(Fluids.WATER);
        if (water != null) {
          cow.setRemainingFireTicks(100);
          int used = water.applyToEntity(new FluidStack(Fluids.WATER, 1000), 1f, new FluidEffectContext.Entity(level, player, player, null, cow, cow), IFluidHandler.FluidAction.EXECUTE);
          TConstruct.LOG.info("AUTOTEST: water on burning cow used {} onFire {}", used, cow.isOnFire());
        }
      } catch (Throwable t) {
        TConstruct.LOG.error("AUTOTEST: fluid effect test failed", t);
      }
    });
  }
}
