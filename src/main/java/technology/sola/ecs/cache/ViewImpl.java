package technology.sola.ecs.cache;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import technology.sola.ecs.Component;
import technology.sola.ecs.Entity;
import technology.sola.ecs.view.View;
import technology.sola.ecs.view.ViewEntry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * The View class is a container of {@link ViewEntry} that are updated whenever a {@link technology.sola.ecs.World}
 * updates an {@link Entity}'s components that now satisfies or no longer satisfies the {@link List} of watched
 * {@link Component}s.
 *
 * @param <E> the {@link ViewEntry} implementation
 */
@NullMarked
abstract class ViewImpl<E extends ViewEntry> implements View<E> {
  /**
   * The component classes for the view.
   */
  protected final List<Class<? extends Component>> componentClasses;
  private static final int NOT_PRESENT = -1;
  private static final int INITIAL_SIZE = 16;

  // dense storage of entries, iterated in order (swap-remove keeps it packed)
  private final List<E> entries = new ArrayList<>();
  private final Collection<E> unmodifiableEntries = Collections.unmodifiableList(entries);
  // entityIndexForPosition[position] is the entity index of entries.get(position)
  private int[] entityIndexForPosition = new int[INITIAL_SIZE];
  // positionForEntityIndex[entityIndex] is the position in entries, or NOT_PRESENT
  private int[] positionForEntityIndex = newPositionArray(INITIAL_SIZE);

  /**
   * Creates a new view watching desired components.
   *
   * @param componentClasses the {@link Component} classes to watch
   */
  ViewImpl(List<Class<? extends Component>> componentClasses) {
    this.componentClasses = componentClasses;
  }

  /**
   * Returns an unmodifiable live {@link Collection} of the {@link ViewEntry} in this View. Iteration order is
   * unspecified, but deterministic for the same sequence of world changes.
   *
   * @return the {@link ViewEntry} in this View
   */
  @Override
  public Collection<E> getEntries() {
    return unmodifiableEntries;
  }

  /**
   * Checks if this view responds to an {@link Entity} adding or removing the component type
   * or if an entity is deleted while having the component type.
   *
   * @param componentClassToCheck the {@link Component} class to check
   * @return true if view will update
   */
  public boolean isWatchingComponent(Class<? extends Component> componentClassToCheck) {
    for (var componentClass : componentClasses) {
      if (componentClass.equals(componentClassToCheck)) {
        return true;
      }
    }

    return false;
  }

  /**
   * Creates an {@link ViewEntry} from a {@link Entity}.
   *
   * @param entity the {@code Entity }to create a {@code ViewEntry} from
   * @return the {@code ViewEntry}
   */
  @Nullable
  protected abstract E createEntryFromEntity(Entity entity);

  void addEntryIfValidEntity(Entity entity) {
    if (entity.isDisabled()) {
      return;
    }

    E entry = createEntryFromEntity(entity);

    if (entry != null) {
      putEntry(entity.getIndexInWorld(), entry);
    }
  }

  void updateForAddComponent(Entity entity, Class<? extends Component> componentClass) {
    if (isWatchingComponent(componentClass)) {
      // if the entity is already in this view its entry is overwritten in place, so replacing a component keeps the order
      addEntryIfValidEntity(entity);
    }
  }

  void updateForRemoveComponent(Entity entity, Class<? extends Component> componentClass) {
    if (isWatchingComponent(componentClass)) {
      updateForDeletedEntity(entity);
    }
  }

  void updateForDisabledStateChange(Entity entity) {
    if (entity.isDisabled()) {
      updateForDeletedEntity(entity);
    } else {
      addEntryIfValidEntity(entity);
    }
  }

  void updateForDeletedEntity(Entity entity) {
    int entityIndex = entity.getIndexInWorld();

    if (entityIndex >= positionForEntityIndex.length) {
      return;
    }

    int position = positionForEntityIndex[entityIndex];

    if (position == NOT_PRESENT) {
      return;
    }

    int lastPosition = entries.size() - 1;

    if (position != lastPosition) {
      int movedEntityIndex = entityIndexForPosition[lastPosition];

      entries.set(position, entries.get(lastPosition));
      entityIndexForPosition[position] = movedEntityIndex;
      positionForEntityIndex[movedEntityIndex] = position;
    }

    entries.remove(lastPosition);
    positionForEntityIndex[entityIndex] = NOT_PRESENT;
  }

  private void putEntry(int entityIndex, E entry) {
    if (entityIndex >= positionForEntityIndex.length) {
      int oldLength = positionForEntityIndex.length;
      int newLength = Math.max(oldLength * 2, entityIndex + 1);

      positionForEntityIndex = Arrays.copyOf(positionForEntityIndex, newLength);
      Arrays.fill(positionForEntityIndex, oldLength, newLength, NOT_PRESENT);
    }

    int existingPosition = positionForEntityIndex[entityIndex];

    if (existingPosition != NOT_PRESENT) {
      entries.set(existingPosition, entry);
      return;
    }

    int position = entries.size();

    if (position >= entityIndexForPosition.length) {
      entityIndexForPosition = Arrays.copyOf(entityIndexForPosition, entityIndexForPosition.length * 2);
    }

    entries.add(entry);
    entityIndexForPosition[position] = entityIndex;
    positionForEntityIndex[entityIndex] = position;
  }

  private static int[] newPositionArray(int size) {
    int[] array = new int[size];

    Arrays.fill(array, NOT_PRESENT);

    return array;
  }
}
