import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        FileInputStream(keystorePropertiesFile).use { load(it) }
    }
}

android {
    namespace = "com.example.bulksms"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.bulksms"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "1.2"
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

// AGP 9.3.1 со встроенным Kotlin компилирует тесты в built_in_kotlinc, но не
// добавляет этот каталог в classpath задачи testDebugUnitTest. Добавляем вручную.
// Кроме того, JVM на русской Windows читает @argfile с classpath в Cp1251,
// а Gradle пишет его в UTF-8, поэтому пути с кириллицей зеркалируются
// во временный ASCII-каталог.
tasks.withType<Test>().configureEach {
    if (name == "testDebugUnitTest") {
        doFirst {
            val kotlinTestClasses = layout.buildDirectory.dir(
                "intermediates/built_in_kotlinc/debugUnitTest/compileDebugUnitTestKotlin/classes"
            ).get().asFile
            testClassesDirs = testClassesDirs + files(kotlinTestClasses)
            classpath = classpath + files(kotlinTestClasses)

            val asciiRoot = File(System.getProperty("java.io.tmpdir"), "bulksms-unit-test-classpath")
            asciiRoot.deleteRecursively()
            asciiRoot.mkdirs()
            var counter = 0
            val toAsciiPath: (File) -> File = { source ->
                if (!source.exists() || source.path.all { it.code < 128 }) {
                    source
                } else {
                    val target = File(asciiRoot, "entry-${counter++}")
                    if (source.isDirectory) {
                        source.copyRecursively(target, overwrite = true)
                    } else {
                        target.parentFile?.mkdirs()
                        source.copyTo(target, overwrite = true)
                    }
                    target
                }
            }
            testClassesDirs = files(testClassesDirs.files.map(toAsciiPath))
            classpath = files(classpath.files.map(toAsciiPath))
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.02.01")
    implementation(composeBom)

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")

    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.core:core-ktx:1.16.0")

    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-savedstate:2.11.0")

    implementation("androidx.navigation:navigation-compose:2.9.8")

    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")
    implementation("net.zetetic:sqlcipher-android:4.20.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    testImplementation("junit:junit:4.13.2")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
