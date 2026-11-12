package slimeknights.neo.bus.api;

/** Base class of all emulated events. Cancelling is only meaningful for events implementing {@link ICancellableEvent}. */
public abstract class Event {
  private boolean canceled = false;

  public boolean isCanceled() {
    return canceled;
  }

  public void setCanceled(boolean canceled) {
    this.canceled = canceled;
  }

  public void setCanceled() {
    this.canceled = true;
  }
}
