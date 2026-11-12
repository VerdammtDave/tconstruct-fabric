package slimeknights.tconstruct.gadgets;


import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import slimeknights.tconstruct.gadgets.client.FancyArmorStandRenderer;
import slimeknights.tconstruct.gadgets.client.FancyItemFrameRenderer;
import slimeknights.tconstruct.tools.client.material.ThrownShurikenRenderer;

/** Registers the renderers of the gadget entities */
@SuppressWarnings({"unused", "unchecked", "rawtypes"})
public class GadgetClientEvents {
  private GadgetClientEvents() {}

  public static void init() {
    slimeknights.tconstruct.client.ClientRenderers.entity(TinkerGadgets.itemFrameEntity.get(), FancyItemFrameRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.entity(TinkerGadgets.armorStandEntity.get(), FancyArmorStandRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.entity(TinkerGadgets.glowBallEntity.get(), ctx -> new ThrownItemRenderer(ctx));
    slimeknights.tconstruct.client.ClientRenderers.entity(TinkerGadgets.eflnEntity.get(), ctx -> new ThrownItemRenderer(ctx));
    slimeknights.tconstruct.client.ClientRenderers.entity(TinkerGadgets.quartzShurikenEntity.get(), ThrownShurikenRenderer::new);
    slimeknights.tconstruct.client.ClientRenderers.entity(TinkerGadgets.flintShurikenEntity.get(), ThrownShurikenRenderer::new);
  }
}
