package slimeknights.neo.fml.loading;

import net.fabricmc.loader.api.FabricLoader;
import slimeknights.neo.api.distmarker.Dist;

public final class FMLLoader {
  private FMLLoader() {}

  public static Dist getCurrent() {
    return FMLEnvironment.dist;
  }

  public static boolean isProduction() {
    return !FabricLoader.getInstance().isDevelopmentEnvironment();
  }

  public static boolean isProductionAndDevelopment() {
    return true;
  }
}
