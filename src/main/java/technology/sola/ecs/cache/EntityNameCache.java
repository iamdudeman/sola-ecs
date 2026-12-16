package technology.sola.ecs.cache;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import technology.sola.ecs.Entity;
import technology.sola.ecs.exception.EntityNameAlreadyInUseException;

import java.util.HashMap;
import java.util.Map;

/**
 * The EntityNameCache class handles caching {@link Entity} by their name for quicker searching by name.
 */
@NullMarked
public class EntityNameCache {
  private final Map<String, Entity> nameToEntityMap = new HashMap<>();

  /**
   * Returns the {@link Entity} with desired name or null if not found.
   *
   * @param name the name to check the cache for
   * @return the desired {@code Entity} or null
   */
  @Nullable
  public Entity get(String name) {
    return nameToEntityMap.get(name);
  }

  /**
   * Checks that a name can be given to an {@link Entity}. Names must be unique, so a name is only available if no
   * other {@code Entity} currently has it.
   *
   * @param entity the {@code Entity} that will be given the name
   * @param name   the name to check, null is always available
   * @throws EntityNameAlreadyInUseException if a different {@code Entity} already has the name
   */
  public void checkNameAvailable(Entity entity, @Nullable String name) {
    if (name == null) {
      return;
    }

    Entity owner = nameToEntityMap.get(name);

    if (owner != null && owner != entity) {
      throw new EntityNameAlreadyInUseException(name, owner.getUniqueId(), entity.getUniqueId());
    }
  }

  /**
   * Updates the cache for an {@link Entity} using its previous name as reference. This will remove the entity from its
   * previous name and add it to its new one.
   *
   * @param entity       the {@code Entity} to update the cache for
   * @param previousName the previous name of the {@code Entity}
   */
  public void update(Entity entity, @Nullable String previousName) {
    remove(previousName);

    String name = entity.getName();

    if (name != null) {
      nameToEntityMap.put(name, entity);
    }
  }

  /**
   * Removes an {@link Entity} from the cache by its name.
   *
   * @param name the name of the {@code Entity} to remove
   */
  public void remove(@Nullable String name) {
    if (name != null) {
      nameToEntityMap.remove(name);
    }
  }
}
