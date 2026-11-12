package slimeknights.mantle.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws a living entity into a GUI area, replacement for InventoryScreen.extractEntityInInventoryFollowsMouse which 26.4 removed */
public final class EntityGui {
  private EntityGui() {}

  /** Draws the entity so it looks at the mouse. */
  public static void followsMouse(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, float scale, float yOffset, float mouseX, float mouseY, LivingEntity entity) {
    float centerX = (x0 + x1) / 2f;
    float centerY = (y0 + y1) / 2f;
    float xAngle = (float) Math.atan((centerX - mouseX) / 40f);
    float yAngle = (float) Math.atan((centerY - mouseY) / 40f);
    float deg = (float) Math.PI / 180f;
    Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
    Quaternionf camera = new Quaternionf().rotateX(yAngle * 20f * deg);
    rotation.mul(camera);

    float oldBody = entity.yBodyRot;
    float oldYRot = entity.getYRot();
    float oldXRot = entity.getXRot();
    float oldHeadPrev = entity.yHeadRotO;
    float oldHead = entity.yHeadRot;
    entity.yBodyRot = 180f + xAngle * 20f;
    entity.setYRot(180f + xAngle * 40f);
    entity.setXRot(-yAngle * 20f);
    entity.yHeadRot = entity.getYRot();
    entity.yHeadRotO = entity.getYRot();

    float entityScale = entity.getScale();
    Vector3f translation = new Vector3f(0f, entity.getBbHeight() / 2f + yOffset * entityScale, 0f);
    EntityRenderState state = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(entity, 1.0f);
    state.shadowPieces.clear();
    graphics.entity(state, scale / entityScale, translation, rotation, camera, x0, y0, x1, y1);

    entity.yBodyRot = oldBody;
    entity.setYRot(oldYRot);
    entity.setXRot(oldXRot);
    entity.yHeadRotO = oldHeadPrev;
    entity.yHeadRot = oldHead;
  }
}
