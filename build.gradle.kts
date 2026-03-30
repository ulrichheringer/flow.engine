plugins {
    `java-library`
    kotlin("jvm") version "2.3.10"
    `maven-publish`
}

group = "dev.heringer"
version = "1.0-SNAPSHOT"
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
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
            artifactId = "flow.engine"

            pom {
                name.set("flow.engine")
                description.set(project.description)

                licenses {
                    license {
                        name.set("Proprietary")
                        comments.set("No rights are granted except by prior written authorization from Pedro Heringer.")
                        distribution.set("repo")
                    }
                }

                developers {
                    developer {
                        name.set("Pedro Heringer")
                        email.set("heringer.dev@icloud.com")
                    }
                }
            }
        }
    }

    repositories {
        val githubPackagesOwner = providers.gradleProperty("githubPackagesOwner")
            .orNull
            ?: System.getenv("GITHUB_REPOSITORY_OWNER")
        val githubPackagesRepo = providers.gradleProperty("githubPackagesRepo")
            .orNull
            ?: System.getenv("GITHUB_REPOSITORY")?.substringAfter('/')

        if (!githubPackagesOwner.isNullOrBlank() && !githubPackagesRepo.isNullOrBlank()) {
            maven {
                name = "GitHubPackages"
                url = uri("https://maven.pkg.github.com/$githubPackagesOwner/$githubPackagesRepo")

                credentials {
                    username = providers.gradleProperty("gpr.user")
                        .orNull
                        ?: System.getenv("GITHUB_ACTOR")
                        ?: ""
                    password = providers.gradleProperty("gpr.key")
                        .orNull
                        ?: System.getenv("GITHUB_TOKEN")
                        ?: ""
                }
            }
        }
    }
}

tasks.test {
    useJUnitPlatform()
}
