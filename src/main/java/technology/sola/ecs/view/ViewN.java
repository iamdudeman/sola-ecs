package technology.sola.ecs.view;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import technology.sola.ecs.Component;
import technology.sola.ecs.Entity;
import technology.sola.ecs.cache.ComponentLookup;
import technology.sola.ecs.cache.ComponentTypeIds;
import technology.sola.ecs.cache.ViewImpl;

import java.util.ArrayList;
import java.util.List;

/**
 * ViewN is a {@link ViewImpl} implementation for {@link ViewEntry} for N many {@link Component}s.
 */
@NullMarked
public class ViewN extends ViewImpl<ViewNEntry> {
  private final ComponentLookup componentLookup;
  private final int[] componentIds;

  /**
   * Creates an instance for desired component classes.
   *
   * @param componentLookup  reads components from the world this view belongs to
   * @param componentClasses the component classes for the view
   */
  public ViewN(ComponentLookup componentLookup, Class<? extends Component>[] componentClasses) {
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
