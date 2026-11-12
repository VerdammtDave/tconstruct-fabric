package slimeknights.neo.neoforge.model.data;

import java.util.function.Predicate;

/** Key for a value stored in {@link ModelData}. */
public class ModelProperty<T> {
  private final Predicate<T> validator;

  public ModelProperty() {
    this(value -> true);
  }

  public ModelProperty(Predicate<T> validator) {
    this.validator = validator;
  }

  public boolean test(T value) {
    return validator.test(value);
  }
}
