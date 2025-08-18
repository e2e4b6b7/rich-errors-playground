# Steps to reproduce

- Publish kotlin compiler from `romanv/rich-error` to mavenLocal:
  ```bash
  ./gradlew publishToMavenLocal
  ```
  to re-publish:
  ```bash
  rm -rf ~/.m2/repository/org/jetbrains/kotlin/*/2.2.255-SNAPSHOT
  rm -rf ~/.gradle/caches/modules-2/files-2.1/org.jetbrains.kotlin
  ./gradlew --refresh-dependencies clean publishToMavenLocal
  ```
- Execute with `run.sh` (Idea sometimes do weird stuff with dependencies)
