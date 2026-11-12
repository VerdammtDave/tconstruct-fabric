package slimeknights.neo.neoforge.common.conditions;

import com.mojang.serialization.MapCodec;

public final class AlwaysCondition implements ICondition {
  public static final AlwaysCondition INSTANCE = new AlwaysCondition();
  public static final MapCodec<AlwaysCondition> CODEC = MapCodec.unit(INSTANCE);

  private AlwaysCondition() {}

  @Override
  public boolean test(IContext context) {
    return true;
  }

  @Override
  public MapCodec<? extends ICondition> codec() {
    return CODEC;
  }
}
