# TODO List


## Performance

1. Every add / remove / disable / destroy notifies every cached view, and each view does a linear `isWatchingComponent` check. Index views by watched component class (`Map<Class, List<ViewImpl>>`) so a change only touches views that care.
2. Reduce per-call allocations in hot paths:
   - `getEntities()` builds a new list each call (used by `initializeView`, `getEnabledEntities`; `findEntitiesWithComponents` has the same pattern)
   - `ViewN` builds a new list per entry
   - replacing a component of the same type creates a new entry record
3. Component lookup goes through a `HashMap<Class, Component[]>`. Assign each component class a small integer id (via `ClassValue` or a registry) and store components in a `Component[][]`.
4. `findEntityByUniqueId` scans every entity. Keep a `Map<String, Entity>` alongside the name cache.
5. Memory scales with component types × capacity. Consider a sparse-set store per component type if many rarely used component types are added.


## Features

1. "Without" filters for views (e.g. everything with `Transform` but not `Static`).
2. Optional components in views.
3. Callbacks / events when components are added or removed.
4. `View.sort(Comparator<E>)` to explicitly order a view's entries (e.g. render layering), since iteration order is unspecified.

