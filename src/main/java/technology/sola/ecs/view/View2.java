package technology.sola.ecs.view;

import org.jspecify.annotations.NullMarked;
import technology.sola.ecs.Component;

/**
 * View2 is a {@link View} of entities that have two {@link Component}s. Instances are created by
 * {@link technology.sola.ecs.World#view()}.
 *
 * @param <C1> the first component type
 * @param <C2> the second component type
 */
@NullMarked
public interface View2<C1 extends Component, C2 extends Component> extends View<View2Entry<C1, C2>> {
}
