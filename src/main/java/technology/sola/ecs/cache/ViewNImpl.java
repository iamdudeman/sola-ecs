package technology.sola.ecs.cache;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import technology.sola.ecs.Component;
import technology.sola.ecs.Entity;
import technology.sola.ecs.view.ViewN;
import technology.sola.ecs.view.ViewNEntry;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link ViewImpl} implementation of {@link ViewN}.
 */
@NullMarked
class ViewNImpl extends ViewImpl<ViewNEntry> implements ViewN {
  private final ComponentLookup componentLookup;
  private final int[] componentIds;

  /**
   * Creates an instance for desired component classes.
   *
   * @param componentLookup  reads components from the world this view belongs to
   * @param componentClasses the component classes for the view
   */
  ViewNImpl(ComponentLookup componentLookup, Class<? extends Component>[] componentClasses) {
    super(List.of(componentClasses));
    this.componentLookup = componentLookup;
    this.componentIds = new int[componentClasses.length];

    for (int i = 0; i < componentClasses.length; i++) {
      componentIds[i] = ComponentTypeIds.of(componentClasses[i]);
    }
  }

  @Override
  protected @Nullable ViewNEntry createEntryFromEntity(Entity entity) {
    int entityIndex = entity.getIndexInWorld();
    List<Component> components = new ArrayList<>(componentIds.length);

    for (int componentId : componentIds) {
      var component = componentLookup.get(entityIndex, componentId);

      if (component == null) {
        return null;
      }

      components.add(component);
    }

    return new ViewNEntry(entity, components);
  }
}
