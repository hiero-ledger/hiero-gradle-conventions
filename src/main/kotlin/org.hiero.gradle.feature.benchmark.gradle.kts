// SPDX-License-Identifier: Apache-2.0
import me.champeau.jmh.JMHTask
import org.hiero.gradle.tasks.JarWithServiceFileMerge

plugins {
    id("java")
    id("org.hiero.gradle.base.jpms-modules")
    id("me.champeau.jmh")
}

jmh {
    jmhVersion = "1.37"
    includeTests = false
    // Filter JMH tests from command line via -PjmhTests=...
    val commandLineIncludes = providers.gradleProperty("jmhTests")
    if (commandLineIncludes.isPresent) {
        includes.add(commandLineIncludes.get())
    }
}

dependencies {
    // Required for the JMH IDEA plugin:
    // https://plugins.jetbrains.com/plugin/7529-jmh-java-microbenchmark-harness
    jmhAnnotationProcessor("org.openjdk.jmh:jmh-generator-annprocess:${jmh.jmhVersion.get()}")
}

val jmhJarWithMergedServiceFiles =
    tasks.register<JarWithServiceFileMerge>("jmhJarWithMergedServiceFiles") {
        archiveClassifier = "jmh-merged"
        isZip64 = true
        manifest { attributes("Main-Class" to "org.openjdk.jmh.Main", "Multi-Release" to "true") }
        from(project.sourceSets.jmh.get().output)
        classpath.from(configurations.jmhRuntimeClasspath)
    }

tasks.withType<JMHTask>().configureEach {
    group = "jmh"
    outputs.upToDateWhen { false }
    jarArchive = jmhJarWithMergedServiceFiles.flatMap { it.archiveFile }
    jvm = javaToolchains.launcherFor(java.toolchain).map { it.executablePath }.get().asFile.path
}
