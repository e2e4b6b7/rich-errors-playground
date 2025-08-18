plugins {
    kotlin("jvm") version "2.2.255-SNAPSHOT"
    application
}

repositories {
    mavenLocal()
    mavenCentral()
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("playground.MainKt")
}

configurations.all {
    resolutionStrategy.eachDependency {
      if (requested.group == "org.jetbrains.kotlin") {
        useVersion("2.2.255-SNAPSHOT")
        because("keep KGP, compiler, stdlib exactly in sync")
      }
    }
  }

tasks.register<Jar>("fatJar") {
    archiveClassifier.set("all")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    manifest {
        attributes(
            "Main-Class" to application.mainClass.get()
        )
    }

    from(sourceSets.main.get().output)
    from(
        configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) }
    )
}
