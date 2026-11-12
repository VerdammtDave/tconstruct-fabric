package slimeknights.neo.neoforge.common;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import slimeknights.neo.neoforge.event.entity.player.CriticalHitEvent;

public final class CommonHooks {
  private static final ThreadLocal<Player> CRAFTING_PLAYER = new ThreadLocal<>();

  private CommonHooks() {}

  /** Posts the critical hit event on the shared bus so other code (and later mixins) can adjust it */
  public static CriticalHitEvent fireCriticalHit(Player player, Entity target, boolean vanillaCritical, float multiplier) {
    return NeoForge.EVENT_BUS.post(new CriticalHitEvent(player, target, vanillaCritical, multiplier));
  }

  private static final ThreadLocal<Boolean> FIRING_BREAK = ThreadLocal.withInitial(() -> false);

  /** True while the shim fires Fabric's break callback itself, so the Fabric listener does not post the event a second time */
  public static boolean isFiringBlockBreak() {
    return FIRING_BREAK.get();
  }

  /** Fires the block break checks (Fabric's before-break callback and the shim bus) for a block a tool is about to break */
  public static slimeknights.neo.neoforge.event.level.block.BreakBlockEvent fireBlockBreak(net.minecraft.world.level.Level level, net.minecraft.world.level.GameType type, net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
    slimeknights.neo.neoforge.event.level.block.BreakBlockEvent event = new slimeknights.neo.neoforge.event.level.block.BreakBlockEvent(level, pos, state, player);
    FIRING_BREAK.set(true);
    try {
      if (!net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, level.getBlockEntity(pos))) {
        event.setCanceled(true);
        return event;
      }
    } finally {
      FIRING_BREAK.set(false);
    }
    return NeoForge.EVENT_BUS.post(event);
  }

  /** Sets the player currently crafting, so recipes can know who crafted. Pass null to clear. */
  public static void setCraftingPlayer(@Nullable Player player) {
    if (player == null) {
      CRAFTING_PLAYER.remove();
    } else {
      CRAFTING_PLAYER.set(player);
    }
  }

  @Nullable
  public static Player getCraftingPlayer() {
    return CRAFTING_PLAYER.get();
  }
}
