plugins {
    java
    id("org.jetbrains.kotlin.jvm")
    id("net.minecraftforge.gradle") version "7.0.42"
}

group = "dev.vornmc.groundrules"
version = "0.1.0+26.3-forge"
base.archivesName.set("groundrules")

java {
    withSourcesJar()
    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(25)
    }
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_25)
    }
}

repositories {
    minecraft.mavenizer(this)
    maven(fg.forgeMaven)
    maven(fg.minecraftLibsMaven)
    mavenCentral {
        content {
            excludeGroupByRegex("net\\.minecraftforge(\\..*)?")
        }
    }
}

minecraft {
    runs {
        register("server") {
            workingDir.set(layout.projectDirectory.dir("run-forge"))
            args("--nogui", "--mixin.config", "groundrules.mixins.json")
        }
    }
}

val embeddedKotlin by configurations.creating

dependencies {
    "implementation"(minecraft.dependency("net.minecraftforge:forge:26.3-66.1.11"))
    "embeddedKotlin"("org.jetbrains.kotlin:kotlin-stdlib:2.5.0")
    "testImplementation"("org.junit.jupiter:junit-jupiter:5.11.4")
    "testRuntimeOnly"("org.junit.platform:junit-platform-launcher:1.11.4")
}

sourceSets {
    main {
        java.setSrcDirs(listOf("../src/main/java", "../src/forge/java") + listOf("../src/compat/legacy/java", "../src/compat/spreading/java", "../src/compat/26.3/java"))
        kotlin.setSrcDirs(listOf("../src/main/kotlin"))
        resources.setSrcDirs(listOf("../src/main/resources", "src/main/resources"))
        output.setResourcesDir(java.destinationDirectory.get().asFile)
    }
    test {
        java.setSrcDirs(listOf("../src/test/java"))
    }
}

tasks {
    withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
        compilerOptions {
            listOf(
                file("../src/main/java"),
                file("../src/forge/java"),
                file("../src/compat/legacy/java"),
                file("../src/compat/spreading/java"),
                file("../src/compat/26.3/java")
            ).forEach { root ->
                freeCompilerArgs.add("-Xjava-source-roots=${root.absolutePath}")
            }
        }
    }

    withType<Jar> {
        manifest.attributes("MixinConfigs" to "groundrules.mixins.json")
        from("../LICENSE") { rename { "$it-groundrules" } }
        if (name == "jar") {
            from(embeddedKotlin.map { zipTree(it) }) { exclude("META-INF/**") }
        }
    }

    test {
        useJUnitPlatform()
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds the Forge mod jar and copies it to the root build/libs directory."
        dependsOn("build")
        from(project.tasks.named<Jar>("jar").flatMap { it.archiveFile }, project.tasks.named<Jar>("sourcesJar").flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.dir("libs/0.1.0"))
    }
}
