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
SolaEcsBenchmark.loopingForMultipleComponent       avgt   15   26.808 ±  2.207  ms/op
SolaEcsBenchmark.loopingForMultipleComponent_view  avgt   15    0.590 ±  0.017  ms/op
SolaEcsBenchmark.loopingForOneComponent            avgt   15   16.740 ±  1.188  ms/op
SolaEcsBenchmark.loopingForOneComponent_view       avgt   15    0.469 ±  0.046  ms/op
SolaEcsBenchmark.churn_fullWorld                     ss   30    0.838 ±  0.028  ms/op
SolaEcsBenchmark.create                              ss   30   21.452 ±  3.755  ms/op
SolaEcsBenchmark.create_multipleViews                ss   30  267.063 ± 48.220  ms/op
SolaEcsBenchmark.create_view                         ss   30   39.559 ± 11.745  ms/op
SolaEcsBenchmark.delete                              ss   30    2.115 ±  0.364  ms/op
SolaEcsBenchmark.delete_multipleViews                ss   30   70.884 ±  2.871  ms/op
SolaEcsBenchmark.delete_view                         ss   30    4.286 ±  0.838  ms/op
SolaEcsBenchmark.disable_multipleViews               ss   30  123.891 ± 24.020  ms/op
SolaEcsBenchmark.resizeWorld                         ss   30   18.188 ±  6.589  ms/op
SolaEcsBenchmark.resizeWorldWithComponents           ss   30   41.733 ± 11.509  ms/op
SolaEcsBenchmark.update                              ss   30    5.357 ±  2.151  ms/op
SolaEcsBenchmark.update_multipleViews                ss   30   31.103 ±  4.549  ms/op
SolaEcsBenchmark.update_view                         ss   30    7.975 ±  1.469  ms/op
```

### Quick results

```
Benchmark                                          Mode  Cnt    Score    Error  Units
SolaEcsBenchmark.loopingForMultipleComponent       avgt   10   23.787 ±  0.771  ms/op
SolaEcsBenchmark.loopingForMultipleComponent_view  avgt   10    0.568 ±  0.005  ms/op
SolaEcsBenchmark.loopingForOneComponent            avgt   10   18.068 ±  0.547  ms/op
SolaEcsBenchmark.loopingForOneComponent_view       avgt   10    0.463 ±  0.004  ms/op
SolaEcsBenchmark.churn_fullWorld                     ss   10    0.916 ±  0.192  ms/op
SolaEcsBenchmark.create                              ss   10   21.393 ±  3.600  ms/op
SolaEcsBenchmark.create_multipleViews                ss   10  260.029 ± 75.343  ms/op
SolaEcsBenchmark.create_view                         ss   10   40.722 ± 22.736  ms/op
SolaEcsBenchmark.delete                              ss   10    3.615 ±  6.834  ms/op
SolaEcsBenchmark.delete_multipleViews                ss   10   79.867 ± 33.570  ms/op
SolaEcsBenchmark.delete_view                         ss   10    4.794 ±  2.074  ms/op
SolaEcsBenchmark.disable_multipleViews               ss   10  120.310 ± 28.928  ms/op
SolaEcsBenchmark.resizeWorld                         ss   10   18.663 ± 14.451  ms/op
SolaEcsBenchmark.resizeWorldWithComponents           ss   10   43.416 ± 19.696  ms/op
SolaEcsBenchmark.update                              ss   10    4.793 ±  1.280  ms/op
SolaEcsBenchmark.update_multipleViews                ss   10   27.012 ± 11.586  ms/op
SolaEcsBenchmark.update_view                         ss   10    8.899 ±  4.522  ms/op
```
