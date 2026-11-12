package slimeknights.neo.neoforge.common.conditions;

import com.mojang.serialization.MapCodec;

public final class NeverCondition implements ICondition {
  public static final NeverCondition INSTANCE = new NeverCondition();
  public static final MapCodec<NeverCondition> CODEC = MapCodec.unit(INSTANCE);

  private NeverCondition() {}

  @Override
  public boolean test(IContext context) {
    return false;
  }

  @Override
  public MapCodec<? extends ICondition> codec() {
    return CODEC;
  }
}
