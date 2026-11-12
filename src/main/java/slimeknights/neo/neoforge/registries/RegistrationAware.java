package slimeknights.neo.neoforge.registries;

import net.minecraft.resources.Identifier;

/** Implemented by registry values that need to know their id once registered (used to hook them into Fabric APIs). */
public interface RegistrationAware {
  void onRegistered(Identifier id);
}
