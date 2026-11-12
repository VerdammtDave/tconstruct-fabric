package slimeknights.tconstruct.gadgets;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import slimeknights.tconstruct.common.Sounds;
import slimeknights.tconstruct.library.utils.SlimeBounceHandler;

/** Charges like a bow and throws the player away from the block they are looking at, as in Tinkers' Construct 2 */
public class SlimeSlingItem extends Item {
  public SlimeSlingItem(Properties properties) {
    super(properties);
  }

  @Override
  public InteractionResult use(Level level, Player player, InteractionHand hand) {
    player.startUsingItem(hand);
    return InteractionResult.CONSUME;
  }

  @Override
  public ItemUseAnimation getUseAnimation(ItemStack stack) {
    return ItemUseAnimation.BOW;
  }

  @Override
  public int getUseDuration(ItemStack stack, LivingEntity entity) {
    return 72000;
  }

  @Override
  public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
    if (!(entity instanceof Player player) || !player.onGround()) {
      return false;
    }
    // charge up like a bow
    float charge = (getUseDuration(stack, entity) - timeLeft) / 20.0f;
    charge = (charge * charge + charge * 2.0f) / 3.0f;
    charge = Math.min(charge * 4.0f, 6.0f);
    // must aim at a block
    HitResult hit = player.pick(player.blockInteractionRange(), 0.0f, false);
    if (hit.getType() != HitResult.Type.BLOCK) {
      return false;
    }
    // the player is thrown against the look direction
    Vec3 look = player.getLookAngle().normalize();
    player.push(look.x * -charge, look.y * -charge / 3.0, look.z * -charge);
    ((slimeknights.tconstruct.mixin.EntityInvoker) player).tconstruct$markHurt();
    if (!level.isClientSide()) {
      level.playSound(null, player.getX(), player.getY(), player.getZ(), Sounds.SLIME_SLING.getSound(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.0f);
    }
    if (player instanceof ServerPlayer) {
      SlimeBounceHandler.addBounceHandler(player);
    }
    return true;
  }
}
