package technology.sola.ecs;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * An Entity is identified by its index in the {@link World} that ties a set of {@link Component}s together.
 *
 * <h2>Deferred mutations</h2>
 * Changes made through an Entity ({@link #addComponent(Component)}, {@link #removeComponent(Class)},
 * {@link #setName(String)}, {@link #setDisabled(boolean)} and {@link #destroy()}), as well as the name and components
 * passed to {@link World#createEntity(String, Component...)}, are queued. They are applied in the order they
 * were made when {@link World#update()} is called ({@link SolaEcs#updateWorld(float)} calls it after all
 * {@link EcsSystem}s have run). Until then, reads return the previous state. For example, after
 * {@code createEntity(...)} or {@code addComponent(...)} and before {@code World.update()}:
 * <ul>
 *   <li>{@link #getComponent(Class)} returns {@code null} and {@link #hasComponent(Class)} returns {@code false}
 *   for the new component</li>
 *   <li>{@link #isDisabled()} returns {@code true} for a newly created Entity</li>
 *   <li>{@link #getName()} returns the previous name (or {@code null} for a new Entity) and
 *   {@link World#findEntityByName(String)} does not find the new name</li>
 *   <li>{@link technology.sola.ecs.view.View}s do not include the change</li>
 *   <li>{@link #isAlive()} still returns {@code true} after {@link #destroy()} is called</li>
 * </ul>
 *
 * <h2>Component classes</h2>
 * A Component is stored under its exact runtime class ({@code component.getClass()}), not under any superclass or
 * interface it extends or implements. {@code getComponent(Base.class)} will not find an instance of a subclass of
 * {@code Base} or of an anonymous class, and {@code removeComponent(Base.class)} will not remove it. Adding a Component
 * whose exact class is already present on this Entity replaces the existing instance.
 */
@NullMarked
public class Entity {
  private final int entityIndex;
  private final World world;
  // only used to build the unique id when it is first needed, unused if the unique id was set when created
  private final long generatedIdNumber;
  @Nullable
  private String uniqueId;
  @Nullable
  private String name = null;
  private boolean isDisabled = true;

  /**
   * Gets the integer id of this Entity.
   *
   * @return the id of this Entity
   */
  public int getIndexInWorld() {
    return entityIndex;
  }

  /**
   * Gets the unique id of this entity that persists through serialization and deserialization.
   *
   * @return the unique id of the Entity
   */
  public String getUniqueId() {
    if (uniqueId == null) {
      uniqueId = world.buildGeneratedUniqueId(generatedIdNumber);
    }

    return uniqueId;
  }

  /**
   * Gets the name of this Entity. A name is optional and will be null if not manually set.
   *
   * @return the name of the Entity
   */
  @Nullable
  public String getName() {
    return name;
  }

  /**
   * Queues setting the name of this Entity. A name can be used to look up an Entity via
   * {@link World#findEntityByName(String)}. The change is applied on the next {@link World#update()}.
   * <p>
   * Names must be unique within a World. If another Entity has this name when the change is applied, then
   * {@link World#update()} throws {@link technology.sola.ecs.exception.EntityNameAlreadyInUseException}.
   *
   * @param name the name of the Entity
   * @return this Entity
   */
  public Entity setName(@Nullable String name) {
    world.addEntityMutation(new EntityMutation.Name(this, name));

    return this;
  }

  /**
   * Returns whether this Entity still exists in its {@link World}. An Entity is alive from the moment it is created
   * until a queued {@link #destroy()} is applied by {@link World#update()}. Once an Entity is no longer alive, its index
   * may be reused by a new Entity. A stale reference is safe to use: mutations made through it are ignored and reads
   * of its {@link Component}s return nothing, so it never affects the new Entity.
   *
   * @return true if this Entity still exists in its {@code World}
   */
  public boolean isAlive() {
    return world.getEntityAtIndex(entityIndex) == this;
  }

  /**
   * Returns whether this Entity should be considered disabled or not. A newly created Entity is disabled until
   * {@link World#update()} is called.
   *
   * @return true if this Entity is disabled
   */
  public boolean isDisabled() {
    return isDisabled;
  }

  /**
   * Queues an update to the disabled state of this Entity. The change is applied on the next {@link World#update()}.
   *
   * @param disabled the new disabled state of this Entity
   * @return this
   */
  public Entity setDisabled(boolean disabled) {
    world.addEntityMutation(new EntityMutation.Disable(this, disabled));

    return this;
  }

  /**
   * Queues adding a {@link Component} to this Entity. The change is applied on the next {@link World#update()}. The
   * {@code Component} is stored under its exact class ({@code component.getClass()}) and replaces any
   * {@code Component} of that exact class already on this Entity.
   *
   * @param component the {@code Component} to add
   * @return this Entity
   */
  public Entity addComponent(Component component) {
    world.addEntityMutation(new EntityMutation.AddComponent(this, component));

    return this;
  }

  /**
   * Queues removing a {@link Component} from this Entity. The change is applied on the next {@link World#update()}.
   * The class must be the exact class the {@code Component} was added as; a superclass or interface will not match.
   *
   * @param componentClassToRemove the Class of the {@code Component} to remove
   * @return this Entity
   */
  public Entity removeComponent(Class<? extends Component> componentClassToRemove) {
    world.addEntityMutation(new EntityMutation.RemoveComponent(this, componentClassToRemove));

    return this;
  }

  /**
   * Gets a {@link Component} instance for the class passed in. The class must be the exact class the
   * {@code Component} was added as; a superclass or interface will not match. A {@code Component} added since the last
   * {@link World#update()} is not returned yet. Returns null if this Entity is no longer {@link #isAlive() alive}.
   *
   * @param componentClass the class of the {@code Component} to get
   * @param <T>            the type of the {@code Component} class to get
   * @return the {@code Component} instance or null
   */
  @Nullable
  public <T extends Component> T getComponent(Class<T> componentClass) {
    return isAlive() ? world.getComponent(entityIndex, componentClass) : null;
  }

  /**
   * Returns true if this {@link Entity} has the {@link Component}. The class must be the exact class the
   * {@code Component} was added as, and changes queued since the last {@link World#update()} are not reflected.
   * Returns false if this Entity is no longer {@link #isAlive() alive}.
   *
   * @param <T>            the type extending {@code Component}
   * @param componentClass {@code Component} class to check for
   * @return true if {@code Entity} has the {@code Component}
   */
  public <T extends Component> boolean hasComponent(Class<T> componentClass) {
    return isAlive() && world.hasComponent(entityIndex, componentClass);
  }

  /**
   * Returns a list of the current {@link Component} classes that this entity has. Returns an empty list if this Entity
   * is no longer {@link #isAlive() alive}.
   *
   * @return the list of {@code Component} classes
   */
  public List<Class<? extends Component>> getCurrentComponents() {
    return isAlive() ? world.getCurrentComponents(entityIndex) : List.of();
  }

  /**
   * Queues this Entity for destruction. The Entity is destroyed on the next {@link World#update()}, which typically
   * happens at the end of the current frame.
   */
  public void destroy() {
    world.addEntityMutation(new EntityMutation.Destroy(this));
  }

  void setNameImmediately(@Nullable String name) {
    this.name = name;
  }

  void setDisabledImmediately(boolean disabled) {
    isDisabled = disabled;
  }

  Entity(World world, int entityIndex, String uniqueId) {
    this.world = world;
    this.entityIndex = entityIndex;
    this.uniqueId = uniqueId;
    this.generatedIdNumber = -1;
  }

  Entity(World world, int entityIndex, long generatedIdNumber) {
    this.world = world;
    this.entityIndex = entityIndex;
    this.uniqueId = null;
    this.generatedIdNumber = generatedIdNumber;
  }
}
