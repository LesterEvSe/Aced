import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Plain Kotlin, no Android code, so that it can be tested on the computer.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    // The details of a task and the sections of a theory page are JSON objects.
    api(libs.kotlinx.serialization.json)

    testImplementation(libs.kotlin.test.junit)
}

// BankTest reads the real files, so a change in bank/ must run the tests again.
tasks.test {
    val bank = rootProject.layout.projectDirectory.dir("bank")

    inputs.dir(bank).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("bank", bank.asFile.path)
}
