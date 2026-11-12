package slimeknights.neo.neoforge.common;

/** Stand-in for NeoForge's mod class, only the milk switch exists */
public final class NeoForgeMod {
  private NeoForgeMod() {}

  /** Vanilla milk is a bucket item, a milk fluid is not registered on Fabric */
  public static void enableMilkFluid() {}
}
