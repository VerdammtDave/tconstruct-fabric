package slimeknights.neo.neoforge.fluids;

import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Emulation of the NeoForge FluidType: the physical properties of a fluid. Vanilla fluids cannot carry one, so the types are
 * looked up through {@link #of(Fluid)}, which knows water and lava and every fluid registered through {@link #register(Fluid, FluidType)}.
 */
public class FluidType {
  /** Amount of a bucket in millibuckets */
  public static final int BUCKET_VOLUME = 1000;

  private static final Map<Fluid,FluidType> TYPES = new IdentityHashMap<>();
  private static final FluidType WATER = new FluidType(new Properties().temperature(300).density(1000).viscosity(1000).lightLevel(0));
  private static final FluidType LAVA = new FluidType(new Properties().temperature(1300).density(3000).viscosity(6000).lightLevel(15));
  private static final FluidType DEFAULT = new FluidType(new Properties());

  private final int temperature;
  private final int density;
  private final int viscosity;
  private final int lightLevel;
  private final boolean lighterThanAir;
  private final String descriptionId;

  public FluidType(Properties properties) {
    this.temperature = properties.temperature;
    this.density = properties.density;
    this.viscosity = properties.viscosity;
    this.lightLevel = properties.lightLevel;
    this.lighterThanAir = properties.density < 0;
    this.descriptionId = properties.descriptionId;
  }

  /** Registers the type of a mod fluid */
  public static void register(Fluid fluid, FluidType type) {
    TYPES.put(fluid, type);
  }

  /** Gets the type of any fluid */
  public static FluidType of(Fluid fluid) {
    FluidType type = TYPES.get(fluid);
    if (type != null) {
      return type;
    }
    if (fluid == Fluids.WATER || fluid == Fluids.FLOWING_WATER) {
      return WATER;
    }
    if (fluid == Fluids.LAVA || fluid == Fluids.FLOWING_LAVA) {
      return LAVA;
    }
    if (fluid instanceof HasFluidType has) {
      return has.getFluidType();
    }
    return DEFAULT;
  }

  public String getDescriptionId() { return descriptionId; }
  /** Water and similar fluids evaporate when placed in ultra warm dimensions such as the nether */
  public boolean isVaporizedOnPlacement(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, FluidStack stack) {
    return level.dimension() == net.minecraft.world.level.Level.NETHER && stack.getFluid().is(net.minecraft.tags.FluidTags.WATER);
  }

  public void onVaporize(net.minecraft.world.entity.player.Player player, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, FluidStack stack) {
    level.playSound(player, pos, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 2.6f + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.8f);
    for (int i = 0; i < 8; i++) {
      level.addParticle(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, pos.getX() + Math.random(), pos.getY() + Math.random(), pos.getZ() + Math.random(), 0, 0, 0);
    }
  }

  /** Sound of a fluid action, none by default */
  @org.jetbrains.annotations.Nullable
  public net.minecraft.sounds.SoundEvent getSound(Object action) {
    return null;
  }

  public static FluidType of(FluidStack stack) { return of(stack.getFluid()); }
  public int getTemperature(FluidStack stack) { return temperature; }
  public int getLightLevel(FluidStack stack) { return lightLevel; }
  public int getDensity(FluidStack stack) { return density; }
  public int getViscosity(FluidStack stack) { return viscosity; }
  public int getTemperature() { return temperature; }
  public int getDensity() { return density; }
  public int getViscosity() { return viscosity; }
  public int getLightLevel() { return lightLevel; }
  public boolean isLighterThanAir() { return lighterThanAir; }

  /** Builder for the fluid properties */
  public static class Properties {
    private int temperature = 300;
    private int density = 1000;
    private int viscosity = 1000;
    private int lightLevel = 0;
    private String descriptionId = "";

    public static Properties create() { return new Properties(); }
    public Properties descriptionId(String id) { this.descriptionId = id; return this; }
    public Properties motionScale(double scale) { return this; }
    public Properties canSwim(boolean value) { return this; }
    public Properties canDrown(boolean value) { return this; }
    public Properties canPushEntity(boolean value) { return this; }
    public Properties canExtinguish(boolean value) { return this; }
    public Properties canHydrate(boolean value) { return this; }
    public Properties supportsBoating(boolean value) { return this; }
    public Properties fallDistanceModifier(float value) { return this; }
    public Properties sound(Object action, net.minecraft.sounds.SoundEvent sound) { return this; }
    public Properties pathType(net.minecraft.world.level.pathfinder.PathType type) { return this; }
    public Properties adjacentPathType(net.minecraft.world.level.pathfinder.PathType type) { return this; }
    public Properties rarity(net.minecraft.world.item.Rarity rarity) { return this; }

    public Properties temperature(int temperature) { this.temperature = temperature; return this; }
    public Properties density(int density) { this.density = density; return this; }
    public Properties viscosity(int viscosity) { this.viscosity = viscosity; return this; }
    public Properties lightLevel(int lightLevel) { this.lightLevel = lightLevel; return this; }
  }
}
