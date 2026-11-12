package slimeknights.neo.bus.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marker only. Fabric has no annotation based event bus, listeners are wired explicitly. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface SubscribeEvent {
  EventPriority priority() default EventPriority.NORMAL;

  boolean receiveCanceled() default false;
}
