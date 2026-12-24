# sola-ecs

SolaEcs is a small entity component system implementation for Java 17.
It is being developed alongside a 2D game engine written in Java so features will be added as the engine requires them.

[![Java CI](https://github.com/iamdudeman/sola-ecs/actions/workflows/ci_build.yml/badge.svg)](https://github.com/iamdudeman/sola-ecs/actions/workflows/ci_build.yml)
[![Javadocs Link](https://img.shields.io/badge/Javadocs-blue.svg)](https://iamdudeman.github.io/sola-ecs/)
[![](https://jitpack.io/v/iamdudeman/sola-ecs.svg)](https://jitpack.io/#iamdudeman/sola-ecs)

## Download

### Gradle + Jitpack:

```kotlin
repositories {
    maven {
        url = uri("https://jitpack.io")
    }
}

dependencies {
    implementation("com.github.iamdudeman:sola-ecs:<SOLA_ECS_VERSION>")
    // if you want to utilize JsonWorldIo implementation
    implementation("com.github.iamdudeman:sola-json:<SOLA_JSON_VERSION>")
}
```

[sola-ecs jar downloads](https://github.com/iamdudeman/sola-ecs/releases) hosted on GitHub releases.

## Example usage

```java
public class Example {
    public static void main(String[] args) {
        World world = new World(2);

        world.createEntity(new ExampleComponent("message one"));
        world.createEntity(new ExampleComponent("message two"));

        SolaEcs solaEcs = new SolaEcs(world, new ExampleSystem());

        solaEcs.updateWorld(16f);
    }

    private record ExampleComponent(String message) implements Component {
    }

    private static class ExampleSystem extends EcsSystem {
        @Override
        public void update(World world, float deltaTime) {
            world.view().of(ExampleComponent.class)
                .getEntries()
                .forEach(entry -> System.out.println(entry.c1().message()));
        }
    }
}
```

## Performance

Benchmarks are in `SolaEcsBenchmark` and run via gradle tasks in the verification category:

| Task                | Takes      | Use for                                                                                                  |
|---------------------|------------|----------------------------------------------------------------------------------------------------------|
| `jmhBenchmark`      | ~6 min     | Precise results, such as before updating the full results below                                         |
| `jmhBenchmarkQuick` | ~2 min     | Checking small changes; precise for the looping benchmarks, rough for the rest                           |

Either task can run only some benchmarks with `-Pbenchmark=<regex>`, which is matched against benchmark names:

```shell
./gradlew jmhBenchmarkQuick -Pbenchmark=update
```

The looping benchmarks report the average time of one call (`avgt`). The churn, create, update, disable, delete and
resize benchmarks report the time of one run on a freshly built world (`ss`). The `_multipleViews` benchmarks run on a
world with 16 views over different component combinations. `update_multipleViews` changes a component that only 3 of
those views watch. The `churn_fullWorld` benchmark runs 100 frames on a world at capacity, destroying and recreating 100
entities each frame.

Scores depend on the machine they ran on, so only compare results from the same machine and the same task. The quick
task warms up less and takes fewer samples, so its scores are less reliable. A single pause, such as garbage
collection, can skew an `ss` score, which shows up as a large error.

### Full results

```
Benchmark                                          Mode  Cnt    Score    Error  Units
SolaEcsBenchmark.loopingForMultipleComponent       avgt   15   31.999 ±  2.698  ms/op
SolaEcsBenchmark.loopingForMultipleComponent_view  avgt   15    0.564 ±  0.003  ms/op
SolaEcsBenchmark.loopingForOneComponent            avgt   15   21.498 ±  0.676  ms/op
SolaEcsBenchmark.loopingForOneComponent_view       avgt   15    0.399 ±  0.002  ms/op
SolaEcsBenchmark.churn_fullWorld                     ss   30    2.737 ±  4.446  ms/op
SolaEcsBenchmark.create                              ss   30   58.848 ± 13.923  ms/op
SolaEcsBenchmark.create_multipleViews                ss   30  304.070 ± 48.451  ms/op
SolaEcsBenchmark.create_view                         ss   30   66.251 ± 15.198  ms/op
SolaEcsBenchmark.delete                              ss   30    7.897 ±  4.682  ms/op
SolaEcsBenchmark.delete_multipleViews                ss   30   83.988 ±  9.092  ms/op
SolaEcsBenchmark.delete_view                         ss   30    9.777 ±  2.494  ms/op
SolaEcsBenchmark.disable_multipleViews               ss   30  122.156 ± 16.903  ms/op
SolaEcsBenchmark.resizeWorld                         ss   30   43.244 ± 10.937  ms/op
SolaEcsBenchmark.resizeWorldWithComponents           ss   30   68.205 ± 14.118  ms/op
SolaEcsBenchmark.update                              ss   30    6.456 ±  1.421  ms/op
SolaEcsBenchmark.update_multipleViews                ss   30   38.773 ± 15.504  ms/op
SolaEcsBenchmark.update_view                         ss   30   13.403 ±  8.854  ms/op
```

### Quick results

```
Benchmark                                          Mode  Cnt    Score    Error  Units
SolaEcsBenchmark.loopingForMultipleComponent       avgt   10   32.702 ±  1.108  ms/op
SolaEcsBenchmark.loopingForMultipleComponent_view  avgt   10    0.563 ±  0.002  ms/op
SolaEcsBenchmark.loopingForOneComponent            avgt   10   20.418 ±  0.792  ms/op
SolaEcsBenchmark.loopingForOneComponent_view       avgt   10    0.400 ±  0.002  ms/op
SolaEcsBenchmark.churn_fullWorld                     ss   10    1.525 ±  0.157  ms/op
SolaEcsBenchmark.create                              ss   10   57.177 ± 27.329  ms/op
SolaEcsBenchmark.create_multipleViews                ss   10  309.810 ± 82.280  ms/op
SolaEcsBenchmark.create_view                         ss   10   65.664 ± 27.871  ms/op
SolaEcsBenchmark.delete                              ss   10    7.309 ±  4.419  ms/op
SolaEcsBenchmark.delete_multipleViews                ss   10   79.682 ±  8.613  ms/op
SolaEcsBenchmark.delete_view                         ss   10   12.236 ±  7.141  ms/op
SolaEcsBenchmark.disable_multipleViews               ss   10  115.775 ±  9.258  ms/op
SolaEcsBenchmark.resizeWorld                         ss   10   44.599 ± 20.814  ms/op
SolaEcsBenchmark.resizeWorldWithComponents           ss   10   69.943 ± 25.039  ms/op
SolaEcsBenchmark.update                              ss   10    6.755 ±  4.299  ms/op
SolaEcsBenchmark.update_multipleViews                ss   10   29.132 ±  8.122  ms/op
SolaEcsBenchmark.update_view                         ss   10   18.266 ± 22.580  ms/op
```
