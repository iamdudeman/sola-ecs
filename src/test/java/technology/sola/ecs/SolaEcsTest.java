package technology.sola.ecs;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;
import technology.sola.ecs.exception.EcsSystemNotFoundException;

import java.util.Iterator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SolaEcsTest {
  private SolaEcs solaEcs;

  @BeforeEach
  void setup() {
    solaEcs = new SolaEcs();
  }

  @Test
  void setWorld_shouldUpdateWorld() {
    World world = new World(2);

    Entity entity = world.createEntity();

    assertTrue(entity.isDisabled());
    solaEcs.setWorld(world);

    assertEquals(world, solaEcs.getWorld());
    assertFalse(entity.isDisabled());
  }

  @Nested
  class AddRemoveTests {
    @Test
    void whenAdding_shouldSortByOrder() {
      EcsSystem ecsSystem = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem.getOrder()).thenReturn(1);
      EcsSystem ecsSystem2 = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem2.getOrder()).thenReturn(-2);
      EcsSystem ecsSystem3 = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem3.getOrder()).thenReturn(0);

      solaEcs.addSystems(ecsSystem, ecsSystem2, ecsSystem3);

      Iterator<EcsSystem> iter = solaEcs.systemIterator();

      assertEquals(ecsSystem2, iter.next());
      assertEquals(ecsSystem3, iter.next());
      assertEquals(ecsSystem, iter.next());
    }

    @Test
    void whenAddingWithSameOrder_shouldKeepInsertionOrder() {
      EcsSystem ecsSystem = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem.getOrder()).thenReturn(0);
      EcsSystem ecsSystem2 = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem2.getOrder()).thenReturn(1);
      EcsSystem ecsSystem3 = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem3.getOrder()).thenReturn(0);
      EcsSystem ecsSystem4 = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem4.getOrder()).thenReturn(0);

      solaEcs.addSystems(ecsSystem, ecsSystem2, ecsSystem3, ecsSystem4);

      Iterator<EcsSystem> iter = solaEcs.systemIterator();

      assertEquals(ecsSystem, iter.next());
      assertEquals(ecsSystem3, iter.next());
      assertEquals(ecsSystem4, iter.next());
      assertEquals(ecsSystem2, iter.next());
    }

    @Test
    void whenRemoving_shouldRemoveSystem() {
      EcsSystem ecsSystem = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem.getOrder()).thenReturn(1);
      EcsSystem ecsSystem2 = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem2.getOrder()).thenReturn(-2);

      solaEcs.addSystems(ecsSystem, ecsSystem2);
      solaEcs.removeSystem(ecsSystem2);

      assertEquals(1, solaEcs.getSystems().size());
      assertEquals(ecsSystem, solaEcs.getSystems().get(0));
    }

    @Test
    void getSystems_shouldBeUnmodifiable() {
      EcsSystem ecsSystem = Mockito.mock(EcsSystem.class);
      solaEcs.addSystem(ecsSystem);

      var systems = solaEcs.getSystems();

      assertThrows(UnsupportedOperationException.class, () -> systems.add(Mockito.mock(EcsSystem.class)));
      assertThrows(UnsupportedOperationException.class, () -> systems.remove(ecsSystem));
      assertThrows(UnsupportedOperationException.class, systems::clear);
      assertEquals(1, solaEcs.getSystems().size());
    }

    @Test
    void systemIterator_shouldBeUnmodifiable() {
      EcsSystem ecsSystem = Mockito.mock(EcsSystem.class);
      solaEcs.addSystem(ecsSystem);

      Iterator<EcsSystem> iter = solaEcs.systemIterator();
      iter.next();

      assertThrows(UnsupportedOperationException.class, iter::remove);
      assertEquals(1, solaEcs.getSystems().size());
    }

    @Test
    void getSystems_shouldReflectLaterChanges() {
      var systems = solaEcs.getSystems();
      EcsSystem ecsSystem = Mockito.mock(EcsSystem.class);

      solaEcs.addSystem(ecsSystem);

      assertEquals(1, systems.size());
      assertEquals(ecsSystem, systems.get(0));
    }
  }

  @Nested
  @DisplayName("getSystem")
  class GetTests {
    @Test
    void whenMissing_shouldReturnNull() {
      assertThrows(EcsSystemNotFoundException.class, () -> solaEcs.getSystem(TestUpdateEcsSystem.class));
    }

    @Test
    void whenPresent_shouldReturnSystem() {
      TestUpdateEcsSystem testUpdateSystem = new TestUpdateEcsSystem();

      solaEcs.addSystem(testUpdateSystem);

      assertEquals(testUpdateSystem, solaEcs.getSystem(TestUpdateEcsSystem.class));
    }
  }

  @Nested
  @DisplayName("activeSystemIterator")
  class ActiveSystemsIteratorTests {
    @Test
    void shouldReturnActiveSystems() {
      EcsSystem ecsSystem = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem.getOrder()).thenReturn(1);
      Mockito.when(ecsSystem.isActive()).thenReturn(true);
      EcsSystem ecsSystem2 = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem2.getOrder()).thenReturn(-2);
      Mockito.when(ecsSystem2.isActive()).thenReturn(false);

      solaEcs.addSystems(ecsSystem, ecsSystem2);

      assertEquals(ecsSystem, solaEcs.activeSystemIterator().next());
    }
  }

  @Nested
  @DisplayName("updateWorld")
  class UpdateTests {
    @Test
    void shouldUpdateViaActiveSystemsInOrder() {
      EcsSystem ecsSystem = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem.getOrder()).thenReturn(1);
      Mockito.when(ecsSystem.isActive()).thenReturn(true);
      EcsSystem ecsSystem2 = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem2.getOrder()).thenReturn(-2);
      Mockito.when(ecsSystem2.isActive()).thenReturn(false);
      EcsSystem ecsSystem3 = Mockito.mock(EcsSystem.class);
      Mockito.when(ecsSystem3.getOrder()).thenReturn(-2);
      Mockito.when(ecsSystem3.isActive()).thenReturn(true);
      World mockWorld = Mockito.mock(World.class);

      solaEcs = new SolaEcs(mockWorld, ecsSystem, ecsSystem2, ecsSystem3);
      solaEcs.updateWorld(1f);

      InOrder inOrder = Mockito.inOrder(ecsSystem3, ecsSystem);
      inOrder.verify(ecsSystem3).update(mockWorld, 1f);
      inOrder.verify(ecsSystem).update(mockWorld, 1f);
      Mockito.verify(ecsSystem2, Mockito.never()).update(Mockito.any(), Mockito.anyFloat());
    }

    @Test
    void shouldUpdateAfterSystemsRun() {
      World mockWorld = Mockito.mock(World.class);
      solaEcs.setWorld(mockWorld);

      solaEcs.updateWorld(1f);

      Mockito.verify(mockWorld, Mockito.times(2)).update();
    }

    @Test
    void whenSystemAddsSystemDuringUpdate_shouldApplyAfterSystemsRun() {
      TestUpdateEcsSystem addedSystem = new TestUpdateEcsSystem();
      CallbackEcsSystem[] holder = new CallbackEcsSystem[1];
      holder[0] = new CallbackEcsSystem(() -> {
        if (holder[0].updateCount == 1) {
          solaEcs.addSystem(addedSystem);
          assertEquals(List.of(holder[0]), solaEcs.getSystems(), "add should be queued during update");
        }
      });
      solaEcs.addSystem(holder[0]);

      assertDoesNotThrow(() -> solaEcs.updateWorld(1f));
      assertEquals(0, addedSystem.updateCount);
      assertEquals(List.of(holder[0], addedSystem), solaEcs.getSystems());

      solaEcs.updateWorld(1f);
      assertEquals(1, addedSystem.updateCount);
      assertEquals(2, holder[0].updateCount);
    }

    @Test
    void whenSystemRemovesItselfDuringUpdate_shouldFinishUpdateAndRunOthers() {
      CallbackEcsSystem[] holder = new CallbackEcsSystem[1];
      holder[0] = new CallbackEcsSystem(() -> solaEcs.removeSystem(holder[0]));
      TestUpdateEcsSystem laterSystem = new TestUpdateEcsSystem();
      solaEcs.addSystems(holder[0], laterSystem);

      assertDoesNotThrow(() -> solaEcs.updateWorld(1f));
      assertEquals(1, laterSystem.updateCount, "later system should still run this update");
      assertEquals(List.of(laterSystem), solaEcs.getSystems());

      solaEcs.updateWorld(1f);
      assertEquals(1, holder[0].updateCount);
      assertEquals(2, laterSystem.updateCount);
    }

    @Test
    void whenSystemRemovesLaterSystemDuringUpdate_shouldStillRunItThisUpdate() {
      TestUpdateEcsSystem laterSystem = new TestUpdateEcsSystem();
      CallbackEcsSystem[] holder = new CallbackEcsSystem[1];
      holder[0] = new CallbackEcsSystem(() -> {
        if (holder[0].updateCount == 1) {
          solaEcs.removeSystem(laterSystem);
          assertEquals(laterSystem, solaEcs.getSystem(TestUpdateEcsSystem.class), "removal should be queued during update");
        }
      });
      CallbackEcsSystem removingSystem = holder[0];
      solaEcs.addSystems(removingSystem, laterSystem);

      assertDoesNotThrow(() -> solaEcs.updateWorld(1f));
      assertEquals(1, laterSystem.updateCount);
      assertEquals(List.of(removingSystem), solaEcs.getSystems());

      solaEcs.updateWorld(1f);
      assertEquals(1, laterSystem.updateCount);
    }

    @Test
    void whenSystemDeactivatesLaterSystemDuringUpdate_shouldSkipItImmediately() {
      TestUpdateEcsSystem laterSystem = new TestUpdateEcsSystem();
      CallbackEcsSystem deactivatingSystem = new CallbackEcsSystem(() -> laterSystem.setActive(false));
      solaEcs.addSystems(deactivatingSystem, laterSystem);

      solaEcs.updateWorld(1f);

      assertEquals(0, laterSystem.updateCount);
    }

    @Test
    void whenSystemActivatesLaterSystemDuringUpdate_shouldRunItImmediately() {
      TestUpdateEcsSystem laterSystem = new TestUpdateEcsSystem();
      laterSystem.setActive(false);
      CallbackEcsSystem activatingSystem = new CallbackEcsSystem(() -> laterSystem.setActive(true));
      solaEcs.addSystems(activatingSystem, laterSystem);

      solaEcs.updateWorld(1f);

      assertEquals(1, laterSystem.updateCount);
    }

    @Test
    void whenSystemThrows_shouldStillApplyQueuedChanges() {
      TestUpdateEcsSystem addedSystem = new TestUpdateEcsSystem();
      CallbackEcsSystem throwingSystem = new CallbackEcsSystem(() -> {
        solaEcs.addSystem(addedSystem);
        throw new IllegalStateException("boom");
      });
      solaEcs.addSystem(throwingSystem);

      assertThrows(IllegalStateException.class, () -> solaEcs.updateWorld(1f));
      assertEquals(List.of(throwingSystem, addedSystem), solaEcs.getSystems());

      solaEcs.removeSystem(throwingSystem);
      assertEquals(List.of(addedSystem), solaEcs.getSystems(), "changes outside an update should apply immediately");
    }
  }

  @NullMarked
  public static class TestUpdateEcsSystem extends EcsSystem {
    int updateCount = 0;

    @Override
    public void update(World world, float deltaTime) {
      updateCount++;
    }
  }

  @NullMarked
  private static class CallbackEcsSystem extends EcsSystem {
    private final Runnable onUpdate;
    int updateCount = 0;

    CallbackEcsSystem(Runnable onUpdate) {
      this.onUpdate = onUpdate;
    }

    @Override
    public void update(World world, float deltaTime) {
      updateCount++;
      onUpdate.run();
    }
  }
}
