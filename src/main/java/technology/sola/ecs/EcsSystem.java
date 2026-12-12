package technology.sola.ecs;

import org.jspecify.annotations.NullMarked;

/**
 * Acts on a group of {@link Entity} that contain a set of {@link Component}.
 */
@NullMarked
public abstract class EcsSystem {
  private boolean isActive = true;

  /**
   * Called to update the state of {@link Component}s attached to an {@link Entity}.
   * <p>
   * Implementations will usually get a view via {@link World#view()} to get {@code Entity} instances that have
   * a particular {@code Component} set to work on.
   *
   * @param world     the {@link World}
   * @param deltaTime the delta time between the last frame and the current frame
   */
  public abstract void update(World world, float deltaTime);

  /**
   * Gets the order of this System. A higher value means it will be run later in the queue.
   *
   * @return the order of this system
   */
  public int getOrder() {
    return 0;
  }

  /**
   * Returns true if this {@link EcsSystem} is active.
   *
   * @return the active state of this system
   */
  public boolean isActive() {
    return isActive;
  }

  /**
   * Sets the active state of this {@link EcsSystem}. Unlike adding or removing a system, this is not queued: it takes
   * effect immediately, even during {@link SolaEcs#updateWorld(float)}. A system turned off by an earlier system in
   * the same update is skipped for the rest of that update, and a system turned on runs when its turn comes.
   *
   * @param isActive the new active state
   */
  public void setActive(boolean isActive) {
    this.isActive = isActive;
  }
}
