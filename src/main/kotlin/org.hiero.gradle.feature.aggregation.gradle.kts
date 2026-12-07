// SPDX-License-Identifier: Apache-2.0
plugins {
    id("java")
    id("org.gradlex.java-module-dependencies")
    id("org.hiero.gradle.base.jpms-modules")
}

configurations.implementation {
    withDependencies {
        // If dependencies are not defined explicitly, auto-depend on all projects that are known to
        // contain Java Modules.
        if (isEmpty()) {
            javaModuleDependencies.allLocalModules().forEach { localModule ->
                project.dependencies.add(
                    "implementation",
                    project.dependencies.project(localModule.projectPath),
                )
            }
        }
    }
}

// The 'aggregation' project is not supposed to have source code. The 'java' plugin is applied only
// for its dependency management features. Therefore, the following tasks which are part of
// 'assemble' are disabled.
tasks.compileJava {
    classpath = files()
    enabled = false
}

// Be lenient wrt. empty Jars for projects where 'main' is empty.
// Without this, IDEA import may fail:
// https://youtrack.jetbrains.com/issue/IDEA-359946/isolated-Projects-sync-fails-on-org.gradlex.extra-java-module-info
extraJavaModuleInfo.failOnMissingModuleInfo = false

tasks.processResources { enabled = false }

tasks.jar { enabled = false }
