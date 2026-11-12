package slimeknights.tconstruct.tools.logic;

import net.minecraft.server.level.ServerPlayer;

/** Remembers the player currently breaking a block, used to fire BlockDropsEvent for block experience */
public final class BlockBreaker {
  private BlockBreaker() {}

  public static final ThreadLocal<ServerPlayer> CURRENT = new ThreadLocal<>();
}
