package slimeknights.neo.neoforge.common;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * Standard item abilities plus the lookups NeoForge exposed as ItemStack extension methods.
 * Items that want to declare abilities implement {@link Provider}; otherwise vanilla swords can sweep.
 */
public final class ItemAbilities {
  public static final ItemAbility SWORD_SWEEP = ItemAbility.get("sword_sweep");
  public static final ItemAbility SWORD_DIG = ItemAbility.get("sword_dig");
  public static final ItemAbility AXE_DIG = ItemAbility.get("axe_dig");
  public static final ItemAbility PICKAXE_DIG = ItemAbility.get("pickaxe_dig");
  public static final ItemAbility SHOVEL_DIG = ItemAbility.get("shovel_dig");
  public static final ItemAbility HOE_DIG = ItemAbility.get("hoe_dig");
  public static final ItemAbility FISHING_ROD_CAST = ItemAbility.get("fishing_rod_cast");
  public static final ItemAbility SHEARS_DIG = ItemAbility.get("shears_dig");
  public static final ItemAbility SHEARS_HARVEST = ItemAbility.get("shears_harvest");
  public static final ItemAbility SHEARS_CARVE = ItemAbility.get("shears_carve");
  public static final ItemAbility SHEARS_DISARM = ItemAbility.get("shears_disarm");
  public static final ItemAbility SHEARS_TRIM = ItemAbility.get("shears_trim");
  public static final ItemAbility SHEARS_DISMANTLE = ItemAbility.get("shears_dismantle");
  public static final ItemAbility SHIELD_BLOCK = ItemAbility.get("shield_block");
  public static final ItemAbility AXE_STRIP = ItemAbility.get("axe_strip");
  public static final ItemAbility AXE_SCRAPE = ItemAbility.get("axe_scrape");
  public static final ItemAbility AXE_WAX_OFF = ItemAbility.get("axe_wax_off");
  public static final ItemAbility SHOVEL_FLATTEN = ItemAbility.get("shovel_flatten");
  public static final ItemAbility SHOVEL_DOUSE = ItemAbility.get("shovel_douse");
  public static final ItemAbility HOE_TILL = ItemAbility.get("hoe_till");
  public static final ItemAbility BRUSH_BRUSH = ItemAbility.get("brush_brush");
  public static final ItemAbility SWORD_DIG_ALT = ItemAbility.get("sword_dig_alt");

  private ItemAbilities() {}

  /** Implemented by items that declare abilities */
  public interface Provider {
    boolean canPerformAction(ItemStack stack, ItemAbility ability);
  }

  /** Replacement for NeoForge's ItemStack#canPerformAction */
  public static boolean canPerform(ItemStack stack, ItemAbility ability) {
    if (stack.getItem() instanceof Provider provider) {
      return provider.canPerformAction(stack, ability);
    }
    return ability == SWORD_SWEEP && stack.is(ItemTags.SWORDS);
  }

  /**
   * Replacement for NeoForge's BlockState#getToolModifiedState. Minecraft 26.x moved axe, shovel and hoe behavior into item
   * components, so the transformations are rebuilt here from the same vanilla rules.
   * @return the state the block turns into, or null if the ability does not apply
   */
  @org.jetbrains.annotations.Nullable
  public static net.minecraft.world.level.block.state.BlockState getToolModifiedState(
    net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.item.context.UseOnContext context,
    ItemAbility ability, boolean simulate) {
    net.minecraft.world.level.block.Block block = state.getBlock();
    net.minecraft.world.level.Level level = context.getLevel();
    net.minecraft.core.BlockPos pos = context.getClickedPos();
    // custom blocks may bring their own transformation
    if (block instanceof ToolModifiable custom) {
      return custom.getToolModifiedState(state, context, ability, simulate);
    }
    boolean airAbove = level.getBlockState(pos.above()).isAir();
    if (ability == AXE_STRIP) {
      net.minecraft.resources.Identifier id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
      if (!id.getPath().startsWith("stripped_")) {
        net.minecraft.world.level.block.Block stripped = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(id.withPath("stripped_" + id.getPath())).orElse(null);
        if (stripped != null && stripped != net.minecraft.world.level.block.Blocks.AIR && stripped.defaultBlockState().hasProperty(net.minecraft.world.level.block.RotatedPillarBlock.AXIS) && state.hasProperty(net.minecraft.world.level.block.RotatedPillarBlock.AXIS)) {
          return stripped.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, state.getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS));
        }
      }
      return null;
    }
    if (ability == AXE_SCRAPE) {
      return net.minecraft.world.level.block.WeatheringCopper.getPrevious(state).orElse(null);
    }
    if (ability == AXE_WAX_OFF) {
      net.minecraft.world.level.block.Block unwaxed = net.minecraft.world.item.HoneycombItem.WAX_OFF_BY_BLOCK.get().get(block);
      return unwaxed == null ? null : copyProperties(state, unwaxed);
    }
    if (ability == HOE_TILL) {
      if (!airAbove) {
        return null;
      }
      if (block == net.minecraft.world.level.block.Blocks.GRASS_BLOCK || block == net.minecraft.world.level.block.Blocks.DIRT_PATH || block == net.minecraft.world.level.block.Blocks.DIRT) {
        return net.minecraft.world.level.block.Blocks.FARMLAND.defaultBlockState();
      }
      if (block == net.minecraft.world.level.block.Blocks.COARSE_DIRT || block == net.minecraft.world.level.block.Blocks.ROOTED_DIRT) {
        return net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
      }
      return null;
    }
    if (ability == SHOVEL_FLATTEN) {
      if (!airAbove) {
        return null;
      }
      if (block == net.minecraft.world.level.block.Blocks.GRASS_BLOCK || block == net.minecraft.world.level.block.Blocks.DIRT || block == net.minecraft.world.level.block.Blocks.PODZOL
          || block == net.minecraft.world.level.block.Blocks.COARSE_DIRT || block == net.minecraft.world.level.block.Blocks.MYCELIUM || block == net.minecraft.world.level.block.Blocks.ROOTED_DIRT) {
        return net.minecraft.world.level.block.Blocks.DIRT_PATH.defaultBlockState();
      }
      return null;
    }
    if (ability == SHOVEL_DOUSE) {
      if (state.getBlock() instanceof net.minecraft.world.level.block.CampfireBlock && state.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)) {
        return state.setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false);
      }
      return null;
    }
    return null;
  }

  /** Blocks that provide their own tool transformations, like NeoForge's IBlockExtension hook */
  public interface ToolModifiable {
    @org.jetbrains.annotations.Nullable
    net.minecraft.world.level.block.state.BlockState getToolModifiedState(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.item.context.UseOnContext context, ItemAbility ability, boolean simulate);
  }

  /** Copies all properties both blocks share onto the default state of the target block */
  private static net.minecraft.world.level.block.state.BlockState copyProperties(net.minecraft.world.level.block.state.BlockState from, net.minecraft.world.level.block.Block target) {
    net.minecraft.world.level.block.state.BlockState result = target.defaultBlockState();
    for (net.minecraft.world.level.block.state.properties.Property<?> property : from.getProperties()) {
      result = copyProperty(from, result, property);
    }
    return result;
  }

  private static <T extends Comparable<T>> net.minecraft.world.level.block.state.BlockState copyProperty(net.minecraft.world.level.block.state.BlockState from, net.minecraft.world.level.block.state.BlockState to, net.minecraft.world.level.block.state.properties.Property<T> property) {
    return to.hasProperty(property) ? to.setValue(property, from.getValue(property)) : to;
  }

  /** Replacement for NeoForge's ItemStack#getSweepHitBox */
  public static AABB sweepHitBox(ItemStack stack, Player player, Entity target) {
    return target.getBoundingBox().inflate(1.0, 0.25, 1.0);
  }
}
