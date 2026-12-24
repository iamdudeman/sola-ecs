package technology.sola.ecs.cache;

import org.jspecify.annotations.NullMarked;
import technology.sola.ecs.Component;
import technology.sola.ecs.Entity;
import technology.sola.ecs.World;
import technology.sola.ecs.view.*;

import java.util.*;
import java.util.function.Supplier;

/**
 * The ViewCache classes handles caching and updating {@link ViewImpl} instances when {@link Entity} modifications are made
 * in a {@link World}.
 */
@NullMarked
public class ViewCache {
  private final Map<ViewKey, ViewImpl<?>> builtViews = new HashMap<>();
  // every view watching a component class, so a component change only touches the views that watch its class
  private final Map<Class<? extends Component>, List<ViewImpl<?>>> viewsByComponentClass = new HashMap<>();
  private final World world;
  private final ComponentLookup componentLookup;

  /**
   * Creates a ViewCache instance for a {@link World}
   *
   * @param world           the {@code World} instance
   * @param componentLookup reads {@link Component}s from the {@code World}
   */
  public ViewCache(World world, ComponentLookup componentLookup) {
    this.world = world;
    this.componentLookup = componentLookup;
  }

  /**
   * Gets a {@link View1} for the desired component class from the cache or creates it if it does not exist.
   *
   * @param c1Class the {@link Component} class
   * @param <C1>    the component type
   * @return the {@code View1}
   */
  @SuppressWarnings("unchecked")
  public <C1 extends Component> View1<C1> createView(Class<C1> c1Class) {
    return (View1<C1>) getCachedViewOrCreate(View1.class, () -> new View1Impl<>(componentLookup, c1Class), new Class[]{
      c1Class
    });
  }

  /**
   * Gets a {@link View2} for the desired component classes from the cache or creates it if it does not exist.
   *
   * @param c1Class the first {@link Component} class
   * @param c2Class the second {@code Component} class
   * @param <C1>    the first component type
   * @param <C2>    the second component type
   * @return the {@code View2}
   */
  @SuppressWarnings("unchecked")
  public <C1 extends Component, C2 extends Component> View2<C1, C2> createView(Class<C1> c1Class, Class<C2> c2Class) {
    return (View2<C1, C2>) getCachedViewOrCreate(View2.class, () -> new View2Impl<>(componentLookup, c1Class, c2Class), new Class[]{
      c1Class, c2Class
    });
  }

  /**
   * Gets a {@link View3} for the desired component classes from the cache or creates it if it does not exist.
   *
   * @param c1Class the first {@link Component} class
   * @param c2Class the second {@code Component} class
   * @param c3Class the third {@code Component} class
   * @param <C1>    the first component type
   * @param <C2>    the second component type
   * @param <C3>    the third component type
   * @return the {@code View3}
   */
  @SuppressWarnings("unchecked")
  public <C1 extends Component, C2 extends Component, C3 extends Component> View3<C1, C2, C3> createView(Class<C1> c1Class, Class<C2> c2Class, Class<C3> c3Class) {
    return (View3<C1, C2, C3>) getCachedViewOrCreate(View3.class, () -> new View3Impl<>(componentLookup, c1Class, c2Class, c3Class), new Class[]{
      c1Class, c2Class, c3Class
    });
  }

  /**
   * Gets a {@link View4} for the desired component classes from the cache or creates it if it does not exist.
   *
   * @param c1Class the first {@link Component} class
   * @param c2Class the second {@code Component} class
   * @param c3Class the third {@code Component} class
   * @param c4Class the fourth {@code Component} class
   * @param <C1>    the first component type
   * @param <C2>    the second component type
   * @param <C3>    the third component type
   * @param <C4>    the fourth component type
   * @return the {@code View4}
   */
  @SuppressWarnings("unchecked")
  public <C1 extends Component, C2 extends Component, C3 extends Component, C4 extends Component> View4<C1, C2, C3, C4> createView(Class<C1> c1Class, Class<C2> c2Class, Class<C3> c3Class, Class<C4> c4Class) {
    return (View4<C1, C2, C3, C4>) getCachedViewOrCreate(View4.class, () -> new View4Impl<>(componentLookup, c1Class, c2Class, c3Class, c4Class), new Class[]{
      c1Class, c2Class, c3Class, c4Class
    });
  }

  /**
   * Gets a {@link ViewN} for the desired component classes from the cache or creates it if it does not exist.
   *
   * @param componentClasses the component classes for the view
   * @return the {@code ViewN}
   */
  @SafeVarargs
  public final ViewN createView(Class<? extends Component>... componentClasses) {
    return (ViewN) getCachedViewOrCreate(ViewN.class, () -> new ViewNImpl(componentLookup, componentClasses), componentClasses);
  }

  /**
   * Destroys the views for these component classes from the cache so that they no longer receive any updates. This
   * drops both the typed view (such as {@link View2}) and the {@link ViewN} for the same classes, if either exists.
   *
   * @param componentClasses the component classes for the view
   */
  public void destroyView(Class<? extends Component>[] componentClasses) {
    List<Class<? extends Component>> classes = List.of(componentClasses);

    builtViews.entrySet().removeIf(entry -> {
      if (entry.getKey().componentClasses().equals(classes)) {
        unregisterView(entry.getValue());
        return true;
      }

      return false;
    });
  }

  /**
   * Updates cached {@link ViewImpl}s for an {@link Entity}'s added {@link Component}.
   *
   * @param entity         the {@code Entity} updated
   * @param componentClass the class of the {@code Component} added to the entity
   */
  public void updateForAddComponent(Entity entity, Class<? extends Component> componentClass) {
    var views = viewsByComponentClass.get(componentClass);

    if (views == null) {
      return;
    }

    for (var view : views) {
      view.updateForAddComponent(entity, componentClass);
    }
  }

  /**
   * Updates cached {@link ViewImpl}s for an {@link Entity}'s removed {@link Component}.
   *
   * @param entity         the {@code Entity} updated
   * @param componentClass the class of the {@code Component} removed from the entity
   */
  public void updateForRemoveComponent(Entity entity, Class<? extends Component> componentClass) {
    var views = viewsByComponentClass.get(componentClass);

    if (views == null) {
      return;
    }

    for (var view : views) {
      view.updateForRemoveComponent(entity, componentClass);
    }
  }

  /**
   * Updates cached {@link ViewImpl}s for an {@link Entity} that was disabled or enabled.
   *
   * @param entity the {@code Entity} update
   */
  public void updateForDisabledStateChange(Entity entity) {
    for (var view : builtViews.values()) {
      view.updateForDisabledStateChange(entity);
    }
  }

  /**
   * Updates cached {@link ViewImpl}s for a deleted {@link Entity}.
   *
   * @param entity the {@code Entity} deleted
   */
  public void updateForDeletedEntity(Entity entity) {
    for (var view : builtViews.values()) {
      view.updateForDeletedEntity(entity);
    }
  }

  private ViewImpl<?> getCachedViewOrCreate(
    Class<?> viewType,
    Supplier<ViewImpl<?>> newViewSupplier,
    Class<? extends Component>[] classes
  ) {
    var key = new ViewKey(viewType, List.of(classes));
    var view = builtViews.get(key);

    if (view == null) {
      view = newViewSupplier.get();
      initializeView(view);
      builtViews.put(key, view);
      registerView(view, key.componentClasses());
    }

    return view;
  }

  private void registerView(ViewImpl<?> view, List<Class<? extends Component>> componentClasses) {
    // a view may list the same class more than once, but should only be updated once per change
    for (var componentClass : new LinkedHashSet<>(componentClasses)) {
      viewsByComponentClass.computeIfAbsent(componentClass, key -> new ArrayList<>()).add(view);
    }
  }

  private void unregisterView(ViewImpl<?> view) {
    // drop empty lists so classes no view watches anymore do not keep an entry
    viewsByComponentClass.values().removeIf(views -> {
      views.remove(view);
      return views.isEmpty();
    });
  }

  private void initializeView(ViewImpl<?> view) {
    for (Entity entity : world.getEntities()) {
      view.addEntryIfValidEntity(entity);
    }
  }

  /**
   * Identifies a cached view by its view type and its ordered component classes. The view type is part of the key
   * because a typed view (such as {@link View2}) and a {@link ViewN} can watch the same classes.
   */
  private record ViewKey(Class<?> viewType, List<Class<? extends Component>> componentClasses) {
  }
}
