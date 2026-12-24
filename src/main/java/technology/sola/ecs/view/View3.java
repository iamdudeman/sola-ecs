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
 * View3 is a {@link ViewImpl} implementation for {@link ViewEntry} for three {@link Component}.
 *
 * @param <C1> the first component type
 * @param <C2> the second component type
 * @param <C3> the third component type
 */
@NullMarked
public class View3<C1 extends Component, C2 extends Component, C3 extends Component> extends ViewImpl<View3Entry<C1, C2, C3>> {
  private final ComponentLookup componentLookup;
  private final int c1Id;
  private final int c2Id;
  private final int c3Id;

  /**
   * Creates an instance of View3.
   *
   * @param componentLookup reads components from the world this view belongs to
   * @param c1Class         the first {@link Component} class this view watches
   * @param c2Class         the second component class this view watches
   * @param c3Class         the third class component class this view watches
   */
  public View3(ComponentLookup componentLookup, Class<C1> c1Class, Class<C2> c2Class, Class<C3> c3Class) {
    super(List.of(c1Class, c2Class, c3Class));
    this.componentLookup = componentLookup;
    this.c1Id = ComponentTypeIds.of(c1Class);
    this.c2Id = ComponentTypeIds.of(c2Class);
    this.c3Id = ComponentTypeIds.of(c3Class);
  }

  @Override
  @Nullable
  @SuppressWarnings("unchecked") // components are stored under their exact class, so the id guarantees the type
  protected View3Entry<C1, C2, C3> createEntryFromEntity(Entity entity) {
    int entityIndex = entity.getIndexInWorld();

    C1 c1 = (C1) componentLookup.get(entityIndex, c1Id);
    if (c1 == null) return null;

    C2 c2 = (C2) componentLookup.get(entityIndex, c2Id);
    if (c2 == null) return null;

    C3 c3 = (C3) componentLookup.get(entityIndex, c3Id);
    if (c3 == null) return null;

    return new View3Entry<>(entity, c1, c2, c3);
  }
}
