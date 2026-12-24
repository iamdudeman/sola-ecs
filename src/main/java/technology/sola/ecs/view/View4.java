package technology.sola.ecs.view;

import org.jspecify.annotations.NullMarked;
import technology.sola.ecs.Component;

/**
 * View4 is a {@link View} of entities that have four {@link Component}s. Instances are created by
 * {@link technology.sola.ecs.World#view()}.
 *
 * @param <C1> the first component type
 * @param <C2> the second component type
 * @param <C3> the third component type
 * @param <C4> the fourth component type
 */
@NullMarked
public interface View4<C1 extends Component, C2 extends Component, C3 extends Component, C4 extends Component> extends View<View4Entry<C1, C2, C3, C4>> {
}
