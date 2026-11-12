package slimeknights.neo.neoforge.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Named capability an item can perform, emulating NeoForge's ItemAbility. Items declare them via {@link ItemAbilities}. */
public final class ItemAbility {
  private static final Map<String, ItemAbility> ABILITIES = new ConcurrentHashMap<>();

  private final String name;

  private ItemAbility(String name) {
    this.name = name;
  }

  /** Gets or creates the ability with the given name */
  public static ItemAbility get(String name) {
    return ABILITIES.computeIfAbsent(name, ItemAbility::new);
  }

  public String name() {
    return name;
  }

  @Override
  public String toString() {
    return "ItemAbility[" + name + "]";
  }
}
