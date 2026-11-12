package slimeknights.neo.bus.api;

import java.util.function.Consumer;

/** Minimal event bus emulation. Fabric has no event bus; listeners registered here are dispatched manually via {@link SimpleEventBus}. */
public interface IEventBus {
  <T> void addListener(Consumer<T> listener);

  <T> void addListener(EventPriority priority, Consumer<T> listener);

  <T> void addListener(EventPriority priority, boolean receiveCancelled, Consumer<T> listener);

  <T> void addListener(Class<T> eventType, Consumer<T> listener);

  <T> void addListener(EventPriority priority, boolean receiveCancelled, Class<T> eventType, Consumer<T> listener);

  void register(Object target);

  <T> T post(T event);
}
