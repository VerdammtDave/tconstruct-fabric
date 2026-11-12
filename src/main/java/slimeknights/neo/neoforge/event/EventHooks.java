package slimeknights.neo.neoforge.event;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import slimeknights.neo.neoforge.common.NeoForge;
import slimeknights.neo.neoforge.common.util.BlockSnapshot;
import slimeknights.neo.neoforge.event.entity.ProjectileImpactEvent;
import slimeknights.neo.neoforge.event.entity.player.PlayerEvent;

/**
 * Helpers that fire events in NeoForge. Here they post on the shared bus where cheap and otherwise keep vanilla behavior.
 * Events that need vanilla hooks are fired from Fabric callbacks / mixins instead.
 */
public final class EventHooks {
  private EventHooks() {}

  public static void firePlayerCraftingEvent(Player player, ItemStack crafted, Container craftMatrix) {
    NeoForge.EVENT_BUS.post(new PlayerEvent.ItemCraftedEvent(player, crafted, craftMatrix));
  }

  /** Returns true if the placement is cancelled. */
  public static boolean onBlockPlace(Entity entity, BlockSnapshot snapshot, Direction direction) {
    return false;
  }

  /** Called when a bow starts to be nocked; returns a result to override the default behavior, or null for default */
  public static InteractionResult onArrowNock(ItemStack bow, Level level, Player player, InteractionHand hand, boolean hasAmmo) {
    return null;
  }

  /** Called when an arrow is loosed; returns the charge to use */
  public static int onArrowLoose(ItemStack bow, Level level, Player player, int charge, boolean hasAmmo) {
    return charge;
  }

  public static void onPlayerDestroyItem(Player player, ItemStack stack, InteractionHand hand) {
    // nothing to fire without the Forge event
  }

  /** Returns true if the impact is cancelled. */
  public static boolean onProjectileImpact(Projectile projectile, HitResult ray) {
    return NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(projectile, ray)).isCanceled();
  }
}
