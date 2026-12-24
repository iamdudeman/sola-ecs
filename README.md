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
task warms up less, so its scores run higher than the full task's.

### Full results

```
Benchmark                                          Mode  Cnt    Score    Error  Units
SolaEcsBenchmark.loopingForMultipleComponent       avgt   15   31.959 ±  0.322  ms/op
SolaEcsBenchmark.loopingForMultipleComponent_view  avgt   15    0.570 ±  0.002  ms/op
SolaEcsBenchmark.loopingForOneComponent            avgt   15   21.784 ±  0.411  ms/op
SolaEcsBenchmark.loopingForOneComponent_view       avgt   15    0.409 ±  0.002  ms/op
SolaEcsBenchmark.churn_fullWorld                     ss   30    1.509 ±  0.053  ms/op
SolaEcsBenchmark.create                              ss   30   62.483 ± 15.082  ms/op
SolaEcsBenchmark.create_multipleViews                ss   30  360.445 ± 46.389  ms/op
SolaEcsBenchmark.create_view                         ss   30   68.651 ± 15.503  ms/op
SolaEcsBenchmark.delete                              ss   30    6.370 ±  1.426  ms/op
SolaEcsBenchmark.delete_multipleViews                ss   30   80.883 ±  3.251  ms/op
SolaEcsBenchmark.delete_view                         ss   30   10.202 ±  3.248  ms/op
SolaEcsBenchmark.disable_multipleViews               ss   30  149.661 ± 16.191  ms/op
SolaEcsBenchmark.resizeWorld                         ss   30   47.827 ± 10.203  ms/op
SolaEcsBenchmark.resizeWorldWithComponents           ss   30   73.566 ± 16.268  ms/op
SolaEcsBenchmark.update                              ss   30    6.725 ±  1.957  ms/op
SolaEcsBenchmark.update_multipleViews                ss   30   46.081 ± 15.253  ms/op
SolaEcsBenchmark.update_view                         ss   30   13.565 ±  9.042  ms/op
```

### Quick results

```
Benchmark                                          Mode  Cnt    Score    Error  Units
SolaEcsBenchmark.loopingForMultipleComponent       avgt   10   52.348 ±  3.896  ms/op
SolaEcsBenchmark.loopingForMultipleComponent_view  avgt   10    0.572 ±  0.007  ms/op
SolaEcsBenchmark.loopingForOneComponent            avgt   10   25.421 ±  1.917  ms/op
SolaEcsBenchmark.loopingForOneComponent_view       avgt   10    0.416 ±  0.008  ms/op
SolaEcsBenchmark.churn_fullWorld                     ss   10    1.599 ±  0.235  ms/op
SolaEcsBenchmark.create                              ss   10   55.718 ± 28.767  ms/op
SolaEcsBenchmark.create_multipleViews                ss   10  362.265 ± 75.017  ms/op
SolaEcsBenchmark.create_view                         ss   10   69.374 ± 28.727  ms/op
SolaEcsBenchmark.delete                              ss   10   13.659 ± 14.777  ms/op
SolaEcsBenchmark.delete_multipleViews                ss   10  108.411 ± 50.666  ms/op
SolaEcsBenchmark.delete_view                         ss   10   14.529 ± 14.781  ms/op
SolaEcsBenchmark.disable_multipleViews               ss   10  158.112 ± 41.005  ms/op
SolaEcsBenchmark.resizeWorld                         ss   10   47.001 ± 22.626  ms/op
SolaEcsBenchmark.resizeWorldWithComponents           ss   10   71.133 ± 25.393  ms/op
SolaEcsBenchmark.update                              ss   10   12.695 ± 13.639  ms/op
SolaEcsBenchmark.update_multipleViews                ss   10   57.654 ± 31.480  ms/op
SolaEcsBenchmark.update_view                         ss   10   14.931 ±  6.848  ms/op
```
