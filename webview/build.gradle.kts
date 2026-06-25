@file:Suppress("UNUSED_VARIABLE", "OPT_IN_USAGE")

import org.jetbrains.dokka.gradle.DokkaTask
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig
import java.net.URI

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.multiplatorm)
    alias(libs.plugins.dokka)
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.kotlin.serialization)
    id("signing")
}

val signingKey = findProperty("signing.key") as String?
val signingPassword = findProperty("signing.password") as String?
val signingKeyFile = rootProject.file("key.gpg")
val signingKeyFromFile = if (signingKey.isNullOrBlank() && signingKeyFile.exists()) signingKeyFile.readText() else null
val resolvedSigningKey = signingKey?.takeIf { it.isNotBlank() } ?: signingKeyFromFile
val hasSigningCredentials = signingKey != null && signingPassword != null

kotlin {
//    explicitApi = ExplicitApiMode.Strict
    applyDefaultHierarchyTemplate()

    androidTarget {
        publishLibraryVariants("release")
    }

    jvm("desktop")

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "webview"
            isStatic = true
        }
        iosTarget.setUpiOSObserver()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            val rootDirPath = project.rootDir.path
            val projectDirPath = project.projectDir.path
            commonWebpackConfig {
                devServer =
                    (devServer ?: KotlinWebpackConfig.DevServer())
                        .apply {
                            static =
                                (static ?: mutableListOf())
                                    .apply {
                                        add(rootDirPath)
                                        add(projectDirPath)
                                    }
                        }
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.components.resources)
            implementation(libs.kermit)
            implementation(libs.kotlin.coroutines.core)
            implementation(libs.kotlin.serialization.json)
        }

        androidMain.dependencies {
            api(libs.android.activity.compose)
            api(libs.android.webkit)
            implementation(libs.kotlin.coroutines.android)
        }

        iosMain.dependencies { }

        val desktopMain by getting
        desktopMain.dependencies {
            implementation(compose.desktop.common)
            api(libs.kcef)
            implementation(libs.kotlin.coroutines.swing)
        }
    }
}

android {
    compileSdk = (findProperty("android.compileSdk") as String).toInt()
    namespace = "com.multiplatform.webview"

    defaultConfig {
        minSdk = (findProperty("android.minSdk") as String).toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        jvmToolchain(17)
    }
}

fun org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget.setUpiOSObserver() {
    val path = projectDir.resolve("src/nativeInterop/cinterop/observer")

    binaries.all {
        linkerOpts("-F $path")
        linkerOpts("-ObjC")
    }

    compilations.getByName("main") {
        cinterops.create("observer") {
            compilerOpts("-F $path")
        }
    }
}

tasks.register("printSigningProps") {
    doLast {
        println("signing.keyId: ${findProperty("signing.keyId")}")
        println("signing.password is present: ${findProperty("signing.password") != null}")
        println("signing.key is present: ${findProperty("signing.key") != null}")
    }
}

mavenPublishing {
    publishToMavenCentral(automaticRelease = false)
    signAllPublications()

    pom {
        name.set("Compose WebView Multiplatform")
        description.set("WebView for JetBrains Compose Multiplatform")
        inceptionYear.set("2023")
        url.set("https://github.com/cyborch/compose-webview-multiplatform")
        licenses {
            license {
                name.set("The Apache Software License, Version 2.0")
                url.set("http://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("cyborch")
                name.set("Anders Borch")
                url.set("https://github.com/cyborch/")
            }
        }
        scm {
            url.set("https://github.com/cyborch/compose-webview-multiplatform")
            connection.set("scm:git:git://github.com/cyborch/compose-webview-multiplatform.git")
            developerConnection.set("scm:git:ssh://git@github.com/cyborch/compose-webview-multiplatform.git")
        }
    }
}

signing {
    isRequired = !resolvedSigningKey.isNullOrBlank() && !signingPassword.isNullOrBlank()
    if (!resolvedSigningKey.isNullOrBlank() && !signingPassword.isNullOrBlank()) {
        useInMemoryPgpKeys(resolvedSigningKey, signingPassword)
    }
}

tasks.withType<DokkaTask>().configureEach {
    offlineMode.set(true) // 是否离线模式
    // 新版配置方式
    dokkaSourceSets {
        configureEach {
            // 添加外部文档链接
            externalDocumentationLink {
                url.set(URI.create("https://developer.android.com/reference/kotlin/").toURL())
                // 指向本地 package-list 文件
                packageListUrl.set(URI.create("file://$projectDir/docs/android-kotlin-package-list").toURL())
            }
        }
    }
}
