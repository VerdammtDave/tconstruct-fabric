package slimeknights.neo.neoforge.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Posted when datapack contents are synced to players. Wired to Fabric's sync callback. */
public class OnDatapackSyncEvent {
  private final PlayerList playerList;
  @Nullable
  private final ServerPlayer player;

  public OnDatapackSyncEvent(PlayerList playerList, @Nullable ServerPlayer player) {
    this.playerList = playerList;
    this.player = player;
  }

  public PlayerList getPlayerList() { return playerList; }

  /** The single player receiving the sync, or null when everyone does */
  @Nullable
  public ServerPlayer getPlayer() { return player; }

  /** Players receiving the sync: just one when a player joins, all otherwise */
  public List<ServerPlayer> getRelevantPlayers() {
    return player != null ? List.of(player) : playerList.getPlayers();
  }
}
