package technology.sola.ecs.jmh;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;
import technology.sola.ecs.Component;
import technology.sola.ecs.World;
import technology.sola.ecs.view.View1;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Benchmarks that mutate or build a world (create, update, delete, resize) run as single shots, since each needs a
 * freshly populated world, with enough warmup iterations for the JIT to settle. Benchmarks that only read a world
 * (the looping ones) override this to measure average time over many invocations.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.SingleShotTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Fork(value = 3, warmups = 1)
@Warmup(iterations = 10)
@Measurement(iterations = 10)
public class SolaEcsBenchmark {
  private static final int COUNT = 500_000;

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @Warmup(iterations = 5, time = 1)
  @Measurement(iterations = 5, time = 1)
  public void loopingForOneComponent(OneComponentBenchmarkState benchmarkState, Blackhole blackhole) {
    World world = benchmarkState.world;

    for (var entity : world.findEntitiesWithComponents(TestComponent.class)) {
      blackhole.consume(entity.getComponent(TestComponent.class));
    }

    for (var entity : world.findEntitiesWithComponents(TestComponent.class)) {
      blackhole.consume(entity.getComponent(TestComponent.class));
    }
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @Warmup(iterations = 5, time = 1)
  @Measurement(iterations = 5, time = 1)
  public void loopingForMultipleComponent(MultipleComponentBenchmarkState benchmarkState, Blackhole blackhole) {
    World world = benchmarkState.world;

    for (var entity : world.findEntitiesWithComponents(TestComponent.class, TestComponent2.class, TestComponent3.class)) {
      blackhole.consume(entity.getComponent(TestComponent.class));
      blackhole.consume(entity.getComponent(TestComponent2.class));
      blackhole.consume(entity.getComponent(TestComponent3.class));
    }

    for (var entity : world.findEntitiesWithComponents(TestComponent.class, TestComponent2.class, TestComponent3.class)) {
      blackhole.consume(entity.getComponent(TestComponent.class));
      blackhole.consume(entity.getComponent(TestComponent2.class));
      blackhole.consume(entity.getComponent(TestComponent3.class));
    }
  }

  @Benchmark
  public void create(Blackhole blackhole) {
    World world = new World(COUNT);

    for (int i = 0; i < world.getCurrentCapacity(); i++) {
      blackhole.consume(world.createEntity(new TestComponent()));
    }

    world.update();
  }

  @Benchmark
  public void update(IterationOneComponentBenchmarkState benchmarkState, Blackhole blackhole) {
    World world = benchmarkState.world;

    // remove the component from every 4th entity
    for (int i = 3; i < world.getCurrentCapacity(); i += 4) {
      world.getEntityAtIndex(i).removeComponent(TestComponent.class);
    }

    world.update();

    // then add it back to those same entities
    for (int i = 3; i < world.getCurrentCapacity(); i += 4) {
      world.getEntityAtIndex(i).addComponent(new TestComponent());
    }

    world.update();

    blackhole.consume(world);
  }

  @Benchmark
  public void delete(IterationOneComponentBenchmarkState benchmarkState, Blackhole blackhole) {
    World world = benchmarkState.world;

    // destroy every 4th entity
    for (int i = 3; i < world.getCurrentCapacity(); i += 4) {
      world.getEntityAtIndex(i).destroy();
    }

    world.update();

    blackhole.consume(world);
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @Warmup(iterations = 5, time = 1)
  @Measurement(iterations = 5, time = 1)
  public void loopingForOneComponent_view(OneComponentBenchmarkState benchmarkState, Blackhole blackhole) {
    World world = benchmarkState.world;

    var view = world.view().of(TestComponent.class);

    for (var entry : view.getEntries()) {
      blackhole.consume(entry.c1());
    }

    for (var entry : view.getEntries()) {
      blackhole.consume(entry.c1());
    }
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @Warmup(iterations = 5, time = 1)
  @Measurement(iterations = 5, time = 1)
  public void loopingForMultipleComponent_view(MultipleComponentBenchmarkState benchmarkState, Blackhole blackhole) {
    World world = benchmarkState.world;

    var view = world.view().of(TestComponent.class, TestComponent2.class, TestComponent3.class);

    for (var entry : view.getEntries()) {
      blackhole.consume(entry.c1());
      blackhole.consume(entry.c2());
      blackhole.consume(entry.c3());
    }

    for (var entry : view.getEntries()) {
      blackhole.consume(entry.c1());
      blackhole.consume(entry.c2());
      blackhole.consume(entry.c3());
    }
  }

  @Benchmark
  public void create_view(Blackhole blackhole) {
    World world = new World(COUNT);

    var view = world.view().of(TestComponent.class);

    for (int i = 0; i < world.getCurrentCapacity(); i++) {
      blackhole.consume(world.createEntity(new TestComponent()));
    }

    world.update();

    blackhole.consume(view);
  }

  @Benchmark
  public void update_view(IterationOneComponentWithViewBenchmarkState benchmarkState, Blackhole blackhole) {
    World world = benchmarkState.world;

    // remove the component from every 4th entity
    for (int i = 3; i < world.getCurrentCapacity(); i += 4) {
      world.getEntityAtIndex(i).removeComponent(TestComponent.class);
    }

    world.update();

    // then add it back to those same entities
    for (int i = 3; i < world.getCurrentCapacity(); i += 4) {
      world.getEntityAtIndex(i).addComponent(new TestComponent());
    }

    world.update();

    blackhole.consume(world);
  }

  @Benchmark
  public void delete_view(IterationOneComponentWithViewBenchmarkState benchmarkState, Blackhole blackhole) {
    World world = benchmarkState.world;

    // destroy every 4th entity
    for (int i = 3; i < world.getCurrentCapacity(); i += 4) {
      world.getEntityAtIndex(i).destroy();
    }

    world.update();

    blackhole.consume(world);
  }

  /**
   * Replaces a few entities each frame in a world that stays at capacity, like a game spawning and destroying
   * projectiles. The only open slots are the ones just freed, so this measures the cost of finding them.
   */
  @Benchmark
  public void churn_fullWorld(IterationOneComponentBenchmarkState benchmarkState, Blackhole blackhole) {
    World world = benchmarkState.world;
    int frames = 100;
    int entitiesPerFrame = 100;
    int spacing = COUNT / entitiesPerFrame;

    for (int frame = 0; frame < frames; frame++) {
      // destroy entities spread evenly across the world, using different ones each frame
      for (int i = 0; i < entitiesPerFrame; i++) {
        world.getEntityAtIndex(i * spacing + frame).destroy();
      }

      world.update();

      // then create the same number of entities to fill the world again
      for (int i = 0; i < entitiesPerFrame; i++) {
        blackhole.consume(world.createEntity(new TestComponent()));
      }

      world.update();
    }

    blackhole.consume(world);
  }

  @Benchmark
  public void resizeWorld(Blackhole blackhole) {
    World world = new World(10);

    while (world.getEntityCount() < COUNT) {
      world.createEntity();

      // apply queued creations once the world is full, so the next creation resizes a world whose entities and
      // component arrays are populated
      if (world.getEntityCount() == world.getCurrentCapacity()) {
        world.update();
      }
    }

    world.update();

    blackhole.consume(world);
  }

  @Benchmark
  public void resizeWorldWithComponents(Blackhole blackhole) {
    World world = new World(10);

    while (world.getEntityCount() < COUNT) {
      world.createEntity(new TestComponent(), new TestComponent2(), new TestComponent3());

      // apply queued creations once the world is full, so the next creation resizes a world whose entities and
      // component arrays are populated
      if (world.getEntityCount() == world.getCurrentCapacity()) {
        world.update();
      }
    }

    world.update();

    blackhole.consume(world);
  }

  @Benchmark
  public void create_multipleViews(Blackhole blackhole) {
    World world = new World(COUNT);

    var views = IterationMultipleViewsBenchmarkState.createViews(world);

    for (int i = 0; i < world.getCurrentCapacity(); i++) {
      blackhole.consume(world.createEntity(IterationMultipleViewsBenchmarkState.componentsForIndex(i)));
    }

    world.update();

    blackhole.consume(views);
  }

  @Benchmark
  public void update_multipleViews(IterationMultipleViewsBenchmarkState benchmarkState, Blackhole blackhole) {
    World world = benchmarkState.world;

    // remove the component from every 4th entity
    for (int i = 3; i < world.getCurrentCapacity(); i += 4) {
      world.getEntityAtIndex(i).removeComponent(TestComponent.class);
    }

    world.update();

    // then add it back to those same entities
    for (int i = 3; i < world.getCurrentCapacity(); i += 4) {
      world.getEntityAtIndex(i).addComponent(new TestComponent());
    }

    world.update();

    blackhole.consume(world);
  }

  @Benchmark
  public void disable_multipleViews(IterationMultipleViewsBenchmarkState benchmarkState, Blackhole blackhole) {
    World world = benchmarkState.world;

    // disable every 4th entity
    for (int i = 3; i < world.getCurrentCapacity(); i += 4) {
      world.getEntityAtIndex(i).setDisabled(true);
    }

    world.update();

    // then enable those same entities
    for (int i = 3; i < world.getCurrentCapacity(); i += 4) {
      world.getEntityAtIndex(i).setDisabled(false);
    }

    world.update();

    blackhole.consume(world);
  }

  @Benchmark
  public void delete_multipleViews(IterationMultipleViewsBenchmarkState benchmarkState, Blackhole blackhole) {
    World world = benchmarkState.world;

    // destroy every 4th entity
    for (int i = 3; i < world.getCurrentCapacity(); i += 4) {
      world.getEntityAtIndex(i).destroy();
    }

    world.update();

    blackhole.consume(world);
  }

  private static class TestComponent implements Component {
    public String state;
  }

  private static class TestComponent2 implements Component {
    public String state;
  }

  private static class TestComponent3 implements Component {
    public String state;
  }

  @State(Scope.Thread)
  public static class OneComponentBenchmarkState {
    private World world;

    @Setup
    public void prepare() {
      world = new World(COUNT);

      for (int i = 0; i < world.getCurrentCapacity(); i++) {
        world.createEntity(new TestComponent());
      }

      world.update();
    }
  }

  @State(Scope.Thread)
  public static class IterationOneComponentBenchmarkState {
    private World world;

    @Setup(Level.Iteration)
    public void prepare() {
      world = new World(COUNT);

      for (int i = 0; i < world.getCurrentCapacity(); i++) {
        world.createEntity(new TestComponent());
      }

      world.update();
    }
  }

  @State(Scope.Thread)
  public static class IterationOneComponentWithViewBenchmarkState {
    private World world;
    private View1<TestComponent> view;

    @Setup(Level.Iteration)
    public void prepare() {
      world = new World(COUNT);

      for (int i = 0; i < world.getCurrentCapacity(); i++) {
        world.createEntity(new TestComponent());
      }

      world.update();

      view = world.view().of(TestComponent.class);
    }
  }

  private static class TestComponent4 implements Component {
    public String state;
  }

  private static class TestComponent5 implements Component {
    public String state;
  }

  private static class TestComponent6 implements Component {
    public String state;
  }

  /**
   * A world with many views over different component combinations, like a game with many systems. Every entity has
   * {@link TestComponent}, the component the update benchmark changes, and a mix of the other components based on its
   * index. Only 3 of the 16 views watch {@code TestComponent}, so most views do not care about that change.
   */
  @State(Scope.Thread)
  public static class IterationMultipleViewsBenchmarkState {
    private World world;
    private List<Object> views;

    @Setup(Level.Iteration)
    public void prepare() {
      world = new World(COUNT);

      for (int i = 0; i < world.getCurrentCapacity(); i++) {
        world.createEntity(componentsForIndex(i));
      }

      world.update();

      views = createViews(world);
    }

    private static List<Object> createViews(World world) {
      return List.of(
        world.view().of(TestComponent.class),
        world.view().of(TestComponent.class, TestComponent2.class),
        world.view().of(TestComponent.class, TestComponent3.class),
        world.view().of(TestComponent2.class),
        world.view().of(TestComponent3.class),
        world.view().of(TestComponent4.class),
        world.view().of(TestComponent5.class),
        world.view().of(TestComponent6.class),
        world.view().of(TestComponent2.class, TestComponent3.class),
        world.view().of(TestComponent2.class, TestComponent4.class),
        world.view().of(TestComponent3.class, TestComponent4.class),
        world.view().of(TestComponent4.class, TestComponent5.class),
        world.view().of(TestComponent5.class, TestComponent6.class),
        world.view().of(TestComponent2.class, TestComponent3.class, TestComponent4.class),
        world.view().of(TestComponent4.class, TestComponent5.class, TestComponent6.class),
        world.view().of(TestComponent2.class, TestComponent4.class, TestComponent6.class)
      );
    }

    // every entity has TestComponent, the low 5 bits of the index pick which of TestComponent2-6 it also has
    private static Component[] componentsForIndex(int index) {
      List<Component> components = new ArrayList<>(6);

      components.add(new TestComponent());

      if ((index & 1) != 0) components.add(new TestComponent2());
      if ((index & 2) != 0) components.add(new TestComponent3());
      if ((index & 4) != 0) components.add(new TestComponent4());
      if ((index & 8) != 0) components.add(new TestComponent5());
      if ((index & 16) != 0) components.add(new TestComponent6());

      return components.toArray(new Component[0]);
    }
  }

  @State(Scope.Thread)
  public static class MultipleComponentBenchmarkState {
    private World world;

    @Setup
    public void prepare() {
      world = new World(COUNT);

      for (int i = 0; i < world.getCurrentCapacity(); i++) {
        world.createEntity(new TestComponent(), new TestComponent2(), new TestComponent3());
      }

      world.update();
    }
  }
}
