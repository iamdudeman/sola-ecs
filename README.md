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
SolaEcsBenchmark.loopingForMultipleComponent       avgt   15   22.869 ±  1.954  ms/op
SolaEcsBenchmark.loopingForMultipleComponent_view  avgt   15    0.703 ±  0.025  ms/op
SolaEcsBenchmark.loopingForOneComponent            avgt   15   13.211 ±  0.243  ms/op
SolaEcsBenchmark.loopingForOneComponent_view       avgt   15    0.452 ±  0.003  ms/op
SolaEcsBenchmark.churn_fullWorld                     ss   30    0.635 ±  0.039  ms/op
SolaEcsBenchmark.create                              ss   30   13.074 ±  3.285  ms/op
SolaEcsBenchmark.create_multipleViews                ss   30  260.953 ± 43.238  ms/op
SolaEcsBenchmark.create_view                         ss   30   30.155 ±  9.555  ms/op
SolaEcsBenchmark.delete                              ss   30    2.155 ±  0.179  ms/op
SolaEcsBenchmark.delete_multipleViews                ss   30   69.783 ±  2.889  ms/op
SolaEcsBenchmark.delete_view                         ss   30    3.963 ±  0.485  ms/op
SolaEcsBenchmark.disable_multipleViews               ss   30  115.287 ± 15.188  ms/op
SolaEcsBenchmark.resizeWorld                         ss   30    9.798 ±  4.256  ms/op
SolaEcsBenchmark.resizeWorldWithComponents           ss   30   35.315 ±  9.746  ms/op
SolaEcsBenchmark.update                              ss   30    4.829 ±  1.674  ms/op
SolaEcsBenchmark.update_multipleViews                ss   30   33.918 ± 18.153  ms/op
SolaEcsBenchmark.update_view                         ss   30   10.119 ±  4.911  ms/op
```

### Quick results

```
Benchmark                                          Mode  Cnt    Score    Error  Units
SolaEcsBenchmark.loopingForMultipleComponent       avgt   10   21.223 ±  0.677  ms/op
SolaEcsBenchmark.loopingForMultipleComponent_view  avgt   10    0.673 ±  0.021  ms/op
SolaEcsBenchmark.loopingForOneComponent            avgt   10   11.080 ±  0.224  ms/op
SolaEcsBenchmark.loopingForOneComponent_view       avgt   10    0.453 ±  0.003  ms/op
SolaEcsBenchmark.churn_fullWorld                     ss   10    0.697 ±  0.230  ms/op
SolaEcsBenchmark.create                              ss   10   15.580 ±  7.900  ms/op
SolaEcsBenchmark.create_multipleViews                ss   10  254.837 ± 61.667  ms/op
SolaEcsBenchmark.create_view                         ss   10   28.937 ± 19.756  ms/op
SolaEcsBenchmark.delete                              ss   10    2.451 ±  0.901  ms/op
SolaEcsBenchmark.delete_multipleViews                ss   10   77.187 ± 29.669  ms/op
SolaEcsBenchmark.delete_view                         ss   10    4.345 ±  1.843  ms/op
SolaEcsBenchmark.disable_multipleViews               ss   10  110.643 ± 10.328  ms/op
SolaEcsBenchmark.resizeWorld                         ss   10   10.034 ±  6.826  ms/op
SolaEcsBenchmark.resizeWorldWithComponents           ss   10   36.828 ± 22.052  ms/op
SolaEcsBenchmark.update                              ss   10    4.390 ±  0.757  ms/op
SolaEcsBenchmark.update_multipleViews                ss   10   30.453 ± 33.343  ms/op
SolaEcsBenchmark.update_view                         ss   10    7.936 ±  2.088  ms/op
```
