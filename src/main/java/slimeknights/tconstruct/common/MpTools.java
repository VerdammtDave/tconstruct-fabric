package slimeknights.tconstruct.common;

import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.data.material.MaterialIds;

/** Server safe helpers for the dev tests */
public final class MpTools {
  private MpTools() {}

  /** Iron head, wooden handle, iron binding */
  public static ItemStack testPickaxe() {
    MaterialVariant iron = MaterialVariant.of((MaterialVariantId) MaterialIds.iron);
    MaterialVariant wood = MaterialVariant.of((MaterialVariantId) MaterialIds.wood);
    return ToolBuildHandler.buildItemFromMaterials(TinkerTools.pickaxe.get(), MaterialNBT.of(iron, wood, iron));
  }
}
