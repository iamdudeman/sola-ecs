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
SolaEcsBenchmark.loopingForMultipleComponent       avgt   15  37.120 ±  1.846  ms/op
SolaEcsBenchmark.loopingForMultipleComponent_view  avgt   15   3.341 ±  0.075  ms/op
SolaEcsBenchmark.loopingForOneComponent            avgt   15  18.869 ±  1.639  ms/op
SolaEcsBenchmark.loopingForOneComponent_view       avgt   15   2.879 ±  0.040  ms/op
SolaEcsBenchmark.create                              ss   30  19.712 ±  2.341  ms/op
SolaEcsBenchmark.create_view                         ss   30  48.823 ± 15.061  ms/op
SolaEcsBenchmark.delete                              ss   30   4.090 ±  0.423  ms/op
SolaEcsBenchmark.delete_view                         ss   30   6.923 ±  1.570  ms/op
SolaEcsBenchmark.resizeWorld                         ss   30  24.049 ±  7.519  ms/op
SolaEcsBenchmark.resizeWorldWithComponents           ss   30  45.833 ± 13.283  ms/op
SolaEcsBenchmark.update                              ss   30   5.144 ±  1.443  ms/op
SolaEcsBenchmark.update_view                         ss   30   9.960 ±  2.391  ms/op
```

### Quick results

```
Benchmark                                          Mode  Cnt   Score    Error  Units
SolaEcsBenchmark.loopingForMultipleComponent       avgt   10  53.297 ±  1.881  ms/op
SolaEcsBenchmark.loopingForMultipleComponent_view  avgt   10   5.603 ±  0.327  ms/op
SolaEcsBenchmark.loopingForOneComponent            avgt   10  29.170 ±  1.097  ms/op
SolaEcsBenchmark.loopingForOneComponent_view       avgt   10   4.588 ±  0.293  ms/op
SolaEcsBenchmark.create                              ss   10  32.495 ± 12.402  ms/op
SolaEcsBenchmark.create_view                         ss   10  65.251 ± 28.633  ms/op
SolaEcsBenchmark.delete                              ss   10   7.867 ±  2.128  ms/op
SolaEcsBenchmark.delete_view                         ss   10  20.489 ± 36.160  ms/op
SolaEcsBenchmark.resizeWorld                         ss   10  27.796 ± 16.022  ms/op
SolaEcsBenchmark.resizeWorldWithComponents           ss   10  57.486 ± 27.638  ms/op
SolaEcsBenchmark.update                              ss   10   6.869 ±  1.696  ms/op
SolaEcsBenchmark.update_view                         ss   10  19.698 ± 12.151  ms/op
```
