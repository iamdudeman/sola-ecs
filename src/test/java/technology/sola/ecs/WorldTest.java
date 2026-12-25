package technology.sola.ecs;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import technology.sola.ecs.exception.EntityNameAlreadyInUseException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WorldTest {
  @Nested
  class constructor {
    @Test
    void withZeroCapacity_shouldThrowException() {
      assertThrows(IllegalArgumentException.class, () -> new World(0));
    }

    @Test
    void withValidCapacity_shouldHaveCapacitySet() {
      var world = new World(5);

      assertEquals(5, world.getCurrentCapacity());
      assertEquals(0, world.getEntityCount());
    }
  }

  @Nested
  class createEntity {
    @Test
    void whenCreatingTooManyEntities_shouldResize() {
      int initialCapacity = 10;
      World world = new World(initialCapacity);

      for (int i = 0; i < initialCapacity + 1; i++) {
        world.createEntity();
      }

      assertEquals(initialCapacity + 1, world.getEntities().size());
      assertEquals(16, world.getCurrentCapacity());
    }

    @Test
    void whenResizingAfterReusingIndex_shouldResizeOnlyOnce() {
      int initialCapacity = 10;
      World world = new World(initialCapacity);
      List<Entity> entities = new java.util.ArrayList<>();

      for (int i = 0; i < initialCapacity; i++) {
        entities.add(world.createEntity());
      }

      // free index 0 and refill it so the world is full again
      entities.get(0).destroy();
      world.update();
      world.createEntity();

      world.createEntity();

      assertEquals(initialCapacity + 1, world.getEntityCount());
      assertEquals(16, world.getCurrentCapacity());
    }

    @Test
    void whenEntitiesDestroyed_shouldReuseEachIndexBeforeResizing() {
      // more destroyed entities than the initial size of the freed index stack
      int capacity = 50;
      World world = new World(capacity);

      for (int i = 0; i < capacity; i++) {
        world.createEntity();
      }

      world.update();

      Set<Integer> freedIndices = new HashSet<>();

      for (int i = 0; i < capacity; i += 2) {
        world.getEntityAtIndex(i).destroy();
        freedIndices.add(i);
      }

      world.update();

      Set<Integer> reusedIndices = new HashSet<>();

      for (int i = 0; i < freedIndices.size(); i++) {
        reusedIndices.add(world.createEntity().getIndexInWorld());
      }

      assertEquals(freedIndices, reusedIndices);
      assertEquals(capacity, world.getCurrentCapacity());

      assertEquals(capacity, world.createEntity().getIndexInWorld());
      assertEquals(capacity + 1, world.getEntityCount());
      assertEquals(capacity + 1, world.getEntities().size());
    }

    @Test
    void whenEntityDestroyedTwice_shouldReuseIndexOnlyOnce() {
      World world = new World(3);
      Entity entity = world.createEntity();
      world.update();

      entity.destroy();
      entity.destroy();
      world.update();

      Entity first = world.createEntity();
      Entity second = world.createEntity();

      assertNotEquals(first.getIndexInWorld(), second.getIndexInWorld());
      assertEquals(2, world.getEntities().size());
    }

    @Test
    void whenCreatingEntities_shouldHaveTotalCount() {
      World world = new World(5);

      for (int i = 0; i < 4; i++) {
        world.createEntity();
      }

      assertEquals(4, world.getEntityCount());
    }

    @Test
    void whenCreatingEntity_shouldBeDisabledUntilUpdate() {
      World world = new World(1);

      Entity entity = world.createEntity("test", new TestComponent1());
      assertTrue(entity.isDisabled());

      world.update();
      assertFalse(entity.isDisabled());
    }

    @Test
    void whenCreatingEntity_withName_shouldNotHaveNameUntilUpdate() {
      World world = new World(1);

      Entity entity = world.createEntity("test", new TestComponent1());
      assertNull(entity.getName());

      world.update();
      assertEquals("test", entity.getName());
    }

    @Test
    void whenCreatingEntity_withComponents_shouldNotHaveComponentsUntilUpdate() {
      World world = new World(1);

      Entity entity = world.createEntity(new TestComponent1());
      assertFalse(entity.hasComponent(TestComponent1.class));

      world.update();
      assertTrue(entity.hasComponent(TestComponent1.class));
    }
  }

  @Nested
  class getEntityAtIndex {
    @Test
    void whenEntityNotAtIndex_shouldReturnNull() {
      World world = new World(2);

      assertNull(world.getEntityAtIndex(0));
    }

    @Test
    void whenEntityWithIdCreated_shouldReturnEntity() {
      World world = new World(2);
      Entity entity = world.createEntity();

      Entity result = world.getEntityAtIndex(entity.getIndexInWorld());

      assertEquals(entity, result);
    }
  }

  @Nested
  class findEntityByName {
    @Test
    void whenNoEntityWithName_shouldReturnEmpty() {
      World world = new World(2);
      world.createEntity();
      world.createEntity();

      var result = world.findEntityByName("test");

      assertNull(result);
    }

    @Test
    void whenEntityFoundWithName_shouldReturnEntity() {
      World world = new World(2);
      world.createEntity();

      Entity expected = world.createEntity().setName("test");
      world.update();

      var result = world.findEntityByName("test");

      assertEquals(expected, result);
    }

    @Test
    void whenCreatingEntityWithNameInUse_shouldThrowOnUpdate() {
      World world = new World(2);
      Entity first = world.createEntity("test");
      world.update();

      Entity second = world.createEntity("test");

      assertThrows(EntityNameAlreadyInUseException.class, world::update);
      assertEquals(first, world.findEntityByName("test"));
      assertNull(second.getName());
    }

    @Test
    void whenSettingNameInUse_shouldThrowOnUpdate() {
      World world = new World(2);
      Entity first = world.createEntity("test");
      Entity second = world.createEntity("other");
      world.update();

      second.setName("test");

      assertThrows(EntityNameAlreadyInUseException.class, world::update);
      assertEquals(first, world.findEntityByName("test"));
      assertEquals(second, world.findEntityByName("other"));
      assertEquals("other", second.getName());
    }

    @Test
    void whenSettingSameNameAgain_shouldNotThrow() {
      World world = new World(2);
      Entity entity = world.createEntity("test");
      world.update();

      entity.setName("test");

      assertDoesNotThrow(world::update);
      assertEquals(entity, world.findEntityByName("test"));
    }

    @Test
    void whenNameFreedEarlierInSameUpdate_shouldAllowReuse() {
      World world = new World(3);
      Entity renamed = world.createEntity("test");
      Entity destroyed = world.createEntity("destroyed");
      world.update();

      renamed.setName("renamed");
      Entity taker = world.createEntity().setName("test");
      destroyed.destroy();
      Entity replacement = world.createEntity("destroyed");

      assertDoesNotThrow(world::update);
      assertEquals(taker, world.findEntityByName("test"));
      assertEquals(renamed, world.findEntityByName("renamed"));
      assertEquals(replacement, world.findEntityByName("destroyed"));
    }
  }

  @Nested
  class findEntityByUniqueId {
    @Test
    void whenNoEntityWithUniqueId_shouldReturnEmpty() {
      World world = new World(2);
      world.createEntity();
      world.createEntity();

      var result = world.findEntityByUniqueId("test");

      assertNull(result);
    }

    @Test
    void whenEntityFoundWithUniqueID_shouldReturnEntity() {
      World world = new World(2);
      world.createEntity();
      Entity expected = world.createEntity("unique", null, new Component[]{});

      var result = world.findEntityByUniqueId("unique");

      assertEquals(expected, result);
    }

    @Test
    void whenEntityFoundWithGeneratedUniqueID_shouldReturnEntity() {
      World world = new World(2);
      world.createEntity();
      Entity expected = world.createEntity();

      var result = world.findEntityByUniqueId(expected.getUniqueId());

      assertEquals(expected, result);
    }

    @Test
    void whenIndexReused_shouldGenerateNewUniqueId() {
      World world = new World(2);
      Entity destroyed = world.createEntity();
      world.update();
      destroyed.destroy();
      world.update();

      Entity replacement = world.createEntity();

      assertEquals(destroyed.getIndexInWorld(), replacement.getIndexInWorld());
      assertNotEquals(destroyed.getUniqueId(), replacement.getUniqueId());
      assertNull(world.findEntityByUniqueId(destroyed.getUniqueId()));
    }

    @Test
    void whenCreated_shouldBeFoundBeforeUpdate() {
      World world = new World(2);
      Entity expected = world.createEntity("unique", null, new Component[]{});

      assertEquals(expected, world.findEntityByUniqueId("unique"));
    }

    @Test
    void whenDestroyed_shouldBeFoundUntilUpdate() {
      World world = new World(2);
      Entity entity = world.createEntity("unique", null, new Component[]{});
      world.update();

      entity.destroy();
      assertEquals(entity, world.findEntityByUniqueId("unique"));

      world.update();
      assertNull(world.findEntityByUniqueId("unique"));
    }

    @Test
    void whenResized_shouldStillFindEntities() {
      World world = new World(1);
      Entity first = world.createEntity("first", null, new Component[]{});
      Entity second = world.createEntity("second", null, new Component[]{});

      assertEquals(first, world.findEntityByUniqueId("first"));
      assertEquals(second, world.findEntityByUniqueId("second"));
    }

    @Test
    void whenUniqueIdReusedAfterDestroy_shouldReturnNewEntity() {
      World world = new World(2);
      Entity destroyed = world.createEntity("unique", null, new Component[]{});
      world.update();
      destroyed.destroy();
      world.update();

      Entity replacement = world.createEntity("unique", null, new Component[]{});

      assertEquals(replacement, world.findEntityByUniqueId("unique"));
    }

    @Test
    void whenEntitiesChangeAfterFirstLookup_shouldStayUpToDate() {
      World world = new World(2);
      Entity first = world.createEntity("first", null, new Component[]{});
      world.update();
      assertEquals(first, world.findEntityByUniqueId("first"));

      Entity second = world.createEntity("second", null, new Component[]{});
      assertEquals(second, world.findEntityByUniqueId("second"));

      first.destroy();
      world.update();
      assertNull(world.findEntityByUniqueId("first"));
      assertEquals(second, world.findEntityByUniqueId("second"));
    }

    @Test
    void whenDestroyedBeforeFirstLookup_shouldReturnNull() {
      World world = new World(2);
      Entity destroyed = world.createEntity("destroyed", null, new Component[]{});
      Entity remaining = world.createEntity("remaining", null, new Component[]{});
      world.update();
      destroyed.destroy();
      world.update();

      assertNull(world.findEntityByUniqueId("destroyed"));
      assertEquals(remaining, world.findEntityByUniqueId("remaining"));
    }

    @Test
    void whenDuplicateUniqueIdBeforeFirstLookup_shouldReturnNewerEntityEvenAtLowerIndex() {
      World world = new World(2);
      Entity placeholder = world.createEntity();
      Entity older = world.createEntity("unique", null, new Component[]{});
      world.update();
      placeholder.destroy();
      world.update();

      Entity newer = world.createEntity("unique", null, new Component[]{});

      assertTrue(newer.getIndexInWorld() < older.getIndexInWorld());
      assertEquals(newer, world.findEntityByUniqueId("unique"));

      older.destroy();
      world.update();
      assertEquals(newer, world.findEntityByUniqueId("unique"));
    }

    @Test
    void whenDuplicateUniqueIdAndOlderDestroyed_shouldKeepNewerEntity() {
      World world = new World(2);
      Entity older = world.createEntity("unique", null, new Component[]{});
      Entity newer = world.createEntity("unique", null, new Component[]{});
      world.update();

      older.destroy();
      world.update();

      assertEquals(newer, world.findEntityByUniqueId("unique"));
    }
  }

  @Nested
  class getEntities {
    @Test
    void shouldReturnAllEntities() {
      World world = new World(2);
      Entity entity = world.createEntity();
      Entity entity2 = world.createEntity();

      assertEquals(2, world.getEntities().size());
      assertEquals(entity, world.getEntities().get(0));
      assertEquals(entity2, world.getEntities().get(1));
    }
  }

  @Nested
  class getEnabledEntities {
    @Test
    void shouldReturnAllEnabledEntities() {
      World world = new World(2);
      Entity entity = world.createEntity();
      world.createEntity().setDisabled(true);
      world.update();

      assertEquals(1, world.getEnabledEntities().size());
      assertEquals(entity, world.getEnabledEntities().get(0));
    }
  }

  @Nested
  class findEntitiesWithComponents {
    @Test
    void whenEntityHasAllComponents_shouldReturnEntity() {
      World world = new World(2);
      TestComponent1 testComponent = new TestComponent1();
      TestComponent2 testComponent2 = new TestComponent2();
      Entity entity = world.createEntity();
      world.update();

      world.addComponent(entity.getIndexInWorld(), testComponent);
      world.addComponent(entity.getIndexInWorld(), testComponent2);

      List<Entity> entities = world.findEntitiesWithComponents(TestComponent1.class, TestComponent2.class);
      assertEquals(1, entities.size());
      assertEquals(entity, entities.get(entity.getIndexInWorld()));
    }

    @Test
    void whenEntityIsMissingComponent_shouldNotReturnEntity() {
      World world = new World(2);
      TestComponent1 testComponent = new TestComponent1();
      Entity entity = world.createEntity();
      world.update();

      world.addComponent(entity.getIndexInWorld(), testComponent);

      List<Entity> entities = world.findEntitiesWithComponents(TestComponent1.class, TestComponent2.class);
      assertEquals(0, entities.size());
    }

    @Test
    void whenComponentNeverAdded_shouldReturnEmpty() {
      World world = new World(2);
      world.createEntity(new TestComponent1());
      world.update();

      assertEquals(0, world.findEntitiesWithComponents(TestComponent1.class, TestComponent4.class).size());
    }

    @Test
    void whenNoComponentClasses_shouldReturnAllEnabledEntities() {
      World world = new World(2);
      Entity enabledEntity = world.createEntity();
      world.createEntity().setDisabled(true);
      world.update();

      assertEquals(List.of(enabledEntity), world.findEntitiesWithComponents());
    }
  }

  @Nested
  class componentStorage {
    @Test
    void whenResized_shouldKeepComponents() {
      World world = new World(1);
      TestComponent1 testComponent = new TestComponent1();
      Entity entity = world.createEntity(testComponent);
      world.update();

      world.createEntity(new TestComponent2());
      world.update();

      assertTrue(world.getCurrentCapacity() > 1);
      assertEquals(testComponent, entity.getComponent(TestComponent1.class));
    }

    @Test
    void whenComponentClassFirstUsedByAnotherWorld_shouldStillBeStoredAndFound() {
      World otherWorld = new World(1);
      otherWorld.createEntity(new TestComponent3(), new TestComponent4(), new TestComponent5());
      otherWorld.update();

      World world = new World(1);
      TestComponent5 testComponent = new TestComponent5();
      Entity entity = world.createEntity(testComponent);
      world.update();

      assertEquals(testComponent, entity.getComponent(TestComponent5.class));
      assertNull(entity.getComponent(TestComponent3.class));
      assertEquals(List.of(TestComponent5.class), entity.getCurrentComponents());
    }

    @Test
    void whenDestroyed_shouldClearEveryComponent() {
      World world = new World(1);
      Entity entity = world.createEntity(new TestComponent1(), new TestComponent2());
      world.update();
      entity.destroy();
      world.update();

      world.createEntity();
      world.update();

      assertNull(world.getComponent(0, TestComponent1.class));
      assertNull(world.getComponent(0, TestComponent2.class));
      assertEquals(List.of(), world.getCurrentComponents(0));
    }
  }

  @Nested
  class view {
    @Test
    void whenViewCreated_shouldContainEntities() {
      World world = new World(2);
      TestComponent1 testComponent = new TestComponent1();
      TestComponent2 testComponent2 = new TestComponent2();
      Entity entity = world.createEntity();
      world.update();

      world.addComponent(entity.getIndexInWorld(), testComponent);
      world.addComponent(entity.getIndexInWorld(), testComponent2);

      var view = world.view().of(TestComponent1.class, TestComponent2.class);
      assertEquals(1, view.getEntries().size());
      assertEquals(entity, view.getEntries().iterator().next().entity());
    }

    @Test
    @SuppressWarnings("unchecked")
    void whenViewNCreated_shouldExposeComponentsOutsideViewPackage() {
      World world = new World(2);
      TestComponent1 testComponent = new TestComponent1();
      TestComponent2 testComponent2 = new TestComponent2();
      TestComponent3 testComponent3 = new TestComponent3();
      TestComponent4 testComponent4 = new TestComponent4();
      TestComponent5 testComponent5 = new TestComponent5();
      world.createEntity(testComponent, testComponent2, testComponent3, testComponent4, testComponent5);
      world.update();

      var view = world.view().of(new Class[] {
        TestComponent1.class, TestComponent2.class, TestComponent3.class, TestComponent4.class, TestComponent5.class
      });
      assertEquals(1, view.getEntries().size());

      var entry = view.getEntries().iterator().next();
      TestComponent1 c1 = entry.c(0);
      assertEquals(testComponent, c1);
      assertEquals(testComponent2, entry.c(1, TestComponent2.class));
      assertEquals(testComponent5, entry.c(4, TestComponent5.class));
    }
  }

  @Nested
  class dropView {
    @Test
    void whenViewDropped_shouldNoLongerUpdate() {
      World world = new World(2);
      Entity entity = world.createEntity(new TestComponent1(), new TestComponent2());
      world.update();

      var view = world.view().of(TestComponent1.class, TestComponent2.class);
      assertEquals(1, view.getEntries().size());

      world.dropView(TestComponent1.class, TestComponent2.class);
      world.removeComponent(entity.getIndexInWorld(), TestComponent1.class);
      assertEquals(1, view.getEntries().size());
      assertEquals(0, world.view().of(TestComponent1.class, TestComponent2.class).getEntries().size());
    }
  }


  @Test
  void whenAddingComponentsForEntity_shouldBeAbleToGetThem() {
    World world = new World(1);
    TestComponent1 testComponent = new TestComponent1();
    world.createEntity();

    world.addComponent(0, testComponent);

    assertEquals(testComponent, world.getComponent(0, TestComponent1.class));
  }

  @Test
  void whenRemovingComponentsFromEntity_shouldNotBeAbleToGetThem() {
    World world = new World(1);
    TestComponent1 testComponent = new TestComponent1();
    world.createEntity();

    world.addComponent(0, testComponent);
    world.removeComponent(0, TestComponent1.class);

    assertNull(world.getComponent(0, TestComponent1.class));
  }

  @Test
  void whenQueryingComponentTypeNeverAdded_shouldReturnNullAndFalse() {
    World world = new World(1);
    world.createEntity();

    assertNull(world.getComponent(0, TestComponent1.class));
    assertFalse(world.hasComponent(0, TestComponent1.class));

    TestComponent1 testComponent = new TestComponent1();
    world.addComponent(0, testComponent);

    assertEquals(testComponent, world.getComponent(0, TestComponent1.class));
    assertTrue(world.hasComponent(0, TestComponent1.class));
  }

  @Nested
  class entityIsAlive {
    @Test
    void shouldBeAliveFromCreationUntilDestroyIsApplied() {
      World world = new World(1);
      Entity entity = world.createEntity();

      assertTrue(entity.isAlive());

      world.update();
      entity.destroy();

      assertTrue(entity.isAlive());

      world.update();

      assertFalse(entity.isAlive());
    }

    @Test
    void whenSlotReused_staleReferenceShouldNotBeAlive() {
      World world = new World(1);
      Entity staleEntity = world.createEntity();
      world.update();
      staleEntity.destroy();
      world.update();

      Entity newEntity = world.createEntity();

      assertEquals(staleEntity.getIndexInWorld(), newEntity.getIndexInWorld());
      assertFalse(staleEntity.isAlive());
      assertTrue(newEntity.isAlive());
    }
  }

  @Nested
  class documentedBehavior {
    @Test
    void mutationsShouldNotBeVisibleUntilUpdate() {
      World world = new World(1);
      Entity entity = world.createEntity("name", new TestComponent1());

      assertTrue(entity.isDisabled());
      assertNull(entity.getName());
      assertNull(entity.getComponent(TestComponent1.class));
      assertNull(world.findEntityByName("name"));

      world.update();

      assertFalse(entity.isDisabled());
      assertEquals("name", entity.getName());
      assertNotNull(entity.getComponent(TestComponent1.class));
      assertEquals(entity, world.findEntityByName("name"));
    }

    @Test
    void componentsShouldOnlyBeFoundByExactClass() {
      World world = new World(1);
      Entity entity = world.createEntity(new SubclassComponent());
      world.update();

      assertNull(entity.getComponent(BaseComponent.class));
      assertFalse(entity.hasComponent(BaseComponent.class));
      assertTrue(world.findEntitiesWithComponents(BaseComponent.class).isEmpty());
      assertNotNull(entity.getComponent(SubclassComponent.class));
    }
  }

  @Nested
  class update {
    @Test
    void whenDestroyingEntity_shouldNotBeAbleToGetComponents() {
      World world = new World(1);
      TestComponent1 testComponent = new TestComponent1();
      Entity entity = world.createEntity();

      world.addComponent(0, testComponent);
      entity.destroy();
      world.update();

      assertNull(world.getComponent(0, TestComponent1.class));
    }

    @Test
    void whenDestroyingEntity_shouldNotBeAbleToGetByName() {
      World world = new World(1);
      Entity entity = world.createEntity().setName("test");
      world.update();

      assertEquals(entity, world.findEntityByName("test"));

      entity.destroy();
      world.update();

      assertNull(world.findEntityByName("test"));
    }

    @Test
    void whenDestroyingEntity_shouldNotHaveComponentsWhenIdReused() {
      World world = new World(1);
      Entity entity = world.createEntity();
      world.update();

      world.addComponent(0, new TestComponent1());
      assertNotNull(world.getComponent(0, TestComponent1.class));

      entity.destroy();
      world.update();

      world.createEntity();
      world.update();

      assertNull(world.getComponent(0, TestComponent1.class));
    }
  }

  private static class BaseComponent implements Component {
  }

  private static class SubclassComponent extends BaseComponent {
  }

  private record TestComponent1() implements Component {
  }

  private record TestComponent2() implements Component {
  }

  private record TestComponent3() implements Component {
  }

  private record TestComponent4() implements Component {
  }

  private record TestComponent5() implements Component {
  }
}
