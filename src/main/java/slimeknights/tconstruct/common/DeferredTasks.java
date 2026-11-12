package slimeknights.tconstruct.common;

import java.util.ArrayList;
import java.util.List;

/** Tasks that run at the end of the current server tick, for work that must not happen while a chunk is still being loaded */
public final class DeferredTasks {
  private static final List<Runnable> QUEUE = new ArrayList<>();

  private DeferredTasks() {}

  /** Queues a task for the end of the tick */
  public static synchronized void later(Runnable task) {
    QUEUE.add(task);
  }

  /** Runs and clears the queued tasks, called by the server tick hook */
  public static void run() {
    List<Runnable> tasks;
    synchronized (DeferredTasks.class) {
      if (QUEUE.isEmpty()) {
        return;
      }
      tasks = new ArrayList<>(QUEUE);
      QUEUE.clear();
    }
    for (Runnable task : tasks) {
      try {
        task.run();
      } catch (RuntimeException e) {
        slimeknights.tconstruct.TConstruct.LOG.error("Deferred task failed", e);
      }
    }
  }
}
