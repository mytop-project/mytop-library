// Retro systems: the platform and BIOS databases' formats, the BIOS check, the system-folder walk, the emulator
// choice rules and the gamelist.xml reader (mytop-project/tracker#1002, Design B step B1). Common Kotlin for every
// program: the JVM (Android programs compile commonMain and jvmMain as sources, as they do :systems) and
// Kotlin/Native for the desktop programs (linuxX64, linuxArm64, mingwX64). No JVM is needed off Android.
plugins {
    kotlin("multiplatform")
}

kotlin {
    jvm {
        compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
    linuxX64()
    linuxArm64()
    mingwX64()

    sourceSets {
        commonMain.dependencies {
            // The databases are JSON; the library only (no serialization plugin, no generated code), so a program that
            // compiles these sources needs nothing but kotlinx-serialization-json.
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
