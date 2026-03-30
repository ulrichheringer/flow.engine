plugins {
    `java-library`
    kotlin("jvm") version "2.3.10"
    `maven-publish`
    signing
}

import java.io.File

group = "lat.heringer"
version = "0.1.0"
description = "A type-safe Kotlin workflow engine based on enum states and actions."

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}

java {
    withSourcesJar()
    withJavadocJar()
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
            artifactId = "flow.engine"

            pom {
                name.set("flow.engine")
                description.set(project.description)
                url.set("https://github.com/ulrichheringer/flow.engine")

                licenses {
                    license {
                        name.set("Apache License, Version 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        distribution.set("repo")
                    }
                }

                developers {
                    developer {
                        id.set("ulrichheringer")
                        name.set("Pedro Heringer")
                        email.set("heringer.dev@icloud.com")
                    }
                }

                scm {
                    url.set("https://github.com/ulrichheringer/flow.engine")
                    connection.set("scm:git:https://github.com/ulrichheringer/flow.engine.git")
                    developerConnection.set("scm:git:https://github.com/ulrichheringer/flow.engine.git")
                }
            }
        }
    }

    repositories {
        val centralSnapshotsUrl = providers.gradleProperty("centralSnapshotsUrl")
            .orNull
            ?: System.getenv("CENTRAL_SNAPSHOTS_URL")

        if (!centralSnapshotsUrl.isNullOrBlank()) {
            maven {
                name = "CentralSnapshots"
                url = uri(centralSnapshotsUrl)

                credentials {
                    username = providers.gradleProperty("centralUsername")
                        .orNull
                        ?: System.getenv("CENTRAL_USERNAME")
                        ?: ""
                    password = providers.gradleProperty("centralPassword")
                        .orNull
                        ?: System.getenv("CENTRAL_PASSWORD")
                        ?: ""
                }
            }
        }
    }
}

signing {
    val signingKey = providers.gradleProperty("signingKey")
        .orNull
        ?: System.getenv("ORG_GRADLE_PROJECT_signingKey")
    val signingKeyFile = providers.gradleProperty("signingKeyFile")
        .orNull
        ?: System.getenv("ORG_GRADLE_PROJECT_signingKeyFile")
    val signingPassword = providers.gradleProperty("signingPassword")
        .orNull
        ?: System.getenv("ORG_GRADLE_PROJECT_signingPassword")
    val signingKeyValue = when {
        !signingKey.isNullOrBlank() -> signingKey
        !signingKeyFile.isNullOrBlank() -> File(signingKeyFile).readText(Charsets.UTF_8)
        else -> null
    }

    if (!signingKeyValue.isNullOrBlank()) {
        useInMemoryPgpKeys(signingKeyValue, signingPassword)
        sign(publishing.publications)
    }
}

tasks.test {
    useJUnitPlatform()
}
