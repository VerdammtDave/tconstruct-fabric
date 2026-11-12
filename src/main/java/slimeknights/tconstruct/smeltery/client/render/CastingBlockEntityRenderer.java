package slimeknights.tconstruct.smeltery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import slimeknights.mantle.client.render.FluidCuboid;
import slimeknights.mantle.client.render.MantleRenderTypes;
import slimeknights.mantle.client.render.RenderItem;
import slimeknights.mantle.client.render.RenderingHelper;
import slimeknights.tconstruct.library.client.RenderUtils;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.tank.CastingFluidHandler;

import java.util.List;

public class CastingBlockEntityRenderer implements BlockEntityRenderer<CastingBlockEntity, CastingRenderState> {
  /** Cooling progress at which the finished item shows up below the fading liquid */
  private static final float SHOW_ITEM_AT = 0.0f;
  /** Height of the liquid surface over the result on the table, between the lowered result and the top of the cast plate */
  private static final float TABLE_OVERLAY_HEIGHT = 15.8f;
  /** How far the result sits lower than the cast while the liquid cools, in sixteenths */
  private static final float OUTPUT_LOWERING = 0.35f;
  private final ItemModelResolver itemModelResolver;
  public CastingBlockEntityRenderer(Context context) {
    this.itemModelResolver = context.itemModelResolver();
  }

  @Override
  public CastingRenderState createRenderState() {
    return new CastingRenderState();
  }

  @Override
  public void extractRenderState(CastingBlockEntity casting, CastingRenderState state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
    BlockEntityRenderState.extractBase(casting, state, breakProgress);
    state.blockState = casting.getBlockState();
    CastingFluidHandler tank = casting.getTank();
    state.fluidStack = tank.getFluid();
    state.capacity = tank.getCapacity();
    state.input = casting.getItem(0);
    state.output = casting.getItem(1);
    state.recipeOutput = casting.getRecipeOutput();
    state.timer = casting.getTimer();
    state.totalTime = casting.getCoolingTime();
    state.progress = state.totalTime > 0 ? Math.min(1f, Math.max(0f, (state.timer + partialTicks) / state.totalTime)) : 0f;
    List<RenderItem> renderItems = RenderItem.STATE_REGISTRY.get(state.blockState, List.of());
if (!renderItems.isEmpty()) {
      if (state.input.isEmpty()) {
        state.inputItemState.clear();
      } else {
        this.itemModelResolver.updateForTopItem(state.inputItemState, state.input, renderItems.get(0).getTransform(), casting.getLevel(), null, (int)casting.getBlockPos().asLong());
      }
      if (renderItems.size() >= 2) {
        // Only show recipeOutput when cooling is active AND complete
        // totalTime > 0 means cooling has started; timer >= totalTime means it's done
        boolean solidifying = state.totalTime > 0 && state.progress >= SHOW_ITEM_AT;
        ItemStack output = state.output.isEmpty() && !state.fluidStack.isEmpty() && solidifying ? state.recipeOutput : state.output;
        if (output.isEmpty()) {
          state.outputItemState.clear();
        } else {
          this.itemModelResolver.updateForTopItem(state.outputItemState, output, renderItems.get(1).getTransform(), casting.getLevel(), null, (int)(casting.getBlockPos().asLong() + 1));
        }
      } else {
        state.outputItemState.clear();
      }
    } else {
      state.inputItemState.clear();
      state.outputItemState.clear();
    }
  }

  @Override
  public void submit(CastingRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
    List<FluidCuboid> fluids = FluidCuboid.REGISTRY.get(state.blockState, List.of());
    List<RenderItem> renderItems = RenderItem.STATE_REGISTRY.get(state.blockState, List.of());
    if (!fluids.isEmpty() || !renderItems.isEmpty()) {
      boolean isRotated = RenderingHelper.applyRotation(poseStack, state.blockState);

      // the liquid slowly turns into the solid item: stays opaque at the start, then fades out until the casting is done
      int fluidOpacity = 0xFF;
      if (state.progress > 0f) {
        fluidOpacity = Math.max(0, Math.round(0xFF * (1f - state.progress)));
      }

      if (!state.fluidStack.isEmpty() && state.capacity > 0 && state.fluidStack.getAmount() >= state.capacity) {
        int finalFluidOpacity = fluidOpacity;
        submitNodeCollector.submitCustomGeometry(poseStack, MantleRenderTypes.FLUID, (pose, buffer) -> {
          PoseStack localPoseStack = new PoseStack();
          localPoseStack.last().pose().set(pose.pose());
          localPoseStack.last().normal().set(pose.normal());
          for (FluidCuboid fluid : fluids) {
            RenderUtils.renderTransparentCuboid(localPoseStack, buffer, fluid, state.fluidStack, finalFluidOpacity, state.lightCoords);
          }
        });
      } else if (!state.fluidStack.isEmpty() && state.capacity > 0) {
        submitNodeCollector.submitCustomGeometry(poseStack, MantleRenderTypes.FLUID, (pose, buffer) -> {
          PoseStack localPoseStack = new PoseStack();
          localPoseStack.last().pose().set(pose.pose());
          localPoseStack.last().normal().set(pose.normal());
          for (FluidCuboid fluid : fluids) {
            RenderUtils.renderScaled(localPoseStack, buffer, fluid, state.fluidStack, 0, state.capacity, state.lightCoords, false);
          }
        });
      }

if (!renderItems.isEmpty()) {
        if (!state.input.isEmpty()) {
          RenderingHelper.renderItem(poseStack, submitNodeCollector, state.inputItemState, renderItems.get(0), state.lightCoords);
        }
        if (renderItems.size() >= 2) {
          // Only show recipeOutput during cooling if cooling is complete
          boolean solidifying = state.totalTime > 0 && state.progress >= SHOW_ITEM_AT;
          ItemStack output = state.output.isEmpty() && !state.fluidStack.isEmpty() && solidifying ? state.recipeOutput : state.output;
          if (!output.isEmpty()) {
            // on the table the result sits a bit lower than the cast, so the liquid surface can lie over it but below the cast plate
            boolean lower = tableLike(renderItems) && state.totalTime > 0;
            if (lower) {
              poseStack.pushPose();
              poseStack.translate(0, -OUTPUT_LOWERING / 16f, 0);
            }
            RenderingHelper.renderItem(poseStack, submitNodeCollector, state.outputItemState, renderItems.get(1), state.lightCoords);
            if (lower) {
              poseStack.popPose();
            }
          }
        }
      }

      // the liquid surface over the item, it fades out so the item slowly becomes visible below it
      if (state.totalTime > 0 && !state.fluidStack.isEmpty() && state.capacity > 0 && state.fluidStack.getAmount() >= state.capacity && fluidOpacity > 0 && !renderItems.isEmpty() && (!state.input.isEmpty() || !state.recipeOutput.isEmpty())) {
        int overlayOpacity = fluidOpacity;
        // the basin holds a full block that reaches the rim, the table only a flat item
        float overlayHeight = tableLike(renderItems) ? TABLE_OVERLAY_HEIGHT : 16.06f;
        submitNodeCollector.submitCustomGeometry(poseStack, MantleRenderTypes.FLUID, (pose, buffer) -> {
          PoseStack localPoseStack = new PoseStack();
          localPoseStack.last().pose().set(pose.pose());
          localPoseStack.last().normal().set(pose.normal());
          for (FluidCuboid fluid : fluids) {
            RenderUtils.renderTransparentCuboid(localPoseStack, buffer, overlayCuboid(fluid, overlayHeight), state.fluidStack, overlayOpacity, state.lightCoords);
          }
        });
      }

      if (isRotated) {
        poseStack.popPose();
      }
    }
  }

  /** Thin top face right above the item, cached per cuboid */
  private static final java.util.Map<FluidCuboid, FluidCuboid> OVERLAYS = new java.util.IdentityHashMap<>();
  private static final java.util.Map<FluidCuboid, FluidCuboid> HIGH_OVERLAYS = new java.util.IdentityHashMap<>();

  private static FluidCuboid overlayCuboid(FluidCuboid base, float height) {
    if (height > 16) {
      // basin: a shell around the whole block, so no edge or side of the finished block shows before it is done
      return HIGH_OVERLAYS.computeIfAbsent(base, cuboid -> FluidCuboid.builder()
        .from(cuboid.getFrom().x() - 0.15f, cuboid.getFrom().y() - 0.1f, cuboid.getFrom().z() - 0.15f)
        .to(cuboid.getTo().x() + 0.15f, height, cuboid.getTo().z() + 0.15f)
        .face(net.minecraft.core.Direction.UP, net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.WEST)
        .build());
    }
    return OVERLAYS.computeIfAbsent(base, cuboid -> FluidCuboid.builder()
      .from(cuboid.getFrom().x(), height, cuboid.getFrom().z())
      .to(cuboid.getTo().x(), height + 0.04f, cuboid.getTo().z())
      .face(net.minecraft.core.Direction.UP)
      .build());
  }

  /** The table shows flat items, the basin a full block */
  private static boolean tableLike(List<RenderItem> renderItems) {
    return !renderItems.isEmpty() && renderItems.get(0).getTransform() != net.minecraft.world.item.ItemDisplayContext.NONE;
  }
}
