package slimeknights.neo.fml.loading;

import slimeknights.neo.api.distmarker.Dist;

public final class FMLEnvironment {
  /** The physical side, evaluated lazily */
  public static final Dist dist = Dist.current();

  private FMLEnvironment() {}

  public static boolean isProduction() {
    return !net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment();
  }

  public static Dist getDist() {
    return dist;
  }
}
