plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

kotlin { jvmToolchain(21) }

application { mainClass.set("dev.stoa.eval.EvalKt") }

dependencies {
    implementation(project(":core:rag"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.litertlm.jvm)
    testImplementation(libs.kotlin.test)
}

tasks.named<JavaExec>("run") {
    workingDir = rootDir
    // ./gradlew :tools:eval:run -Preal=/path/to/model.litertlm
    providers.gradleProperty("real").orNull?.let { args("--real", it) }
    // litertlm-jvm 0.20.0 is compiled for Java 25 (class file 69), so the real model needs a newer JVM than the
    // build's 21. Gradle matches the major version exactly: -PrealJdk=<installed major>, default 25.
    if (providers.gradleProperty("real").isPresent) {
        val major = providers.gradleProperty("realJdk").getOrElse("25").toInt()
        javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(major)) })
    }
}
