package slimeknights.neo.neoforge.event.entity.player;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Result of the critical hit decision. Fabric has no equivalent event, so nothing modifies it unless fired explicitly. */
public class CriticalHitEvent {
  private final Player player;
  private final Entity target;
  private final boolean vanillaCritical;
  private float damageMultiplier;
  private boolean critical;

  public CriticalHitEvent(Player player, Entity target, boolean vanillaCritical, float damageMultiplier) {
    this.player = player;
    this.target = target;
    this.vanillaCritical = vanillaCritical;
    this.damageMultiplier = damageMultiplier;
    this.critical = vanillaCritical;
  }

  public Player getEntity() { return player; }
  public Entity getTarget() { return target; }
  public boolean isVanillaCritical() { return vanillaCritical; }
  public boolean isCriticalHit() { return critical; }
  public void setCriticalHit(boolean critical) { this.critical = critical; }
  public float getDamageMultiplier() { return damageMultiplier; }
  public void setDamageMultiplier(float damageMultiplier) { this.damageMultiplier = damageMultiplier; }
}
