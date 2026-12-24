package technology.sola.ecs.cache;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import technology.sola.ecs.Component;

/**
 * Reads {@link Component}s by their id from {@link ComponentTypeIds}, so views can look up the ids of the classes they
 * watch once instead of every time an entity changes.
 */
@NullMarked
@FunctionalInterface
public interface ComponentLookup {
  /**
   * Gets the {@link Component} of an entity.
   *
   * @param entityIndex the index of the entity in its world
   * @param componentId the id of the component's class
   * @return the {@code Component} or null if the entity does not have one of that class
   */
  @Nullable
  Component get(int entityIndex, int componentId);
}
