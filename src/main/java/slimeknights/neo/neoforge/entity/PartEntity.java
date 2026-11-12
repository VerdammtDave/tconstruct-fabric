package slimeknights.neo.neoforge.entity;

import net.minecraft.world.entity.Entity;

/** Entity that is part of a bigger entity (ender dragon style multipart). Vanilla's dragon parts are not subclasses of this. */
public abstract class PartEntity<T extends Entity> extends Entity {
  private final T parent;

  protected PartEntity(T parent) {
    super(parent.getType(), parent.level());
    this.parent = parent;
  }

  public T getParent() {
    return parent;
  }
}
