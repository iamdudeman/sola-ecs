package technology.sola.ecs.cache;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import technology.sola.ecs.Component;
import technology.sola.ecs.Entity;
import technology.sola.ecs.view.View2;
import technology.sola.ecs.view.View2Entry;

import java.util.List;

/**
 * {@link ViewImpl} implementation of {@link View2}.
 *
 * @param <C1> the first component type
 * @param <C2> the second component type
 */
@NullMarked
class View2Impl<C1 extends Component, C2 extends Component> extends ViewImpl<View2Entry<C1, C2>> implements View2<C1, C2> {
  private final ComponentLookup componentLookup;
  private final int c1Id;
  private final int c2Id;

  /**
   * Creates an instance of View2Impl.
   *
   * @param componentLookup reads components from the world this view belongs to
   * @param c1Class         the first {@link Component} class this view watches
   * @param c2Class         the second component class this view watches
   */
  View2Impl(ComponentLookup componentLookup, Class<C1> c1Class, Class<C2> c2Class) {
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
