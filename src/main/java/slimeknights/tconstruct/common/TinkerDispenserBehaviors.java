package slimeknights.tconstruct.common;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.gadgets.TinkerGadgets;
import slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity;
import slimeknights.tconstruct.gadgets.item.FancyArmorStandItem;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.tools.entity.ModifiableArrow;
import slimeknights.tconstruct.tools.entity.ThrownShuriken;

import java.util.List;

/** Dispenser behaviors of the mod. Since 26.4 they are data driven: the types are registered here, the entries live in data/tconstruct/dispense_behavior and items reference them through Item.Properties#dispensed */
public class TinkerDispenserBehaviors {
  public static final ResourceKey<List<DispenseBehavior>> ARROW = key("arrow");
  public static final ResourceKey<List<DispenseBehavior>> SHURIKEN = key("shuriken");
  public static final ResourceKey<List<DispenseBehavior>> FANCY_ARMOR_STAND = key("fancy_armor_stand");

  private static ResourceKey<List<DispenseBehavior>> key(String name) {
    return ResourceKey.create(Registries.DISPENSE_BEHAVIOR, TConstruct.getResource(name));
  }

  /** Registers the behavior types, call during mod initialization */
  public static void init() {
    register("arrow", ArrowBehavior.CODEC);
    register("shuriken", ShurikenBehavior.CODEC);
    register("fancy_armor_stand", ArmorStandBehavior.CODEC);
  }

  private static void register(String name, MapCodec<? extends DispenseBehavior> codec) {
    Registry.register(BuiltInRegistries.DISPENSE_BEHAVIOR_TYPE, TConstruct.getResource(name), codec);
  }

  /** Behavior for a modifiable arrow item */
  public enum ArrowBehavior implements DispenseBehavior {
    INSTANCE;
    public static final MapCodec<ArrowBehavior> CODEC = MapCodec.unit(INSTANCE);

    @Override
    public DispenseResult execute(BlockSource source, ItemStack stack) {
      ServerLevel level = source.level();
      Position position = DispenserBlock.getDispensePosition(source);
      Direction direction = source.state().getValue(DispenserBlock.FACING);
      ModifiableArrow arrow = new ModifiableArrow(level, position.x(), position.y(), position.z());
      arrow.onCreate(stack, null);
      arrow.pickup = AbstractArrow.Pickup.ALLOWED;
      arrow.shoot(direction.getStepX(), direction.getStepY() + 0.1F, direction.getStepZ(), 1.1F, 6);
      level.addFreshEntity(arrow);
      stack.shrink(1);
      return DispenseResult.success(stack);
    }

    @Override
    public MapCodec<ArrowBehavior> codec() {
      return CODEC;
    }
  }

  /** Behavior for the modifiable shuriken and throwing axe */
  public enum ShurikenBehavior implements DispenseBehavior {
    INSTANCE;
    public static final MapCodec<ShurikenBehavior> CODEC = MapCodec.unit(INSTANCE);

    @Override
    public DispenseResult execute(BlockSource source, ItemStack stack) {
      ServerLevel level = source.level();
      Position position = DispenserBlock.getDispensePosition(source);
      Direction direction = source.state().getValue(DispenserBlock.FACING);
      ThrownShuriken shuriken = new ThrownShuriken(level, position.x(), position.y(), position.z());
      IToolStackView tool = shuriken.onCreate(stack, null);
      shuriken.shoot(direction.getStepX(), direction.getStepY() + 0.1F, direction.getStepZ(), tool.getStats().get(ToolStats.VELOCITY), 6);
      level.addFreshEntity(shuriken);
      stack.shrink(1);
      return DispenseResult.success(stack);
    }

    @Override
    public MapCodec<ShurikenBehavior> codec() {
      return CODEC;
    }
  }

  /** Behavior for the fancy armor stands, based on the vanilla armor stand behavior */
  public enum ArmorStandBehavior implements DispenseBehavior {
    INSTANCE;
    public static final MapCodec<ArmorStandBehavior> CODEC = MapCodec.unit(INSTANCE);

    @Override
    public DispenseResult execute(BlockSource source, ItemStack stack) {
      if (!(stack.getItem() instanceof FancyArmorStandItem item)) {
        return DispenseResult.failure();
      }
      Direction direction = source.state().getValue(DispenserBlock.FACING);
      ServerLevel server = source.level();
      FancyArmorStandEntity stand = TinkerGadgets.armorStandEntity.get().spawn(server, stack, null, source.pos().relative(direction), EntitySpawnReason.DISPENSER, false, false);
      if (stand == null) {
        return DispenseResult.failure();
      }
      stack.shrink(1);
      stand.setYRot(direction.toYRot());
      item.getStandType().onPlace(stand);
      return DispenseResult.success(stack);
    }

    @Override
    public MapCodec<ArmorStandBehavior> codec() {
      return CODEC;
    }
  }
}
