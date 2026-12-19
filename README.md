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
    implementation("com.github.iamdudeman:sola-ecs:SOLA_ECS_VERSION")
    // if you want to utilize JsonWorldIo implementation
    implementation("com.github.iamdudeman:sola-json:4.0.1")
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
| `jmhBenchmark`      | ~3-4 min   | Precise results, such as before updating the full results below                                         |
| `jmhBenchmarkQuick` | ~1 min     | Checking small changes; precise for the looping benchmarks, rough for create, update, delete and resize |

Either task can run only some benchmarks with `-Pbenchmark=<regex>`, which is matched against benchmark names:

```shell
./gradlew jmhBenchmarkQuick -Pbenchmark=update
```

The looping benchmarks report the average time of one call (`avgt`). The create, update, delete and resize benchmarks
report the time of one run on a freshly built world (`ss`). Scores depend on the machine they ran on, so only compare
results from the same machine and the same task. The quick task warms up less, so its scores run higher than the
full task's.

### Full results

```
Benchmark                                          Mode  Cnt   Score    Error  Units
SolaEcsBenchmark.loopingForMultipleComponent       avgt   15  36.734 ±  1.183  ms/op
SolaEcsBenchmark.loopingForMultipleComponent_view  avgt   15   0.722 ±  0.005  ms/op
SolaEcsBenchmark.loopingForOneComponent            avgt   15  19.110 ±  1.588  ms/op
SolaEcsBenchmark.loopingForOneComponent_view       avgt   15   0.489 ±  0.004  ms/op
SolaEcsBenchmark.create                              ss   30  20.049 ±  2.943  ms/op
SolaEcsBenchmark.create_view                         ss   30  44.002 ± 12.934  ms/op
SolaEcsBenchmark.delete                              ss   30   5.077 ±  2.303  ms/op
SolaEcsBenchmark.delete_view                         ss   30   8.354 ±  6.156  ms/op
SolaEcsBenchmark.resizeWorld                         ss   30  24.612 ±  7.583  ms/op
SolaEcsBenchmark.resizeWorldWithComponents           ss   30  45.243 ± 13.263  ms/op
SolaEcsBenchmark.update                              ss   30   6.318 ±  3.373  ms/op
SolaEcsBenchmark.update_view                         ss   30   9.828 ±  2.193  ms/op
```

### Quick results

```
Benchmark                                          Mode  Cnt   Score    Error  Units
SolaEcsBenchmark.loopingForMultipleComponent       avgt   10  52.267 ±  3.182  ms/op
SolaEcsBenchmark.loopingForMultipleComponent_view  avgt   10   0.895 ±  0.095  ms/op
SolaEcsBenchmark.loopingForOneComponent            avgt   10  24.920 ±  5.280  ms/op
SolaEcsBenchmark.loopingForOneComponent_view       avgt   10   0.417 ±  0.004  ms/op
SolaEcsBenchmark.create                              ss   10  21.814 ± 12.345  ms/op
SolaEcsBenchmark.create_view                         ss   10  43.889 ± 23.840  ms/op
SolaEcsBenchmark.delete                              ss   10   3.966 ±  0.742  ms/op
SolaEcsBenchmark.delete_view                         ss   10  11.524 ±  8.048  ms/op
SolaEcsBenchmark.resizeWorld                         ss   10  20.421 ± 14.165  ms/op
SolaEcsBenchmark.resizeWorldWithComponents           ss   10  46.990 ± 22.185  ms/op
SolaEcsBenchmark.update                              ss   10   6.675 ±  5.190  ms/op
SolaEcsBenchmark.update_view                         ss   10   9.132 ±  3.378  ms/op
```
