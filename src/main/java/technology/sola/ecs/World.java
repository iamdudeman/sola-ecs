package technology.sola.ecs;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import technology.sola.ecs.cache.EntityNameCache;
import technology.sola.ecs.cache.ViewCache;

import java.util.*;
import java.util.function.Function;

/**
 * World contains arrays of {@link Component}s and methods for creating {@link Entity} instances and searching for
 * entities.
 *
 * <h2>Deferred mutations</h2>
 * Creating an {@link Entity} and changing one (adding or removing {@link Component}s, renaming, enabling or disabling,
 * destroying) are queued and only applied, in the order they were made, when {@link #update()} is called.
 * {@link SolaEcs#updateWorld(float)} calls it after all {@link EcsSystem}s have run. A newly created {@code Entity}
 * is returned by {@link #getEntityAtIndex(int)}, {@link #findEntityByUniqueId(String)} and {@link #getEntities()}
 * right away, but until {@code update()} it is disabled, has no {@code Component}s or name, and does not appear in
 * {@link #getEnabledEntities()}, {@link #findEntitiesWithComponents(Class[])}, {@link #findEntityByName(String)} or
 * any {@link technology.sola.ecs.view.View}. See {@link Entity} for details.
 *
 * <h2>Component classes</h2>
 * {@code Component}s are stored under their exact runtime class ({@code component.getClass()}). Lookups by a superclass
 * or interface, such as {@code findEntitiesWithComponents(Base.class)} or a view of {@code Base.class}, will not match
 * a subclass or anonymous-class instance.
 */
@NullMarked
public class World {
  private final EntityNameCache entityNameCache = new EntityNameCache();
  private final Map<String, Entity> uniqueIdToEntityMap = new HashMap<>();
  private final ViewCache viewCache;
  private final ViewBuilder viewBuilder;
  private final Map<Class<? extends Component>, @Nullable Component[]> components = new HashMap<>();
  private final Function<Class<? extends Component>, @Nullable Component[]> componentsMappingFunction = (key) -> new Component[World.this.currentCapacity];
  private final Queue<EntityMutation> entityMutations = new ArrayDeque<>();
  private final String baseUuid = UUID.randomUUID().toString().substring(0, 8);
  private long nextGeneratedUniqueId = 0;
  private int currentCapacity;
  private @Nullable Entity[] entities;
  private int currentEntityIndex = 0;
  private int totalEntityCount = 0;

  /**
   * Creates a new World instance with specified initial capacity of {@link Entity}. When the capacity is reached it will
   * trigger a resize that may be expensive since it will resize all internal arrays of {@link Component}s.
   *
   * @param initialCapacity the initial capacity {@code Entity} in this World, must be greater than 0
   */
  public World(int initialCapacity) {
    if (initialCapacity < 1) {
      throw new IllegalArgumentException("initialCapacity must be a positive integer greater than 0");
    }

    this.currentCapacity = initialCapacity;
    entities = new Entity[initialCapacity];
    viewCache = new ViewCache(this);
    viewBuilder = new ViewBuilder(viewCache);
  }

  /**
   * Gets the current capacity of {@link Entity} for this world. When an entity is created and capacity has
   * been reached, then all internal arrays will be resized to accommodate the new entity.
   *
   * @return the capacity of {@code Entity}
   */
  public int getCurrentCapacity() {
    return currentCapacity;
  }

  /**
   * Gets the current number of {@link Entity} in this World.
   *
   * @return the current number of {@code Entity} in this World
   */
  public int getEntityCount() {
    return totalEntityCount;
  }

  /**
   * Creates a new {@link Entity} inside this World with a random unique id. It is initialized with a set of components.
   *
   * @param components the {@link Component}s to initialize the Entity with
   * @return a new {@code Entity}
   */
  public Entity createEntity(Component... components) {
    return createEntity(null, components);
  }

  /**
   * Creates a new {@link Entity} inside this World with a random unique id. It is initialized with name and components.
   *
   * @param name       the name to initialize this Entity with
   * @param components the {@link Component}s to initialize the Entity with
   * @return a new {@code Entity}
   */
  public Entity createEntity(@Nullable String name, Component... components) {
    return createEntity(null, name, components);
  }

  /**
   * Creates a new {@link Entity} inside this World with a set unique id. It is initialized with name and components. If
   * the provided unique id is null, then one will be generated.
   * <p>
   * The {@code Entity} is disabled and its name and components are not set until the next {@link #update()}.
   *
   * @param uniqueId   the unique id to initialize this Entity with or null to generate one automatically
   * @param name       the name to initialize this Entity with
   * @param components the {@link Component}s to initialize the Entity with
   * @return a new {@code Entity}
   */
  public Entity createEntity(@Nullable String uniqueId, @Nullable String name, Component... components) {
    totalEntityCount++;

    var entityIndex = nextOpenEntityIndex();
    String entityUniqueId = uniqueId == null ? baseUuid + nextGeneratedUniqueId++ : uniqueId;
    Entity entity = new Entity(this, entityIndex, entityUniqueId);

    entities[entity.getIndexInWorld()] = entity;
    uniqueIdToEntityMap.put(entityUniqueId, entity);

    addEntityMutation(new EntityMutation.Created(
      entity, name, components
    ));

    return entity;
  }

  /**
   * Gets an {@link Entity} by index or null if one is not present.
   *
   * @param index the index of the {@code Entity} to retrieve
   * @return the {@code Entity}
   */
  @Nullable
  public Entity getEntityAtIndex(int index) {
    return entities[index];
  }

  /**
   * Searches for an {@link Entity} by its name. Returns null if not found.
   *
   * @param name the name of the {@code Entity}
   * @return the {@code Entity} with desired name or null if not found
   */
  @Nullable
  public Entity findEntityByName(String name) {
    return entityNameCache.get(name);
  }

  /**
   * Searches for an {@link Entity} by its unique id. Returns null if not found.
   *
   * @param uniqueId the unique id of the {@code Entity}
   * @return the {@code Entity} with desired uniqueId or null if not found
   */
  @Nullable
  public Entity findEntityByUniqueId(String uniqueId) {
    return uniqueIdToEntityMap.get(uniqueId);
  }

  /**
   * Gets a {@link List} of all {@link Entity} in the world even if they are disabled.
   *
   * @return a {@code List} of all {@code Entity}
   */
  public List<Entity> getEntities() {
    List<Entity> entityList = new ArrayList<>(entities.length);

    for (Entity entity : entities) {
      if (entity != null) {
        entityList.add(entity);
      }
    }

    return entityList;
  }

  /**
   * Gets a {@link List} of all {@link Entity} in the world that are not disabled.
   *
   * @return a {@code List} of all enabled {@code Entity}
   */
  public List<Entity> getEnabledEntities() {
    List<Entity> entityList = new ArrayList<>(entities.length);

    for (Entity entity : entities) {
      if (entity != null && !entity.isDisabled()) {
        entityList.add(entity);
      }
    }

    return entityList;
  }

  /**
   * Gets a {@link List} of {@link Entity} where each {@code Entity} has all of the {@link Component} classes searched for
   * and is not disabled.
   *
   * @param componentClasses array of {@code Component} classes each {@code Entity} will have
   * @return a {@code List} of {@code Entity} each having the desired {@code Component}s
   */
  @SafeVarargs
  public final List<Entity> findEntitiesWithComponents(Class<? extends Component>... componentClasses) {
    List<Entity> entitiesWithAllComponents = new ArrayList<>();

    for (Entity entity : entities) {
      if (entity == null || entity.isDisabled()) {
        continue;
      }

      boolean hasAllClasses = true;

      for (Class<? extends Component> componentClass : componentClasses) {
        if (getComponent(entity.getIndexInWorld(), componentClass) == null) {
          hasAllClasses = false;
          break;
        }
      }

      if (hasAllClasses) {
        entitiesWithAllComponents.add(entity);
      }
    }

    return entitiesWithAllComponents;
  }

  /**
   * Returns this World's shared {@link ViewBuilder} for getting a {@link technology.sola.ecs.view.View} of
   * {@link technology.sola.ecs.view.ViewEntry} with desired {@link Component}s. Views are cached: asking for the same
   * {@code Component} classes again returns the same {@code View} instance, which is kept up to date as entities change
   * until it is dropped via {@link #dropView(Class[])}.
   *
   * @return the shared {@code ViewBuilder} instance
   */
  public ViewBuilder view() {
    return viewBuilder;
  }

  /**
   * Drops the views with desired {@link Component}s if they exist, both the typed view (such as
   * {@link technology.sola.ecs.view.View2}) and the {@link technology.sola.ecs.view.ViewN} for the same classes. Any
   * previous instance of these views will no longer receive updates.
   *
   * @param componentClasses the component classes for the view to drop
   */
  @SafeVarargs
  public final void dropView(Class<? extends Component>... componentClasses) {
    viewCache.destroyView(componentClasses);
  }

  /**
   * Applies all queued {@link Entity} mutations (creation, component changes, name and disabled state changes, and
   * destruction) in the order they were made. Should be called at the end of a frame;
   * {@link SolaEcs#updateWorld(float)} calls it after all {@link EcsSystem}s have run.
   *
   * @throws technology.sola.ecs.exception.EntityNameAlreadyInUseException if a queued name is already used by another
   *                                                                       {@link Entity}; mutations queued after it
   *                                                                       remain queued
   */
  public void update() {
    while (!entityMutations.isEmpty()) {
      entityMutations.poll().apply(this, viewCache, entityNameCache);
    }
  }

  void addEntityMutation(EntityMutation entityMutation) {
    entityMutations.add(entityMutation);
  }

  void addComponent(int entityIndex, Component component) {
    Class<? extends Component> componentClass = component.getClass();
    var entity = entities[entityIndex];

    if (entity != null) {
      @Nullable Component[] componentsOfType = components.computeIfAbsent(
        componentClass,
        componentsMappingFunction
      );

      componentsOfType[entityIndex] = component;

      viewCache.updateForAddComponent(entity, componentClass);
    }
  }

  @Nullable
  <T extends Component> T getComponent(int entityIndex, Class<T> componentClass) {
    @Nullable Component[] componentsOfType = components.get(componentClass);

    return componentsOfType == null ? null : componentClass.cast(componentsOfType[entityIndex]);
  }

  List<Class<? extends Component>> getCurrentComponents(int entityIndex) {
    List<Class<? extends Component>> currentComponents = new ArrayList<>();

    for (var entry : components.entrySet()) {
      if (entry.getValue()[entityIndex] != null) {
        currentComponents.add(entry.getKey());
      }
    }

    return currentComponents;
  }

  boolean hasComponent(int entityIndex, Class<? extends Component> componentClass) {
    @Nullable Component[] componentsOfType = components.get(componentClass);

    return componentsOfType != null && componentsOfType[entityIndex] != null;
  }

  void removeComponent(int entityIndex, Class<? extends Component> componentClass, boolean updateViewCache) {
    var entity = entities[entityIndex];

    if (entity != null) {
      components.computeIfPresent(componentClass, (key, componentArray) -> {
        if (updateViewCache) {
          viewCache.updateForRemoveComponent(entity, componentClass);
        }
        componentArray[entityIndex] = null;

        return componentArray;
      });
    }
  }

  void destroy(int entityIndex) {
    // only "destroy" the entity if it actually exists still!
    Entity entity = entities[entityIndex];

    if (entity != null) {
      totalEntityCount--;
      // only remove the mapping if it still points at this entity (another entity may have been given the same id)
      uniqueIdToEntityMap.remove(entity.getUniqueId(), entity);

      for (var componentClass : getCurrentComponents(entityIndex)) {
        removeComponent(entityIndex, componentClass, false);
      }

      entities[entityIndex] = null;
    }
  }

  private int nextOpenEntityIndex() {
    int totalEntityCounter = 1; // Starting at 1 for this entity being created

    while (entities[currentEntityIndex] != null) {
      currentEntityIndex = (currentEntityIndex + 1) % currentCapacity;
      totalEntityCounter++;

      if (totalEntityCounter > currentCapacity) {
        // every slot is taken, so the first new slot is the old capacity
        int previousCapacity = currentCapacity;

        resize();
        currentEntityIndex = previousCapacity;

        return currentEntityIndex;
      }
    }

    return currentEntityIndex;
  }

  private void resize() {
    this.currentCapacity = (int) (currentCapacity * 1.5f) + 1;

    entities = Arrays.copyOf(entities, this.currentCapacity);

    for (var entry : components.entrySet()) {
      entry.setValue(Arrays.copyOf(entry.getValue(), this.currentCapacity));
    }
  }
}
