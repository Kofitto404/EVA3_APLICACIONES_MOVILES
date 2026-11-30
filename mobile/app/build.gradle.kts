import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    jacoco
}

android {
    namespace = "com.example.panalsuite"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.panalsuite"
        minSdk = 25
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = file("../keystore/panalsuite-academico.jks")
            storePassword = "panalsuite2026"
            keyAlias = "panalsuite"
            keyPassword = "panalsuite2026"
            enableV1Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        debug {
            // Genera el reporte de cobertura de los tests unitarios (JaCoCo integrado en AGP)
            enableUnitTestCoverage = true
        }
        release {
            signingConfig = signingConfigs.getByName("release")

            optimization {
                enable = false
            }
        }
    }

    buildTypes {
        debug {
            // Genera el reporte de cobertura de los tests unitarios (JaCoCo integrado en AGP)
            enableUnitTestCoverage = true
        }
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    // org.json real para los tests de Persistence (el android.jar de los tests JVM solo trae stubs)
    testImplementation("org.json:json:20240303")
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation("io.coil-kt:coil-compose:2.6.0")
    implementation("io.coil-kt:coil-gif:2.6.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // Red: Retrofit + Gson para los microservicios y la API externa
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.coroutines.android)
}

// ---------------------------------------------------------------------------
// Cobertura de la logica (IE 3.2.1): ViewModel, repositorios, red (mappers/ApiResult) y permisos.
// Quedan fuera lo que no es logica testeable en JVM: pantallas Compose, navegacion, tema, Activity,
// DTOs y modelos que son solo datos (data class).
//   ./gradlew jacocoLogicReport   -> build/reports/jacoco/jacocoLogicReport/html/index.html
//   ./gradlew jacocoLogicVerify   -> falla si la cobertura de la logica es menor a 80%
// ---------------------------------------------------------------------------


val coverageExcludes = listOf(
    "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
    "**/ui/**", "**/navigation/**", "**/MainActivity*",
    "**/remote/dto/**",
    "**/model/Team*", "**/model/Ticket.*", "**/model/User.*", "**/model/Location.*",
    "**/model/Commentary*", "**/model/DevelopmentHistory*", "**/model/Evidences*", "**/model/DashboardStats*",
    "**/model/OperatorLoad*"
)

// Segun la version de AGP las clases de Kotlin quedan en una de estas dos carpetas; la que no existe se ignora
val logicClassDirs = files(
    fileTree(layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")) {
        exclude(coverageExcludes)
    },
    fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) { exclude(coverageExcludes) }
)
val unitTestExec = layout.buildDirectory.file("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")

tasks.register<JacocoReport>("jacocoLogicReport") {
    group = "verification"
    description = "Reporte de cobertura de la logica (sin UI, DTOs ni modelos de solo datos)"
    dependsOn("testDebugUnitTest")
    executionData.setFrom(unitTestExec)
    classDirectories.setFrom(logicClassDirs)
    sourceDirectories.setFrom(files("src/main/java"))
    reports {
        html.required.set(true)
        xml.required.set(true)
        csv.required.set(false)
    }
}

tasks.register<JacocoCoverageVerification>("jacocoLogicVerify") {
    group = "verification"
    description = "Falla si la cobertura de la logica es menor a 80%"
    dependsOn("testDebugUnitTest")
    executionData.setFrom(unitTestExec)
    classDirectories.setFrom(logicClassDirs)
    sourceDirectories.setFrom(files("src/main/java"))
    violationRules {
        rule {
            limit {
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}