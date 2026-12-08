# TODO List


## Performance

- [ ] `World.getComponent` / `hasComponent` use `computeIfAbsent`, so querying a component type that no entity has yet allocates a full-capacity array and adds it to the map (which also slows `getCurrentComponents` and `destroy`). Use `get()` with a null check.
- [ ] Every add / remove / disable / destroy notifies every cached view, and each view does a linear `isWatchingComponent` check. Index views by watched component class (`Map<Class, List<ViewImpl>>`) so a change only touches views that care.
- [ ] `ViewImpl` stores entries in a `HashMap<Integer, E>`; iterating `values()` is pointer-chasing with boxed keys and no guaranteed order. Use a dense `ArrayList<E>` plus an index map (sparse set, swap-remove) for faster, stable iteration.
- [ ] Component lookup goes through a `HashMap<Class, Component[]>`. Assign each component class a small integer id (via `ClassValue` or a registry) and store components in a `Component[][]`.
- [ ] Reduce per-call allocations in hot paths:
  - `getEntities()` builds a new list each call (used by `initializeView`, `getEnabledEntities`; `findEntitiesWithComponents` has the same pattern)
  - `ViewN` builds a new list per entry
  - replacing a component of the same type creates a new entry record
- [ ] `findEntityByUniqueId` scans every entity. Keep a `Map<String, Entity>` alongside the name cache.
- [ ] Memory scales with component types × capacity. Consider a sparse-set store per component type if many rarely used component types are added.


## Features

- [ ] Add `Entity.isAlive()` / `isValid()` so callers can detect stale references.
- [ ] "Without" filters for views (e.g. everything with `Transform` but not `Static`).
- [ ] Optional components in views.
- [ ] Callbacks / events when components are added or removed.
- [ ] Document the deferred-mutation behavior prominently in `Entity` and `World` Javadoc: after `createEntity(...)` or `addComponent(...)`, `getComponent` returns `null` and `isDisabled()` returns `true` until `World.update()`.
- [ ] Document that components are stored under their exact class (`component.getClass()`), so `getComponent(Base.class)` will not find a subclass or anonymous-class instance.
- [ ] Consider renaming `World.createView()` (e.g. `view()` / `query()`), since it returns a shared builder that hands back cached views.
- [ ] API consistency: `Entity.removeComponent` returns `void` while `addComponent` returns `Entity` for chaining.
- [ ] `SolaEcs.getSystems()` exposes the internal mutable list, letting callers bypass ordering. Return an unmodifiable view.


## Bugs

- [ ] `ViewNEntry.c(int)` and `c(int, Class)` are package-private, so `ViewN` is unusable outside the library (`ViewNTest` is in the same package, which hides it).
- [ ] Stale `Entity` references act on new entities. Mutations record only `entityIndex` and slots are reused, so `stale.addComponent(x)`, `stale.destroy()` or `stale.getComponent(...)` affect whatever entity now holds the slot. Have mutations carry the `Entity` instance (or a generation number) and check `entities[idx] == entity` before applying.
- [ ] Unique ids repeat when slots are reused: ids are `baseUuid + entityIndex`, so a new entity in a reused slot gets the destroyed entity's id. Generate from a monotonically increasing counter instead.
- [ ] Disabled entities appear in views when a component is added: `ViewImpl.addEntryIfValidEntity` never checks `entity.isDisabled()`.
- [ ] `EntityNameCache` can remove the wrong entity: with two entities sharing a name, destroying or renaming the first removes the second's entry. Use `nameToEntityMap.remove(name, entity)`.
- [ ] `ViewCache` keys views by `Arrays.hashCode(classes)` (an `int`). Hash collisions return the wrong view (`ClassCastException` or wrong data); `of(new Class[]{A, B})` deliberately collides a `ViewN` with the `View2` for `A, B`. Key on `List.of(classes)` instead.
- [ ] `WorldJsonMapper` does not serialize the disabled state, so disabled entities come back enabled after loading.
- [ ] `SolaEcs.addSystem` uses `<=`, so systems with equal order run in reverse insertion order. Change to `<` for first-added-runs-first.
- [ ] Adding or removing a system during `SolaEcs.updateWorld` throws `ConcurrentModificationException`. Queue system changes or iterate over a snapshot.
- [ ] `World.nextOpenEntityIndex` keeps counting after a resize; if the search position wasn't at the end of the array it passes the new capacity again and resizes a second time (~2.25× growth, two full copies). After `resize()`, return the old capacity as the new index.
