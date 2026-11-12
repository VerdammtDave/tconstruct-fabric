package slimeknights.mantle.config;

import org.jetbrains.annotations.ApiStatus.Internal;

import java.util.List;
import java.util.function.Supplier;

/**
 * Mantle config options. NeoForge's config spec is not available on Fabric, so values are plain suppliers.
 * Defaults match the original; a file based config can be wired in later by replacing the suppliers.
 */
@Internal
public class Config {
  public enum HeartRenderer {
    DISABLE, NO_MAX, WITH_MAX
  }

  /** List of preferences for tag outputs */
  private static final List<String> DEFAULT_TAG_PREFERENCES = List.of("minecraft", "tconstruct", "tmechworks", "metalborn", "embers", "create", "immersiveengineering", "mekanism", "thermal");

  /** Preference order for the namespaces of tag outputs in recipes */
  public static final Supplier<List<? extends String>> TAG_PREFERENCES = () -> DEFAULT_TAG_PREFERENCES;

  private Config() {}
}
