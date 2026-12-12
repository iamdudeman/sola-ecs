package technology.sola.ecs;

import org.jspecify.annotations.NullMarked;
import technology.sola.ecs.exception.EcsSystemNotFoundException;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Queue;

/**
 * SolaEcs is a wrapper for a collection of {@link EcsSystem}.
 */
@NullMarked
public class SolaEcs {
  private final List<EcsSystem> ecsSystems = new ArrayList<>();
  private final List<EcsSystem> unmodifiableEcsSystems = Collections.unmodifiableList(ecsSystems);
  private final Queue<Runnable> pendingSystemChanges = new ArrayDeque<>();
  private int updateDepth = 0;
  private World world = new World(1);

  /**
   * Creates an empty {@link SolaEcs}.
   */
  public SolaEcs() {
  }

  /**
   * Creates a new {@link SolaEcs} initialized with a {@link World} and {@link EcsSystem}s.
   *
   * @param initialWorld   the {@code World} to initialize with
   * @param initialSystems the {@code EcsSystem}s to initialize with
   */
  public SolaEcs(World initialWorld, EcsSystem... initialSystems) {
    setWorld(initialWorld);
    addSystems(initialSystems);
  }

  /**
   * Returns the {@link World} the collection of {@link EcsSystem}s is currently acting on.
   *
   * @return the {@code World} that will be updated
   */
  public World getWorld() {
    return world;
  }

  /**
   * Update the {@link World} the collection of {@link EcsSystem}s acts on.
   *
   * @param world the {@code World} to update
   */
  public void setWorld(World world) {
    this.world = world;

    world.update();
  }

  /**
   * Called when the {@link World} should be updated. All active {@link EcsSystem#update} methods will be called.
   * After these updates any {@link Entity} that were mutated will be updated.
   * <p>
   * Systems added or removed while this runs are queued and applied after every system has run, so a removed system
   * still finishes this update and an added system first runs on the next update. Changes to
   * {@link EcsSystem#setActive(boolean)} are not queued; each system's active state is checked when its turn comes.
   *
   * @param deltaTime the delta time between updates
   */
  public void updateWorld(float deltaTime) {
    var world = this.world;

    updateDepth++;

    try {
      for (EcsSystem ecsSystem : ecsSystems) {
        if (ecsSystem.isActive()) {
          ecsSystem.update(world, deltaTime);
        }
      }
    } finally {
      updateDepth--;

      if (updateDepth == 0) {
        applyPendingSystemChanges();
      }
    }

    world.update();
  }

  /**
   * Adds {@link EcsSystem}s to the collection.
   *
   * @param ecsSystems the {@code EcsSystem}s to add
   */
  public void addSystems(EcsSystem... ecsSystems) {
    for (EcsSystem ecsSystem : ecsSystems) {
      addSystem(ecsSystem);
    }
  }

  /**
   * Adds an {@link EcsSystem} to the collection. Systems with the same order run in the order they were added. If
   * called during {@link #updateWorld(float)}, the add is applied after every system has run.
   *
   * @param ecsSystem the {@code EcsSystem} to add
   */
  public void addSystem(EcsSystem ecsSystem) {
    if (updateDepth > 0) {
      pendingSystemChanges.add(() -> addSystemImmediately(ecsSystem));
    } else {
      addSystemImmediately(ecsSystem);
    }
  }

  private void addSystemImmediately(EcsSystem ecsSystem) {
    int insertIndex = 0;

    for (EcsSystem orderedUpdateSystem : ecsSystems) {
      if (ecsSystem.getOrder() < orderedUpdateSystem.getOrder()) {
        break;
      }

      insertIndex++;
    }

    ecsSystems.add(insertIndex, ecsSystem);
  }

  /**
   * Removes an {@link EcsSystem} from the collection. If called during {@link #updateWorld(float)}, the removal is
   * applied after every system has run.
   *
   * @param ecsSystem the {@code EcsSystem} to remove
   */
  public void removeSystem(EcsSystem ecsSystem) {
    if (updateDepth > 0) {
      pendingSystemChanges.add(() -> ecsSystems.remove(ecsSystem));
    } else {
      ecsSystems.remove(ecsSystem);
    }
  }

  private void applyPendingSystemChanges() {
    while (!pendingSystemChanges.isEmpty()) {
      pendingSystemChanges.poll().run();
    }
  }

  /**
   * Returns the {@link EcsSystem} corresponding to the passed class.
   *
   * @param <T>            the type extending {@code EcsSystem}
   * @param ecsSystemClass the class for the desired {@code EcsSystem}
   * @return the {@code EcsSystem}
   * @throws EcsSystemNotFoundException when not found
   */
  public <T extends EcsSystem> T getSystem(Class<T> ecsSystemClass) {
    for (EcsSystem ecsSystem : ecsSystems) {
      if (ecsSystemClass.isInstance(ecsSystem)) {
        return ecsSystemClass.cast(ecsSystem);
      }
    }

    throw new EcsSystemNotFoundException(ecsSystemClass);
  }

  /**
   * Returns a read-only view of the current {@link EcsSystem}s in update order. The view reflects later calls to
   * {@link #addSystem(EcsSystem)} and {@link #removeSystem(EcsSystem)}, which are the only way to change the systems.
   * Changes made during {@link #updateWorld(float)} show up once every system has run.
   *
   * @return an unmodifiable {@link List} of the current {@code EcsSystem}s
   */
  public List<EcsSystem> getSystems() {
    return unmodifiableEcsSystems;
  }

  /**
   * Returns a read-only {@link Iterator} over the current {@link EcsSystem}s in update order. Its
   * {@link Iterator#remove()} is not supported; use {@link #removeSystem(EcsSystem)} instead.
   *
   * @return an {@link Iterator} for the {@link EcsSystem}s
   */
  public Iterator<EcsSystem> systemIterator() {
    return unmodifiableEcsSystems.iterator();
  }

  /**
   * @return an {@link Iterator} for the {@link EcsSystem}s that are currently active
   */
  public Iterator<EcsSystem> activeSystemIterator() {
    return ecsSystems.stream()
      .filter(EcsSystem::isActive)
      .iterator();
  }
}
