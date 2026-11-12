package slimeknights.neo.fml.common;

import slimeknights.neo.api.distmarker.Dist;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marker only. Subscribers must be wired explicitly in the Fabric entry points. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface EventBusSubscriber {
  String modid() default "";

  Dist[] value() default {Dist.CLIENT, Dist.DEDICATED_SERVER};
}
