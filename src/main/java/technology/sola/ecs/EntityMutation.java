package technology.sola.ecs;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import technology.sola.ecs.cache.EntityNameCache;
import technology.sola.ecs.cache.ViewCache;

/**
 * A queued change to an {@link Entity}. Each mutation holds the {@code Entity} it was made on and is skipped if that
 * {@code Entity} is no longer alive when applied, so a stale reference never affects a new {@code Entity} that reused
 * its index.
 */
@NullMarked
interface EntityMutation {
  void apply(World world, ViewCache viewCache, EntityNameCache entityNameCache);

  record Created(
    Entity entity,
    @Nullable String name,
    Component[] initialComponents
  ) implements EntityMutation {
    @Override
    public void apply(World world, ViewCache viewCache, EntityNameCache entityNameCache) {
      if (entity.isAlive()) {
        entityNameCache.checkNameAvailable(entity, name);
        entity.setDisabledImmediately(false);

        // update the name cache if a name was set
        if (name != null) {
          entity.setNameImmediately(name);
          entityNameCache.update(entity, null);
        }

        // update components
        for (Component component : initialComponents) {
          world.addComponent(entity.getIndexInWorld(), component);
        }
      }
    }
  }

  record Name(
    Entity entity,
    @Nullable String name
  ) implements EntityMutation {
    @Override
    public void apply(World world, ViewCache viewCache, EntityNameCache entityNameCache) {
      if (entity.isAlive()) {
        entityNameCache.checkNameAvailable(entity, name);

        var previousName = entity.getName();

        entity.setNameImmediately(name);
        entityNameCache.update(entity, previousName);
      }
    }
  }

  record Disable(
    Entity entity,
    boolean isDisabled
  ) implements EntityMutation {
    @Override
    public void apply(World world, ViewCache viewCache, EntityNameCache entityNameCache) {
      if (entity.isAlive()) {
        entity.setDisabledImmediately(isDisabled);
        viewCache.updateForDisabledStateChange(entity);
      }
    }
  }

  record Destroy(
    Entity entity
  ) implements EntityMutation {
    @Override
    public void apply(World world, ViewCache viewCache, EntityNameCache entityNameCache) {
      if (entity.isAlive()) {
        // views are updated first since the view cache uses the entity's components to find the views holding it
        viewCache.updateForDeletedEntity(entity);
        world.destroy(entity.getIndexInWorld());
        entityNameCache.remove(entity.getName());
      }
    }
  }

  record AddComponent(
    Entity entity,
    Component component
  ) implements EntityMutation {
    @Override
    public void apply(World world, ViewCache viewCache, EntityNameCache entityNameCache) {
      if (entity.isAlive()) {
        world.addComponent(entity.getIndexInWorld(), component);
      }
    }
  }

  record RemoveComponent(
    Entity entity,
    Class<? extends Component> componentClass
  ) implements EntityMutation {
    @Override
    public void apply(World world, ViewCache viewCache, EntityNameCache entityNameCache) {
      if (entity.isAlive()) {
        world.removeComponent(entity.getIndexInWorld(), componentClass, true);
      }
    }
  }
}
