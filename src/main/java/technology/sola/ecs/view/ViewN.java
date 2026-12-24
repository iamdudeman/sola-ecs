package technology.sola.ecs.view;

import org.jspecify.annotations.NullMarked;
import technology.sola.ecs.Component;

/**
 * ViewN is a {@link View} of entities that have any number of {@link Component}s. Instances are created by
 * {@link technology.sola.ecs.World#view()}.
 */
@NullMarked
public interface ViewN extends View<ViewNEntry> {
}
