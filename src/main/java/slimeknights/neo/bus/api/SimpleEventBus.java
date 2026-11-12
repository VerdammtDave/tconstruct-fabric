package slimeknights.neo.bus.api;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Synchronous event bus used by the NeoForge emulation layer. Dispatch is by event class (subclasses included).
 * {@link #register(Object)} scans for {@link SubscribeEvent} methods like NeoForge does.
 */
@SuppressWarnings({"unchecked", "rawtypes"})
public class SimpleEventBus implements IEventBus {
  private record Listener(EventPriority priority, boolean receiveCanceled, Class<?> type, Consumer consumer) {}

  private final List<Listener> listeners = new ArrayList<>();

  @Override
  public <T> void addListener(Consumer<T> listener) {
    addListener(EventPriority.NORMAL, false, (Class<T>) null, listener);
  }

  @Override
  public <T> void addListener(EventPriority priority, Consumer<T> listener) {
    addListener(priority, false, (Class<T>) null, listener);
  }

  @Override
  public <T> void addListener(EventPriority priority, boolean receiveCancelled, Consumer<T> listener) {
    addListener(priority, receiveCancelled, (Class<T>) null, listener);
  }

  @Override
  public <T> void addListener(Class<T> eventType, Consumer<T> listener) {
    addListener(EventPriority.NORMAL, false, eventType, listener);
  }

  @Override
  public synchronized <T> void addListener(EventPriority priority, boolean receiveCancelled, Class<T> eventType, Consumer<T> listener) {
    listeners.add(new Listener(priority, receiveCancelled, eventType, listener));
    listeners.sort(Comparator.comparing(Listener::priority));
  }

  /** Registers all {@link SubscribeEvent} methods of an instance, or the static ones when given a Class */
  @Override
  public void register(Object target) {
    boolean staticOnly = target instanceof Class<?>;
    Class<?> type = staticOnly ? (Class<?>) target : target.getClass();
    for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
      for (Method method : c.getDeclaredMethods()) {
        SubscribeEvent annotation = method.getAnnotation(SubscribeEvent.class);
        if (annotation == null || method.getParameterCount() != 1) {
          continue;
        }
        boolean isStatic = Modifier.isStatic(method.getModifiers());
        if (staticOnly != isStatic && staticOnly) {
          continue;
        }
        if (!staticOnly && isStatic && c != type) {
          // static methods of superclasses are not registered for instances
          continue;
        }
        method.setAccessible(true);
        Class<?> eventType = method.getParameterTypes()[0];
        Object instance = staticOnly ? null : target;
        addListener(annotation.priority(), annotation.receiveCanceled(), (Class) eventType, event -> {
          try {
            method.invoke(isStatic ? null : instance, event);
          } catch (java.lang.reflect.InvocationTargetException e) {
            sneakyThrow(e.getCause());
          } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot access event handler " + method, e);
          }
        });
      }
    }
  }

  @Override
  public <T> T post(T event) {
    List<Listener> snapshot;
    synchronized (this) {
      snapshot = new ArrayList<>(listeners);
    }
    for (Listener listener : snapshot) {
      if (listener.type() != null && !listener.type().isInstance(event)) {
        continue;
      }
      if (event instanceof Event e && e.isCanceled() && !listener.receiveCanceled()) {
        continue;
      }
      try {
        listener.consumer().accept(event);
      } catch (ClassCastException ex) {
        if (listener.type() != null) {
          throw ex;
        }
        // untyped listener that does not accept this event type
      }
    }
    return event;
  }

  @SuppressWarnings("unchecked")
  private static <E extends Throwable> void sneakyThrow(Throwable t) throws E {
    throw (E) t;
  }
}
