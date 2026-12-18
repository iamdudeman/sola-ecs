package technology.sola.ecs.view;

import org.jspecify.annotations.NullMarked;
import technology.sola.ecs.Component;
import technology.sola.ecs.Entity;

import java.util.Collection;
import java.util.List;

/**
 * The View class is a container of {@link ViewEntry} that are updated whenever a {@link technology.sola.ecs.World}
 * updates an {@link Entity}'s components that now satisfies or no longer satisfies the {@link List} of watched
 * {@link Component}s.
 *
 * @param <E> the {@link ViewEntry} implementation
 */
@NullMarked
public interface View<E extends ViewEntry> {
  /**
   * Returns an unmodifiable live {@link Collection} of the {@link ViewEntry} in this View. Iteration order is
   * unspecified, but deterministic for the same sequence of world changes. Changing which entities match this view
   * while iterating (such as adding or removing a watched component) may cause a
   * {@link java.util.ConcurrentModificationException}.
   *
   * @return the {@link ViewEntry} in this View
   */
  Collection<E> getEntries();

  /**
   * Checks if this view responds to an {@link Entity} adding or removing the component type
   * or if an entity is deleted while having the component type.
   *
   * @param componentClassToCheck the {@link Component} class to check
   * @return true if view will update
   */
  boolean isWatchingComponent(Class<? extends Component> componentClassToCheck);
}
