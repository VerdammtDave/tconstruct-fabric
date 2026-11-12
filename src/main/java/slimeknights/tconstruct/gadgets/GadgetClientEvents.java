package slimeknights.tconstruct.gadgets;

import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import slimeknights.tconstruct.gadgets.client.FancyArmorStandRenderer;
import slimeknights.tconstruct.gadgets.client.FancyItemFrameRenderer;
import slimeknights.tconstruct.tools.client.material.ThrownShurikenRenderer;

/** Registers the renderers of the gadget entities */
@SuppressWarnings({"unused", "unchecked", "rawtypes"})
public class GadgetClientEvents {
  private GadgetClientEvents() {}

  public static void init() {
    EntityRendererRegistry.register(TinkerGadgets.itemFrameEntity.get(), FancyItemFrameRenderer::new);
    EntityRendererRegistry.register(TinkerGadgets.armorStandEntity.get(), FancyArmorStandRenderer::new);
    EntityRendererRegistry.register(TinkerGadgets.glowBallEntity.get(), ctx -> new ThrownItemRenderer(ctx));
    EntityRendererRegistry.register(TinkerGadgets.eflnEntity.get(), ctx -> new ThrownItemRenderer(ctx));
    EntityRendererRegistry.register(TinkerGadgets.quartzShurikenEntity.get(), ThrownShurikenRenderer::new);
    EntityRendererRegistry.register(TinkerGadgets.flintShurikenEntity.get(), ThrownShurikenRenderer::new);
  }
}
