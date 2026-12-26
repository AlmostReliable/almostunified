val minecraftVersion: String by project
val junitVersion: String by project
val neoforgeVersion: String by project
val neoforgeRecipeViewer: String by project
val enableRuntimeRecipeViewer: String by project
val jeiVersion: String by project
val mezzConfigVersion: String by project
val reiVersion: String by project
val emiVersion: String by project
val emiMcVersion: String by project

val common by configurations
val shadowCommon by configurations

plugins {
    id("com.gradleup.shadow")
}

architectury {
    platformSetupLoomIde()
    neoForge()
}

loom {
    // load the test mod for test run configs exclusively
    runs {
        named("test_client") {
            mods {
                create("main") {
                    sourceSet(sourceSets.main.get())
                    sourceSet(project(":Common").sourceSets.main.get())
                }
                create("testmod") {
                    sourceSet(sourceSets.test.get())
                    sourceSet(project(":Common").sourceSets.test.get())
                }
            }
        }
        named("gametest") {
            mods {
                create("main") {
                    sourceSet(sourceSets.main.get())
                    sourceSet(project(":Common").sourceSets.main.get())
                }
                create("testmod") {
                    sourceSet(sourceSets.test.get())
                    sourceSet(project(":Common").sourceSets.test.get())
                }
            }
        }
    }
}

dependencies {
    // loader
    neoForge("net.neoforged:neoforge:${neoforgeVersion}")

    // common module
    common(project(":Common", "namedElements")) { isTransitive = false }
    shadowCommon(project(":Common", "transformProductionNeoForge")) { isTransitive = false }
    testImplementation(project(":Common", "namedElements"))

    // compile time
    modCompileOnly("mezz.jei:jei-$minecraftVersion-neoforge-api:$jeiVersion") { // required for common jei plugin
        isTransitive = false // prevents breaking the forge runtime
    }
    // TODO go back to API when solved: https://github.com/architectury/architectury-loom/issues/204
    modCompileOnly("me.shedaniel:RoughlyEnoughItems-neoforge:$reiVersion") // required for common rei plugin
    // TODO: Change back to minecraftVersion when EMI 1.21.11 releases
    modCompileOnly("dev.emi:emi-neoforge:$emiVersion+$emiMcVersion:api") // required for common emi plugin

    // runtime
    forgeRuntimeLibrary("org.junit.jupiter:junit-jupiter-api:$junitVersion")
    if (enableRuntimeRecipeViewer == "true") {
        when (neoforgeRecipeViewer) {
            "jei" -> {
                modLocalRuntime("mezz.jei:jei-$minecraftVersion-neoforge:$jeiVersion") { isTransitive = false }
                modLocalRuntime("net.mezzdev.config:mezz_config-$minecraftVersion-neoforge:$mezzConfigVersion") { isTransitive = false }
            }
            "rei" -> modLocalRuntime("me.shedaniel:RoughlyEnoughItems-neoforge:$reiVersion")
            // TODO: Change back to minecraftVersion when EMI 1.21.11 releases
            "emi" -> modLocalRuntime("dev.emi:emi-neoforge:$emiVersion+$emiMcVersion")
            else -> throw GradleException("Invalid forgeRecipeViewer value: $neoforgeRecipeViewer")
        }
    }
}
