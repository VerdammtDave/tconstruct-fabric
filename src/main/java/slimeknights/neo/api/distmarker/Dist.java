package slimeknights.neo.api.distmarker;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

public enum Dist {
  CLIENT,
  DEDICATED_SERVER;

  public boolean isClient() {
    return this == CLIENT;
  }

  public boolean isDedicatedServer() {
    return this == DEDICATED_SERVER;
  }

  /** The physical side the game is running on */
  public static Dist current() {
    return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT ? CLIENT : DEDICATED_SERVER;
  }
}
