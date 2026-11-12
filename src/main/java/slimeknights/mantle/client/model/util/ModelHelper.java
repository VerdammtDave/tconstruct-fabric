package slimeknights.mantle.client.model.util;

/** Small subset of Mantle's model helper */
public final class ModelHelper {
  private ModelHelper() {}

  /** Validates the given rotation is in 90 degree increments */
  public static boolean checkRotation(float rotation) {
    return rotation >= 0 && rotation % 90 == 0 && rotation <= 270;
  }
}
