package technology.sola.ecs.view;

import org.jspecify.annotations.NullMarked;
import technology.sola.ecs.Component;

/**
 * View1 is a {@link View} of entities that have one {@link Component}. Instances are created by
 * {@link technology.sola.ecs.World#view()}.
 *
 * @param <C1> the component type
 */
@NullMarked
public interface View1<C1 extends Component> extends View<View1Entry<C1>> {
}
