package technology.sola.ecs.view;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import technology.sola.ecs.Component;
import technology.sola.ecs.Entity;
import technology.sola.ecs.cache.ComponentLookup;
import technology.sola.ecs.cache.ComponentTypeIds;
import technology.sola.ecs.cache.ViewImpl;

import java.util.List;

/**
 * View2 is a {@link ViewImpl} implementation for {@link ViewEntry} for two {@link Component}.
 *
 * @param <C1> the first component type
 * @param <C2> the second component type
 */
@NullMarked
public class View2<C1 extends Component, C2 extends Component> extends ViewImpl<View2Entry<C1, C2>> {
  private final ComponentLookup componentLookup;
  private final int c1Id;
  private final int c2Id;

  /**
   * Creates an instance of View2.
   *
   * @param componentLookup reads components from the world this view belongs to
   * @param c1Class         the first {@link Component} class this view watches
   * @param c2Class         the second component class this view watches
   */
  public View2(ComponentLookup componentLookup, Class<C1> c1Class, Class<C2> c2Class) {
    super(List.of(c1Class, c2Class));
    this.componentLookup = componentLookup;
    this.c1Id = ComponentTypeIds.of(c1Class);
    this.c2Id = ComponentTypeIds.of(c2Class);
  }

  @Override
  @Nullable
  @SuppressWarnings("unchecked") // components are stored under their exact class, so the id guarantees the type
  protected View2Entry<C1, C2> createEntryFromEntity(Entity entity) {
    int entityIndex = entity.getIndexInWorld();

    C1 c1 = (C1) componentLookup.get(entityIndex, c1Id);
    if (c1 == null) return null;

    C2 c2 = (C2) componentLookup.get(entityIndex, c2Id);
    if (c2 == null) return null;

    return new View2Entry<>(entity, c1, c2);
  }
}
