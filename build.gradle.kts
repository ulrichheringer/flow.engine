plugins {
    `java-library`
    kotlin("jvm") version "2.3.10"
    `maven-publish`
    id("org.jreleaser") version "1.23.0"
}

import java.io.File

group = "lat.heringer"
version = "0.1.0"
description = "A type-safe Kotlin workflow engine based on enum states and actions."
val projectGroup = group.toString()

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
        maven {
            name = "staging"
            url = layout.buildDirectory.dir("staging-deploy").get().asFile.toURI()
        }
    }
}

jreleaser {
    release {
        github {
            skipTag = true
            skipRelease = true
            overwrite = false
            token = providers.gradleProperty("githubToken")
                .orNull
                ?: System.getenv("JRELEASER_GITHUB_TOKEN")
                ?: "noop"
        }
    }

    signing {
        active = org.jreleaser.model.Active.ALWAYS

        pgp {
            active = org.jreleaser.model.Active.ALWAYS
            armored = true
            verify = false
            passphrase = providers.gradleProperty("signingPassword")
                .orNull
                ?: System.getenv("ORG_GRADLE_PROJECT_signingPassword")
            val signingPublicKeyFile = providers.gradleProperty("signingPublicKeyFile")
                .orNull
                ?: System.getenv("ORG_GRADLE_PROJECT_signingPublicKeyFile")

            val signingKeyFile = providers.gradleProperty("signingKeyFile")
                .orNull
                ?: System.getenv("ORG_GRADLE_PROJECT_signingKeyFile")

            if (!signingKeyFile.isNullOrBlank()) {
                mode = org.jreleaser.model.Signing.Mode.FILE
                secretKey = signingKeyFile
                if (!signingPublicKeyFile.isNullOrBlank()) {
                    publicKey = signingPublicKeyFile
                }
            } else {
                val signingKey = providers.gradleProperty("signingKey")
                    .orNull
                    ?: System.getenv("ORG_GRADLE_PROJECT_signingKey")

                if (!signingKey.isNullOrBlank()) {
                    mode = org.jreleaser.model.Signing.Mode.MEMORY
                    secretKey = signingKey
                }
            }
        }
    }

    deploy {
        maven {
            mavenCentral {
                create("sonatype") {
                    active = org.jreleaser.model.Active.RELEASE
                    url = "https://central.sonatype.com/api/v1/publisher"
                    namespace = projectGroup
                    stagingRepository("build/staging-deploy")

                    username = providers.gradleProperty("centralUsername")
                        .orNull
                        ?: System.getenv("CENTRAL_USERNAME")
                    password = providers.gradleProperty("centralPassword")
                        .orNull
                        ?: System.getenv("CENTRAL_PASSWORD")
                }
            }
        }
    }
}

tasks.named("jreleaserDeploy") {
    dependsOn("publishAllPublicationsToStagingRepository")
}

tasks.register("releaseToMavenCentral") {
    group = "release"
    description = "Stages artifacts locally and deploys them to Maven Central via JReleaser."
    dependsOn("clean", "jreleaserDeploy")
}

tasks.test {
    useJUnitPlatform()
}
