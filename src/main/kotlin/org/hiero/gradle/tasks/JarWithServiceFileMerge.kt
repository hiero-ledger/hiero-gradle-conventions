// SPDX-License-Identifier: Apache-2.0
package org.hiero.gradle.tasks

import java.io.File
import javax.inject.Inject
import org.gradle.api.file.ArchiveOperations
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.bundling.Jar
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "Not worth caching")
abstract class JarWithServiceFileMerge : Jar() {

    @get:Classpath abstract val classpath: ConfigurableFileCollection

    @Inject protected abstract fun getArchives(): ArchiveOperations

    override fun copy() {
        // For entries for which duplications is expected, add only the first (and EXCLUDE others)
        filesMatching("*") { duplicatesStrategy = DuplicatesStrategy.EXCLUDE }
        filesMatching("META-INF/*") { duplicatesStrategy = DuplicatesStrategy.EXCLUDE }
        filesMatching("META-INF/helidon/*") { duplicatesStrategy = DuplicatesStrategy.EXCLUDE }
        exclude(
            "META-INF/*.DSA",
            "META-INF/*.RSA",
            "META-INF/*.SF",
            "META-INF/INDEX.LIST",
            "META-INF/maven/**",
            "META-INF/versions/**/OSGI-INF/MANIFEST.MF",
            "META-INF/versions/**/module-info.class",
            "module-info.class",
        )

        val zipTrees = classpath.map { getArchives().zipTree(it) }
        from(zipTrees.map { it.matching { exclude("META-INF/services/**") } })

        val mergedServiceFiles =
            zipTrees
                .map { it.matching { include("META-INF/services/**") } }
                .flatMap { it.files }
                .groupBy { it.name }
                .mapValues { entry ->
                    entry.value
                        .flatMap { it.readLines() }
                        .filter { it.isNotBlank() }
                        .joinToString("\n") + "\n"
                }
        val servicesTmpDir = File(temporaryDir, "services")
        servicesTmpDir.delete()
        servicesTmpDir.mkdirs()
        mergedServiceFiles.forEach { (fileName, content) ->
            File(servicesTmpDir, fileName).writeText(content)
        }
        into("META-INF/services") { from(servicesTmpDir) }

        super.copy()
    }
}
