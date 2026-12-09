# TODO List


## Performance

1. Every add / remove / disable / destroy notifies every cached view, and each view does a linear `isWatchingComponent` check. Index views by watched component class (`Map<Class, List<ViewImpl>>`) so a change only touches views that care.
2. `ViewImpl` stores entries in a `HashMap<Integer, E>`; iterating `values()` is pointer-chasing with boxed keys and no guaranteed order. Use a dense `ArrayList<E>` plus an index map (sparse set, swap-remove) for faster, stable iteration.
3. Reduce per-call allocations in hot paths:
   - `getEntities()` builds a new list each call (used by `initializeView`, `getEnabledEntities`; `findEntitiesWithComponents` has the same pattern)
   - `ViewN` builds a new list per entry
   - replacing a component of the same type creates a new entry record
4. Component lookup goes through a `HashMap<Class, Component[]>`. Assign each component class a small integer id (via `ClassValue` or a registry) and store components in a `Component[][]`.
5. `findEntityByUniqueId` scans every entity. Keep a `Map<String, Entity>` alongside the name cache.
6. Memory scales with component types × capacity. Consider a sparse-set store per component type if many rarely used component types are added.


## Features

1. Add `Entity.isAlive()` / `isValid()` so callers can detect stale references.
2. `SolaEcs.getSystems()` exposes the internal mutable list, letting callers bypass ordering. Return an unmodifiable view.
3. Document the deferred-mutation behavior prominently in `Entity` and `World` Javadoc: after `createEntity(...)` or `addComponent(...)`, `getComponent` returns `null` and `isDisabled()` returns `true` until `World.update()`.
4. Document that components are stored under their exact class (`component.getClass()`), so `getComponent(Base.class)` will not find a subclass or anonymous-class instance.
5. "Without" filters for views (e.g. everything with `Transform` but not `Static`).
6. Optional components in views.
7. Callbacks / events when components are added or removed.
8. API consistency: `Entity.removeComponent` returns `void` while `addComponent` returns `Entity` for chaining.
9. Consider renaming `World.createView()` (e.g. `view()` / `query()`), since it returns a shared builder that hands back cached views.


## Bugs

1. Stale `Entity` references act on new entities. Mutations record only `entityIndex` and slots are reused, so `stale.addComponent(x)`, `stale.destroy()` or `stale.getComponent(...)` affect whatever entity now holds the slot. Have mutations carry the `Entity` instance (or a generation number) and check `entities[idx] == entity` before applying.
2. `ViewCache` keys views by `Arrays.hashCode(classes)` (an `int`). Hash collisions return the wrong view (`ClassCastException` or wrong data); `of(new Class[]{A, B})` deliberately collides a `ViewN` with the `View2` for `A, B`. Key on `List.of(classes)` instead.
3. Unique ids repeat when slots are reused: ids are `baseUuid + entityIndex`, so a new entity in a reused slot gets the destroyed entity's id. Generate from a monotonically increasing counter instead.
4. Disabled entities appear in views when a component is added: `ViewImpl.addEntryIfValidEntity` never checks `entity.isDisabled()`.
5. `EntityNameCache` can remove the wrong entity: with two entities sharing a name, destroying or renaming the first removes the second's entry. Use `nameToEntityMap.remove(name, entity)`.
6. `WorldJsonMapper` does not serialize the disabled state, so disabled entities come back enabled after loading.
7. Adding or removing a system during `SolaEcs.updateWorld` throws `ConcurrentModificationException`. Queue system changes or iterate over a snapshot.
8. `World.nextOpenEntityIndex` keeps counting after a resize; if the search position wasn't at the end of the array it passes the new capacity again and resizes a second time (~2.25× growth, two full copies). After `resize()`, return the old capacity as the new index.
