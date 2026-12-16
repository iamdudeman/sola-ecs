package technology.sola.ecs.cache;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import technology.sola.ecs.Entity;
import technology.sola.ecs.exception.EntityNameAlreadyInUseException;

import static org.junit.jupiter.api.Assertions.*;

class EntityNameCacheTest {
  private EntityNameCache entityNameCache;

  @BeforeEach
  void setup() {
    entityNameCache = new EntityNameCache();
  }

  @Test
  void fullTest() {
    assertNull(entityNameCache.get("test"));

    Entity mockEntity = Mockito.mock(Entity.class);

    Mockito.doReturn("test").when(mockEntity).getName();
    entityNameCache.update(mockEntity, null);
    assertEquals(mockEntity, entityNameCache.get("test"));

    Mockito.doReturn("updated").when(mockEntity).getName();
    entityNameCache.update(mockEntity, "test");
    assertNull(entityNameCache.get("test"));
    assertEquals(mockEntity, entityNameCache.get("updated"));

    entityNameCache.remove("updated");
    assertNull(entityNameCache.get("updated"));
  }

  @Test
  void checkNameAvailable() {
    Entity owner = Mockito.mock(Entity.class);
    Entity other = Mockito.mock(Entity.class);
    Mockito.doReturn("test").when(owner).getName();
    Mockito.doReturn("owner-id").when(owner).getUniqueId();
    Mockito.doReturn("other-id").when(other).getUniqueId();
    entityNameCache.update(owner, null);

    assertDoesNotThrow(() -> entityNameCache.checkNameAvailable(other, null));
    assertDoesNotThrow(() -> entityNameCache.checkNameAvailable(other, "free"));
    assertDoesNotThrow(() -> entityNameCache.checkNameAvailable(owner, "test"));
    assertThrows(EntityNameAlreadyInUseException.class, () -> entityNameCache.checkNameAvailable(other, "test"));
  }
}
