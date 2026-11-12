package slimeknights.neo.fml;

/** Emulation of FML's ModLoadingContext. Everything registered through it belongs to the TConstruct mod container. */
public final class ModLoadingContext {
  private static final ModLoadingContext INSTANCE = new ModLoadingContext();
  private static final ModContainer CONTAINER = new ModContainer("tconstruct");

  private ModLoadingContext() {}

  public static ModLoadingContext get() {
    return INSTANCE;
  }

  public ModContainer getActiveContainer() {
    return CONTAINER;
  }
}
