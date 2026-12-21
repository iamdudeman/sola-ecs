# TODO List


## Performance

1. Reduce per-call allocations in hot paths:
   - `getEntities()` builds a new list each call (used by `initializeView`, `getEnabledEntities`; `findEntitiesWithComponents` has the same pattern)
   - `ViewN` builds a new list per entry
   - replacing a component of the same type creates a new entry record
2. Views still look up each component by class (`entity.getComponent(Class)`) when building entries. They could store their component ids up front and read the world's arrays directly, though this only runs when entities change, not on iteration.
3. Memory scales with component types × capacity. Consider a sparse-set store per component type if many rarely used component types are added.


## Features

1. "Without" filters for views (e.g. everything with `Transform` but not `Static`).
2. Optional components in views.
3. Callbacks / events when components are added or removed.
4. `View.sort(Comparator<E>)` to explicitly order a view's entries (e.g. render layering), since iteration order is unspecified.

