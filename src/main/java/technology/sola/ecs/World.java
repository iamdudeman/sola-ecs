package technology.sola.ecs;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import technology.sola.ecs.cache.ComponentTypeIds;
import technology.sola.ecs.cache.EntityNameCache;
import technology.sola.ecs.cache.ViewCache;

import java.util.*;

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
  // null until the first lookup by unique id, so worlds that never use one do not pay for it when creating entities
  private @Nullable Map<String, Entity> uniqueIdToEntityMap = null;
  private final ViewCache viewCache;
  private final ViewBuilder viewBuilder;
  // componentsById[ComponentTypeIds.of(class)][entityIndex], an inner array is null until a component of that class is added
  private @Nullable Component[] @Nullable [] componentsById = new Component[0][];
  // componentClassesById[id] is the class for componentsById[id] (null where componentsById[id] is null)
  private @Nullable Class<? extends Component>[] componentClassesById = newComponentClassArray(0);
  private final Queue<EntityMutation> entityMutations = new ArrayDeque<>();
  private final String baseUuid = UUID.randomUUID().toString().substring(0, 8);
  private long nextGeneratedIdNumber = 0;
  private int currentCapacity;
  private @Nullable Entity[] entities;
  // every index at or after this one has never been used
  private int nextUnusedEntityIndex = 0;
  // stack of indices freed by destroyed entities, reused before any unused index
  private int[] freedEntityIndices = new int[16];
  private int freedEntityIndexCount = 0;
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
    viewCache = new ViewCache(this, this::getComponentById);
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
   * <p>
   * The {@code Entity} is disabled and its name and components are not set until the next {@link #update()}.
   *
   * @param name       the name to initialize this Entity with
   * @param components the {@link Component}s to initialize the Entity with
   * @return a new {@code Entity}
   */
  public Entity createEntity(@Nullable String name, Component... components) {
    return addEntity(new Entity(this, nextOpenEntityIndex(), nextGeneratedIdNumber++), name, components);
  }

  /**
   * Recreates a saved {@link Entity} with its original unique id. This is only meant for loading a saved World, such as
   * in a {@link technology.sola.ecs.io.WorldIo} implementation. Use {@link #createEntity(String, Component...)} for
   * everything else.
   * <p>
   * The unique id must not be used by another {@code Entity} in this World. This is not checked. The {@code Entity} is
   * disabled and its name and components are not set until the next {@link #update()}.
   *
   * @param uniqueId   the unique id the {@code Entity} was saved with
   * @param name       the name to initialize this Entity with
   * @param components the {@link Component}s to initialize the Entity with
   * @return the recreated {@code Entity}
   */
  public Entity restoreEntity(String uniqueId, @Nullable String name, Component... components) {
    return addEntity(new Entity(this, nextOpenEntityIndex(), uniqueId), name, components);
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
   * <p>
   * The first call goes through every {@code Entity} in the world to build a lookup table, which is then kept up to
   * date, so later calls are fast.
   *
   * @param uniqueId the unique id of the {@code Entity}
   * @return the {@code Entity} with desired uniqueId or null if not found
   */
  @Nullable
  public Entity findEntityByUniqueId(String uniqueId) {
    if (uniqueIdToEntityMap == null) {
      uniqueIdToEntityMap = buildUniqueIdToEntityMap();
    }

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
   * <p>
   * This scans every {@code Entity} in the world and builds a new {@code List} each call. For queries that run often,
   * such as every frame in an {@link EcsSystem}, use {@link #view()} instead, which keeps its results up to date as
   * entities change. This method is a better fit for one-off queries or when a snapshot is needed.
   *
   * @param componentClasses array of {@code Component} classes each {@code Entity} will have
   * @return a {@code List} of {@code Entity} each having the desired {@code Component}s
   */
  @SafeVarargs
  public final List<Entity> findEntitiesWithComponents(Class<? extends Component>... componentClasses) {
    List<Entity> entitiesWithAllComponents = new ArrayList<>();
    // resolve each class's component array once instead of once per entity
    @Nullable Component[][] componentArrays = new Component[componentClasses.length][];

    for (int i = 0; i < componentClasses.length; i++) {
      @Nullable Component[] componentsOfType = getComponentsOfType(componentClasses[i]);

      if (componentsOfType == null) {
        // no entity has ever had this component
        return entitiesWithAllComponents;
      }

      componentArrays[i] = componentsOfType;
    }

    for (Entity entity : entities) {
      if (entity == null || entity.isDisabled()) {
        continue;
      }

      int entityIndex = entity.getIndexInWorld();
      boolean hasAllClasses = true;

      for (@Nullable Component[] componentsOfType : componentArrays) {
        if (componentsOfType[entityIndex] == null) {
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

  String buildGeneratedUniqueId(long generatedIdNumber) {
    return baseUuid + generatedIdNumber;
  }

  void addEntityMutation(EntityMutation entityMutation) {
    entityMutations.add(entityMutation);
  }

  void addComponent(int entityIndex, Component component) {
    Class<? extends Component> componentClass = component.getClass();
    var entity = entities[entityIndex];

    if (entity != null) {
      int componentId = ComponentTypeIds.of(componentClass);

      if (componentId >= componentsById.length) {
        int newLength = Math.max(componentId + 1, componentsById.length * 2);

        componentsById = Arrays.copyOf(componentsById, newLength);
        componentClassesById = Arrays.copyOf(componentClassesById, newLength);
      }

      @Nullable Component[] componentsOfType = componentsById[componentId];

      if (componentsOfType == null) {
        componentsOfType = new Component[currentCapacity];
        componentsById[componentId] = componentsOfType;
        componentClassesById[componentId] = componentClass;
      }

      componentsOfType[entityIndex] = component;

      viewCache.updateForAddComponent(entity, componentClass);
    }
  }

  @Nullable
  <T extends Component> T getComponent(int entityIndex, Class<T> componentClass) {
    @Nullable Component[] componentsOfType = getComponentsOfType(componentClass);

    return componentsOfType == null ? null : componentClass.cast(componentsOfType[entityIndex]);
  }

  List<Class<? extends Component>> getCurrentComponents(int entityIndex) {
    List<Class<? extends Component>> currentComponents = new ArrayList<>();

    for (int componentId = 0; componentId < componentsById.length; componentId++) {
      @Nullable Component[] componentsOfType = componentsById[componentId];

      if (componentsOfType != null && componentsOfType[entityIndex] != null) {
        currentComponents.add(Objects.requireNonNull(componentClassesById[componentId]));
      }
    }

    return currentComponents;
  }

  boolean hasComponent(int entityIndex, Class<? extends Component> componentClass) {
    @Nullable Component[] componentsOfType = getComponentsOfType(componentClass);

    return componentsOfType != null && componentsOfType[entityIndex] != null;
  }

  void removeComponent(int entityIndex, Class<? extends Component> componentClass) {
    var entity = entities[entityIndex];

    if (entity != null) {
      @Nullable Component[] componentsOfType = getComponentsOfType(componentClass);

      if (componentsOfType != null) {
        viewCache.updateForRemoveComponent(entity, componentClass);
        componentsOfType[entityIndex] = null;
      }
    }
  }

  void destroy(int entityIndex) {
    // only "destroy" the entity if it actually exists still!
    Entity entity = entities[entityIndex];

    if (entity != null) {
      totalEntityCount--;

      if (uniqueIdToEntityMap != null) {
        uniqueIdToEntityMap.remove(entity.getUniqueId());
      }

      // views are updated for the whole entity by the caller, so components are cleared without updating them
      for (@Nullable Component[] componentsOfType : componentsById) {
        if (componentsOfType != null) {
          componentsOfType[entityIndex] = null;
        }
      }

      entities[entityIndex] = null;
      addFreedEntityIndex(entityIndex);
    }
  }

  @Nullable
  private Component getComponentById(int entityIndex, int componentId) {
    if (componentId >= componentsById.length) {
      return null;
    }

    @Nullable Component[] componentsOfType = componentsById[componentId];

    return componentsOfType == null ? null : componentsOfType[entityIndex];
  }

  @Nullable
  private Component @Nullable [] getComponentsOfType(Class<? extends Component> componentClass) {
    int componentId = ComponentTypeIds.of(componentClass);

    return componentId < componentsById.length ? componentsById[componentId] : null;
  }

  private Entity addEntity(Entity entity, @Nullable String name, Component... components) {
    totalEntityCount++;
    entities[entity.getIndexInWorld()] = entity;

    if (uniqueIdToEntityMap != null) {
      uniqueIdToEntityMap.put(entity.getUniqueId(), entity);
    }

    addEntityMutation(new EntityMutation.Created(
      entity, name, components
    ));

    return entity;
  }

  private Map<String, Entity> buildUniqueIdToEntityMap() {
    Map<String, Entity> map = new HashMap<>((int) (totalEntityCount / 0.75f) + 1);

    for (Entity entity : entities) {
      if (entity != null) {
        map.put(entity.getUniqueId(), entity);
      }
    }

    return map;
  }

  private int nextOpenEntityIndex() {
    if (freedEntityIndexCount > 0) {
      freedEntityIndexCount--;

      return freedEntityIndices[freedEntityIndexCount];
    }

    if (nextUnusedEntityIndex == currentCapacity) {
      resize();
    }

    return nextUnusedEntityIndex++;
  }

  private void addFreedEntityIndex(int entityIndex) {
    if (freedEntityIndexCount == freedEntityIndices.length) {
      freedEntityIndices = Arrays.copyOf(freedEntityIndices, freedEntityIndices.length * 2);
    }

    freedEntityIndices[freedEntityIndexCount] = entityIndex;
    freedEntityIndexCount++;
  }

  private void resize() {
    this.currentCapacity = (int) (currentCapacity * 1.5f) + 1;

    entities = Arrays.copyOf(entities, this.currentCapacity);

    for (int componentId = 0; componentId < componentsById.length; componentId++) {
      @Nullable Component[] componentsOfType = componentsById[componentId];

      if (componentsOfType != null) {
        componentsById[componentId] = Arrays.copyOf(componentsOfType, this.currentCapacity);
      }
    }
  }

  @SuppressWarnings("unchecked")
  private static @Nullable Class<? extends Component>[] newComponentClassArray(int length) {
    return (Class<? extends Component>[]) new Class<?>[length];
  }
}
