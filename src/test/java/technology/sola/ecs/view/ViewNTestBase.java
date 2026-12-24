package technology.sola.ecs.view;

import org.mockito.Mockito;
import technology.sola.ecs.Component;
import technology.sola.ecs.Entity;
import technology.sola.ecs.cache.ComponentLookup;
import technology.sola.ecs.cache.ComponentTypeIds;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

abstract class ViewNTestBase {
  protected final TestComponent testComponent = new TestComponent();
  protected final TestComponent2 testComponent2 = new TestComponent2();
  protected final TestComponent3 testComponent3 = new TestComponent3();
  protected final TestComponent4 testComponent4 = new TestComponent4();

  // componentsByEntityIndex.get(entityIndex) maps component id to component
  private final List<Map<Integer, Component>> componentsByEntityIndex = new ArrayList<>();
  protected final ComponentLookup componentLookup = (entityIndex, componentId) ->
    componentsByEntityIndex.get(entityIndex).get(componentId);

  protected Entity createMockEntity(ComponentMapping<?>... componentMappings) {
    Entity mockEntity = Mockito.mock(Entity.class);
    Map<Integer, Component> componentsById = new HashMap<>();

    Mockito.when(mockEntity.getIndexInWorld()).thenReturn(componentsByEntityIndex.size());
    componentsByEntityIndex.add(componentsById);

    if (componentMappings != null) {
      for (var mapping : componentMappings) {
        componentsById.put(ComponentTypeIds.of(mapping.clazz), mapping.instance);
      }
    }

    return mockEntity;
  }

  protected record ComponentMapping<T extends Component>(Class<T> clazz, T instance) {
  }

  protected record TestComponent() implements Component {
  }

  protected record TestComponent2() implements Component {
  }

  protected record TestComponent3() implements Component {
  }

  protected record TestComponent4() implements Component {
  }

  protected record TestComponent5() implements Component {
  }
}
