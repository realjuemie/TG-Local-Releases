plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.testing.Test

val githubRepository = providers.gradleProperty("TG_LOCAL_GITHUB_REPOSITORY")
    .orElse("")
    .get()
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")

fun config(name: String, fallback: String = "") = providers.gradleProperty(name)
    .orElse(providers.environmentVariable(name)).orElse(fallback).get()
fun quoted(name: String) = "\"" + config(name).replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.tgdownloader.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.tgdownloader.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 227
        versionName = "2.2.2"
        buildConfigField("long", "AUTHORIZED_GROUP_CHAT_ID", (config("TG_GROUP_ID").toLongOrNull() ?: 0L).toString() + "L")
        buildConfigField("String", "AUTHORIZED_GROUP_INVITE_LINK", quoted("TG_GROUP_INVITE"))
        buildConfigField("int", "TELEGRAM_API_ID", (config("TG_API_ID").toIntOrNull() ?: 0).toString())
        buildConfigField("String", "TELEGRAM_API_HASH", quoted("TG_API_HASH"))
        buildConfigField("String", "GITHUB_REPOSITORY", "\"$githubRepository\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            isUniversalApk = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// Gradle's Windows test worker reads its @classpath file using a code path that
// corrupts non-ASCII project paths. Kotlin still compiles the tests correctly,
// but the worker then reports ClassNotFoundException. Stage only the compiled
// test classes under Gradle User Home (an ASCII path on the affected machines)
// and replace that single classpath entry; production classes and dependencies
// remain on the Android plugin's original classpath.
fun configureWindowsSafeUnitTest(variantName: String) {
    val capitalizedVariant = variantName.replaceFirstChar { character -> character.uppercase() }
    val testTaskName = "test${capitalizedVariant}UnitTest"
    val compileTaskName = "compile${capitalizedVariant}UnitTestKotlin"
    val stagedClasspathDir = providers.provider {
        gradle.gradleUserHomeDir.resolve(
            "tg-local/test-classes/${rootProject.name}/${project.name}/$testTaskName",
        )
    }
    val stageTestClasses = tasks.register<Sync>("stage${capitalizedVariant}UnitTestClasses") {
        dependsOn(
            compileTaskName,
            "bundle${capitalizedVariant}ClassesToRuntimeJar",
            "process${capitalizedVariant}JavaRes",
            "process${capitalizedVariant}UnitTestJavaRes",
            "process${capitalizedVariant}Resources",
        )
        from(
            layout.buildDirectory.dir(
                "intermediates/built_in_kotlinc/${variantName}UnitTest/$compileTaskName/classes",
            ),
        ) {
            into("test")
        }
        from(
            layout.buildDirectory.file(
                "intermediates/runtime_app_classes_jar/$variantName/" +
                    "bundle${capitalizedVariant}ClassesToRuntimeJar/classes.jar",
            ),
        ) {
            into("main")
        }
        from(
            layout.buildDirectory.dir(
                "intermediates/java_res/${variantName}UnitTest/" +
                    "process${capitalizedVariant}UnitTestJavaRes/out",
            ),
        ) {
            into("test-resources")
        }
        from(
            layout.buildDirectory.dir(
                "intermediates/java_res/$variantName/process${capitalizedVariant}JavaRes/out",
            ),
        ) {
            into("main-resources")
        }
        from(
            layout.buildDirectory.file(
                "intermediates/compile_and_runtime_r_class_jar/$variantName/" +
                    "process${capitalizedVariant}Resources/R.jar",
            ),
        ) {
            into("resources")
        }
        into(stagedClasspathDir)
    }

    tasks.withType<Test>().configureEach {
        if (name != testTaskName) return@configureEach
        dependsOn(stageTestClasses)
        // AGP assigns the Test classpath after this build script is evaluated.
        // Apply the path substitution immediately before Gradle starts discovery
        // so the plugin cannot overwrite it again.
        doFirst {
            val stagedRoot = stagedClasspathDir.get()
            val externalClasspath = classpath.filter { entry ->
                !entry.toPath().startsWith(rootProject.projectDir.toPath())
            }
            testClassesDirs = files(stagedRoot.resolve("test"))
            classpath = files(
                stagedRoot.resolve("test"),
                stagedRoot.resolve("test-resources"),
                stagedRoot.resolve("main/classes.jar"),
                stagedRoot.resolve("main-resources"),
                stagedRoot.resolve("resources/R.jar"),
            ) + externalClasspath
        }
    }
}

configureWindowsSafeUnitTest("debug")
configureWindowsSafeUnitTest("release")

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.06.00")

    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.fragment:fragment:1.9.1")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-ui:1.11.1")
    implementation("io.github.carguo:gsyvideoplayer-java:13.2.1")
    implementation("io.github.carguo:gsyvideoplayer-exo2:13.2.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    // Optional visual layer selected from Settings. The existing Material UI
    // remains available, while Miuix supplies its theme, motion indication,
    // grouped cards, tabs and preference-style rows.
    implementation("top.yukonga.miuix.kmp:miuix-ui:0.9.3")
    // Kyant's low-level backdrop primitives are used only by the two
    // floating surfaces in the first Liquid Glass pass (Dock + media action).
    // Screens without a real backdrop source keep their existing stable UI.
    implementation("io.github.kyant0:backdrop:2.0.0")
    implementation("io.github.kyant0:shapes:1.2.0")
    implementation("dev.g000sha256:tdl-coroutines-android:14.0.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
}
