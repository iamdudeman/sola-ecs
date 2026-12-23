package technology.sola.ecs;

import org.jspecify.annotations.NullMarked;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Assigns each {@link Component} class a small integer id the first time it is seen, so a {@link World} can store
 * components in arrays indexed by id instead of a map keyed by class. Ids are shared by every World in the JVM and are
 * never reused.
 */
@NullMarked
final class ComponentTypeIds {
  private static final AtomicInteger NEXT_ID = new AtomicInteger();
  private static final ClassValue<Integer> IDS = new ClassValue<>() {
    @Override
    protected Integer computeValue(Class<?> type) {
      return NEXT_ID.getAndIncrement();
    }
  };

  /**
   * Gets the id for a class, assigning a new one if the class has not been seen before.
   *
   * @param componentClass the class to get the id of
   * @return the id of the class
   */
  static int of(Class<?> componentClass) {
    return IDS.get(componentClass);
  }

  private ComponentTypeIds() {
  }
}
