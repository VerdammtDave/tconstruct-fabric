package slimeknights.neo.neoforge.event.entity;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import slimeknights.neo.bus.api.Event;
import slimeknights.neo.fml.event.IModBusEvent;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lets mods add attributes to existing entity types. Requests are collected in {@link #PENDING}; a mixin into the
 * default attribute lookup applies them (see the attribute mixin), since Fabric has no event for vanilla entity types.
 */
public class EntityAttributeModificationEvent extends Event implements IModBusEvent {
  /** One requested attribute with its default value, NaN meaning "use the attribute default" */
  public record Entry(Holder<Attribute> attribute, double defaultValue) {}

  public static final Map<EntityType<? extends LivingEntity>, List<Entry>> PENDING = new IdentityHashMap<>();

  public void add(EntityType<? extends LivingEntity> type, Holder<Attribute> attribute) {
    add(type, attribute, Double.NaN);
  }

  public void add(EntityType<? extends LivingEntity> type, Holder<Attribute> attribute, double defaultValue) {
    PENDING.computeIfAbsent(type, t -> new ArrayList<>()).add(new Entry(attribute, defaultValue));
  }

  /** All living entity types, for registering to every type */
  @SuppressWarnings("unchecked")
  public List<EntityType<? extends LivingEntity>> getTypes() {
    List<EntityType<? extends LivingEntity>> list = new ArrayList<>();
    for (EntityType<?> type : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
      list.add((EntityType<? extends LivingEntity>) type);
    }
    return list;
  }
}
