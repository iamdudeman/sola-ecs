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
 * View1 is a {@link ViewImpl} implementation for {@link ViewEntry} for one {@link Component}.
 *
 * @param <C1> the component type
 */
@NullMarked
public class View1<C1 extends Component> extends ViewImpl<View1Entry<C1>> {
  private final ComponentLookup componentLookup;
  private final int c1Id;

  /**
   * Creates an instance of View1.
   *
   * @param componentLookup reads components from the world this view belongs to
   * @param c1Class         the {@link Component} class this view watches
   */
  public View1(ComponentLookup componentLookup, Class<C1> c1Class) {
    super(List.of(c1Class));
    this.componentLookup = componentLookup;
    this.c1Id = ComponentTypeIds.of(c1Class);
  }

  @Override
  @Nullable
  @SuppressWarnings("unchecked") // components are stored under their exact class, so the id guarantees the type
  protected View1Entry<C1> createEntryFromEntity(Entity entity) {
    int entityIndex = entity.getIndexInWorld();

    C1 c1 = (C1) componentLookup.get(entityIndex, c1Id);
    if (c1 == null) return null;

    return new View1Entry<>(entity, c1);
  }
}
