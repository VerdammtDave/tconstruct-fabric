package slimeknights.tconstruct.data;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/**
 * Entrypoint of the Fabric data generation, run with {@code gradlew runDatagen}. It writes into src/generated/resources.
 * Only the data of the gadgets is generated here so far, the rest of the data was converted from the original generators.
 */
public class TConstructDataGenerator implements DataGeneratorEntrypoint {
  @Override
  public void onInitializeDataGenerator(FabricDataGenerator generator) {
    FabricDataGenerator.Pack pack = generator.createPack();
    pack.addProvider(GadgetRecipeProvider::new);
  }
}
