# TODO List


## Performance

1. Reduce per-call allocations in hot paths:
   - `findEntitiesWithComponents()` builds a new list and scans every entity slot per call, and games that do not use a view typically call it every frame. It could check the component arrays before loading each entity, and stop at the highest index ever used
   - `getEntities()` and `getEnabledEntities()` also build a new list per call
   - `ViewN` builds a new list per entry, even for entities that turn out to be missing a component
   - replacing a component of the same type removes the view entry and adds a new one, instead of overwriting it in place
2. Views still look up each component by class (`entity.getComponent(Class)`) when building entries. They could store their component ids up front and read the world's arrays directly, though this only runs when entities change, not on iteration.
3. Memory scales with component types × capacity. Consider a sparse-set store per component type if many rarely used component types are added.


## Features

1. "Without" filters for views (e.g. everything with `Transform` but not `Static`).
2. Optional components in views.
3. Callbacks / events when components are added or removed.
4. `View.sort(Comparator<E>)` to explicitly order a view's entries (e.g. render layering), since iteration order is unspecified.

