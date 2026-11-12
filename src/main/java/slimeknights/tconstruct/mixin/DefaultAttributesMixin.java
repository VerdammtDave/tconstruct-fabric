package slimeknights.tconstruct.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.neo.neoforge.event.entity.EntityAttributeModificationEvent;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Applies the attributes requested through the emulated EntityAttributeModificationEvent to the default attribute lookup of vanilla entities. */
@Mixin(DefaultAttributes.class)
public abstract class DefaultAttributesMixin {
  private static final Map<EntityType<?>, AttributeSupplier> TCONSTRUCT$CACHE = new IdentityHashMap<>();

  @ModifyReturnValue(method = "getSupplier", at = @At("RETURN"))
  private static AttributeSupplier tconstruct$addAttributes(AttributeSupplier original, EntityType<? extends LivingEntity> type) {
    List<EntityAttributeModificationEvent.Entry> entries = EntityAttributeModificationEvent.PENDING.get(type);
    if (entries == null || entries.isEmpty() || original == null) {
      return original;
    }
    synchronized (TCONSTRUCT$CACHE) {
      AttributeSupplier cached = TCONSTRUCT$CACHE.get(type);
      if (cached != null) {
        return cached;
      }
      Map<Holder<Attribute>, AttributeInstance> map = new HashMap<>(original.instances);
      for (EntityAttributeModificationEvent.Entry entry : entries) {
        if (!map.containsKey(entry.attribute())) {
          AttributeInstance instance = new AttributeInstance(entry.attribute(), i -> {});
          double value = Double.isNaN(entry.defaultValue()) ? entry.attribute().value().getDefaultValue() : entry.defaultValue();
          instance.setBaseValue(value);
          map.put(entry.attribute(), instance);
          // the client and commands look attributes up with the holder of the registry, which is not equal to our holder
          // (different hash), without this entry the supplier does not know the attribute for them and the sync packets log warnings
          Holder<Attribute> registryHolder = BuiltInRegistries.ATTRIBUTE.get(entry.attribute().unwrapKey().orElseThrow()).orElse(null);
          if (registryHolder != null && !map.containsKey(registryHolder)) {
            AttributeInstance second = new AttributeInstance(registryHolder, i -> {});
            second.setBaseValue(value);
            map.put(registryHolder, second);
          }
        }
      }
      AttributeSupplier modified = new AttributeSupplier(map);
      TCONSTRUCT$CACHE.put(type, modified);
      return modified;
    }
  }
}
