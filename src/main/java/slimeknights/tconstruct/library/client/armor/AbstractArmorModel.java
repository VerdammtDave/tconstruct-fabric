package slimeknights.tconstruct.library.client.armor;

/** Common shared logic for material armor models, only the pose copy helper remains: the textures are applied through the equipment layer mixin */
public final class AbstractArmorModel {
  private AbstractArmorModel() {}

  /** Handles copying the humanoid model pose to another model. */
  public static void copyProperties(net.minecraft.client.model.EntityModel<?> base, net.minecraft.client.model.EntityModel<?> other) {
    if (base instanceof net.minecraft.client.model.HumanoidModel<?> baseHumanoid && other instanceof net.minecraft.client.model.HumanoidModel<?> otherHumanoid) {
      copyPart(baseHumanoid.head, otherHumanoid.head);
      copyPart(baseHumanoid.hat, otherHumanoid.hat);
      copyPart(baseHumanoid.body, otherHumanoid.body);
      copyPart(baseHumanoid.rightArm, otherHumanoid.rightArm);
      copyPart(baseHumanoid.leftArm, otherHumanoid.leftArm);
      copyPart(baseHumanoid.rightLeg, otherHumanoid.rightLeg);
      copyPart(baseHumanoid.leftLeg, otherHumanoid.leftLeg);
    }
  }

  private static void copyPart(net.minecraft.client.model.geom.ModelPart source, net.minecraft.client.model.geom.ModelPart target) {
    target.x = source.x;
    target.y = source.y;
    target.z = source.z;
    target.xRot = source.xRot;
    target.yRot = source.yRot;
    target.zRot = source.zRot;
    target.xScale = source.xScale;
    target.yScale = source.yScale;
    target.zScale = source.zScale;
    target.visible = source.visible;
    target.skipDraw = source.skipDraw;
  }
}
