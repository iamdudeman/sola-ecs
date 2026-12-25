package technology.sola.ecs;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import technology.sola.ecs.cache.EntityNameCache;
import technology.sola.ecs.cache.ViewCache;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class EntityMutationTest {
  @Mock
  private ViewCache mockViewCache;
  @Mock
  private EntityNameCache mockEntityNameCache;

  @Nested
  class Created {
    @Test
    void shouldSetDisabledToFalse() {
      World world = new World(2);
      Entity entity = world.createEntity();

      new EntityMutation.Created(entity, null, new Component[0])
        .apply(world, mockViewCache, mockEntityNameCache);

      assertFalse(entity.isDisabled());
    }

    @Test
    void shouldSetNameIfProvided() {
      World world = new World(2);
      Entity entity = world.createEntity();

      new EntityMutation.Created(entity, "test", new Component[0])
        .apply(world, mockViewCache, mockEntityNameCache);

      assertEquals("test", entity.getName());
      Mockito.verify(mockEntityNameCache).update(entity, null);
    }

    @Test
    void shouldAddComponentsIfProvided() {
      World world = new World(2);
      Entity entity = world.createEntity();

      new EntityMutation.Created(entity, null, new Component[] { new TestComponent() })
        .apply(world, mockViewCache, mockEntityNameCache);

      assertTrue(entity.hasComponent(TestComponent.class));
    }

    @Test
    void whenEntityDoesNotExist_shouldDoNothing() {
      World world = new World(2);
      Entity entity = new Entity(world, 0, "stale", 0);

      var mutation = new EntityMutation.Created(entity, null, new Component[0]);

      assertDoesNotThrow(() -> mutation.apply(world, mockViewCache, mockEntityNameCache));
    }
  }

  @Nested
  class Name {
    @Test
    void shouldUpdateNameAndCache() {
      World world = new World(2);
      Entity entity = world.createEntity();

      new EntityMutation.Name(entity, "test")
        .apply(world, mockViewCache, mockEntityNameCache);

      assertEquals("test", entity.getName());
      Mockito.verify(mockEntityNameCache).update(entity, null);
    }

    @Test
    void whenPreviousName_shouldUpdateNameAndCacheProperly() {
      World world = new World(2);
      Entity entity = world.createEntity();

      entity.setNameImmediately("previous");

      new EntityMutation.Name(entity, "test")
        .apply(world, mockViewCache, mockEntityNameCache);

      assertEquals("test", entity.getName());
      Mockito.verify(mockEntityNameCache).update(entity, "previous");
    }


    @Test
    void whenNull_shouldUpdateName() {
      World world = new World(2);
      Entity entity = world.createEntity();
      entity.setNameImmediately("test");

      new EntityMutation.Name(entity, null)
        .apply(world, mockViewCache, mockEntityNameCache);

      assertNull(entity.getName());
    }

    @Test
    void whenEntityDoesNotExist_shouldDoNothing() {
      World world = new World(2);
      Entity entity = new Entity(world, 0, "stale", 0);

      var mutation = new EntityMutation.Name(entity, "test");

      assertDoesNotThrow(() -> mutation.apply(world, mockViewCache, mockEntityNameCache));
    }
  }

  @Nested
  class Disable {
    @Test
    void test() {
      World world = new World(2);
      Entity entity = world.createEntity();

      new EntityMutation.Disable(entity, false)
        .apply(world, mockViewCache, mockEntityNameCache);

      assertFalse(entity.isDisabled());
      Mockito.verify(mockViewCache).updateForDisabledStateChange(entity);
    }

    @Test
    void whenEntityDoesNotExist_shouldDoNothing() {
      World world = new World(2);
      Entity entity = new Entity(world, 0, "stale", 0);

      var mutation = new EntityMutation.Disable(entity, true);

      assertDoesNotThrow(() -> mutation.apply(world, mockViewCache, mockEntityNameCache));
    }
  }

  @Nested
  class Destroy {
    @Test
    void test() {
      World world = new World(2);
      Entity entity = world.createEntity();
      entity.setNameImmediately("test");

      new EntityMutation.Destroy(entity)
        .apply(world, mockViewCache, mockEntityNameCache);

      assertEquals(0, world.getEntityCount());
      Mockito.verify(mockEntityNameCache).remove("test");
      Mockito.verify(mockViewCache).updateForDeletedEntity(entity);
    }

    @Test
    void whenEntityIsStale_shouldNotDestroyEntityAtSameIndex() {
      World world = new World(2);
      Entity stale = world.createEntity();
      world.update();
      stale.destroy();
      world.update();
      Entity replacement = world.createEntity();
      world.update();

      stale.destroy();
      world.update();

      assertTrue(replacement.isAlive());
      assertEquals(1, world.getEntityCount());
    }

    @Test
    void whenEntityDoesNotExist_shouldDoNothing() {
      World world = new World(2);
      Entity entity = new Entity(world, 0, "stale", 0);

      var mutation = new EntityMutation.Destroy(entity);

      assertDoesNotThrow(() -> mutation.apply(world, mockViewCache, mockEntityNameCache));
    }
  }

  @Nested
  class AddComponent {
    @Test
    void test() {
      World mockWorld = Mockito.mock(World.class);
      Entity entity = new Entity(mockWorld, 0, "uuid", 0);
      Mockito.when(mockWorld.getEntityAtIndex(0)).thenReturn(entity);
      var newComponent = new TestComponent();

      new EntityMutation.AddComponent(entity, newComponent)
        .apply(mockWorld, mockViewCache, mockEntityNameCache);

      Mockito.verify(mockWorld)
        .addComponent(0, newComponent);
    }

    @Test
    void whenEntityIsStale_shouldNotAffectEntityAtSameIndex() {
      World world = new World(2);
      Entity stale = world.createEntity();
      world.update();
      stale.destroy();
      world.update();
      Entity replacement = world.createEntity();
      world.update();

      assertEquals(stale.getIndexInWorld(), replacement.getIndexInWorld());

      new EntityMutation.AddComponent(stale, new TestComponent())
        .apply(world, mockViewCache, mockEntityNameCache);

      assertFalse(replacement.hasComponent(TestComponent.class));
    }
  }

  @Nested
  class RemoveComponent {
    @Test
    void test() {
      World mockWorld = Mockito.mock(World.class);
      Entity entity = new Entity(mockWorld, 0, "uuid", 0);
      Mockito.when(mockWorld.getEntityAtIndex(0)).thenReturn(entity);

      new EntityMutation.RemoveComponent(entity, TestComponent.class)
        .apply(mockWorld, mockViewCache, mockEntityNameCache);

      Mockito.verify(mockWorld)
        .removeComponent(0, TestComponent.class);
    }

    @Test
    void whenEntityIsStale_shouldNotAffectEntityAtSameIndex() {
      World world = new World(2);
      Entity stale = world.createEntity();
      world.update();
      stale.destroy();
      world.update();
      Entity replacement = world.createEntity(new TestComponent());
      world.update();

      new EntityMutation.RemoveComponent(stale, TestComponent.class)
        .apply(world, mockViewCache, mockEntityNameCache);

      assertTrue(replacement.hasComponent(TestComponent.class));
    }
  }

  private record TestComponent() implements Component {}
}
