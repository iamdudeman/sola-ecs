plugins {
  id("idea")
  id("java-library")
  id("maven-publish")
}

version = "2.3.2"

java {
  toolchain {
    languageVersion.set(JavaLanguageVersion.of(17))
  }

  withSourcesJar()
  withJavadocJar()
}

repositories {
  mavenCentral()
  maven {
    url = uri("https://jitpack.io")
  }
}

dependencies {
  api("com.github.iamdudeman:sola-json:5.0.0")

  // nullability annotations
  api("org.jspecify:jspecify:1.0.0")

  // unit testing
  testImplementation("org.junit.jupiter:junit-jupiter:5.11.0")
  testImplementation("org.mockito:mockito-junit-jupiter:5.11.0")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")

  // performance testing dependencies
  testImplementation("org.openjdk.jmh:jmh-core:1.37")
  testAnnotationProcessor("org.openjdk.jmh:jmh-generator-annprocess:1.37")
}

tasks.test {
  useJUnitPlatform()
  testLogging {
    events("passed", "skipped", "failed")
  }
}

tasks.javadoc {
  options.memberLevel = JavadocMemberLevel.PROTECTED
}

publishing {
  publications {
    create<MavenPublication>("maven") {
      groupId = "technology.sola.ecs"
      artifactId = "sola-ecs"
      version = version

      from(components["java"])
    }
  }
}

idea {
  module {
    isDownloadJavadoc = true
    isDownloadSources = true
  }
}

tasks.register("jmhBenchmark", JavaExec::class) {
  group = "verification"
  description = "Execute jmh benchmark comparisons"
  mainClass = "org.openjdk.jmh.Main"

  classpath = sourceSets.test.get().runtimeClasspath
  args(listOfNotNull(findProperty("benchmark")))
}

tasks.register("jmhBenchmarkQuick", JavaExec::class) {
  group = "verification"
  description = "Execute a quick, less precise jmh benchmark run for checking small changes"
  mainClass = "org.openjdk.jmh.Main"

  classpath = sourceSets.test.get().runtimeClasspath
  // one fork with fewer, shorter iterations; time options only affect the average time benchmarks
  args("-f", "1", "-wi", "5", "-i", "10", "-w", "300ms", "-r", "300ms")
  args(listOfNotNull(findProperty("benchmark")))
}
