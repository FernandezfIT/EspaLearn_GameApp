// Función: construir el cliente Compose/MVVM con red y contenido Room en F2.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.espalearn"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.espalearn"
        minSdk = 33
        targetSdk = 37
        versionCode = 2
        versionName = "1.1-demo-entrega"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Transporte: release no apunta a un servidor de demo sin configurar explícitamente.
        buildConfigField("String", "API_BASE_URL", "\"https://example.invalid/\"")
        buildConfigField("boolean", "DEMO_LOCAL", "false")
        // Room: entidades/DAO Java permiten procesamiento estándar sin introducir KSP.
        javaCompileOptions {
            annotationProcessorOptions {
                arguments += mapOf("room.schemaLocation" to "$projectDir/schemas")
            }
        }
    }

    // Demo controlada: HTTP sólo para el alias del PC en el emulador, nunca cleartext global.
    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8080/\"")
            // Sólo -Pcobertura=true: nunca instrumentar/reinstalar la demo por medir pruebas.
            enableUnitTestCoverage = providers.gradleProperty("cobertura").map { it.toBooleanStrict() }.getOrElse(false)
            enableAndroidTestCoverage = providers.gradleProperty("cobertura").map { it.toBooleanStrict() }.getOrElse(false)
        }
        // Verificación LAN con la firma debug existente: NO es la release académica final.
        create("demoLocal") {
            initWith(getByName("debug"))
            matchingFallbacks += listOf("debug")
            buildConfigField("boolean", "DEMO_LOCAL", "true")
            buildConfigField("String", "API_BASE_URL", "\"http://espalearn.test:8081/\"")
            versionNameSuffix = "-demo-local"
            enableUnitTestCoverage = false
            enableAndroidTestCoverage = false
        }
        release {
            optimization {
                enable = false
            }
        }
        // Artefacto de entrega LAN: hereda release, sin firma de depuración/testOnly.
        // Firma de release queda pendiente de acuerdo humano sobre keystore/custodia.
        create("demoEntrega") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            buildConfigField("boolean", "DEMO_LOCAL", "true")
            buildConfigField("String", "API_BASE_URL", "\"http://espalearn.test:8081/\"")
            signingConfig = null
            enableUnitTestCoverage = false
            enableAndroidTestCoverage = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // Compatible con el daemon Java25 existente; sin migrar AGP/Kotlin/Gradle.
    testCoverage { jacocoVersion = "0.8.14" }
}

// Dependencias: ViewModels no conocen Retrofit ni el DAO; se inyectan mediante repositorios.
dependencies {
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.navigation.compose)
}

// AGP9.3 no tiene la agregación experimental de AGP9.5. Unión JaCoCo explícita,
// sin promediar porcentajes ni seleccionar sólo clases ejecutadas. No es dependencia del APK.
val coberturaCli by configurations.creating
dependencies {
    add(coberturaCli.name, "org.jacoco:org.jacoco.cli:0.8.14:nodeps")
}
if (providers.gradleProperty("cobertura").map { it.toBooleanStrict() }.getOrElse(false)) {
    tasks.register<JavaExec>("informeCoberturaCombinada") {
        group = "verification"
        description = "Une unitarias e instrumentadas5556 del MISMO bytecode; no conecta a dispositivos."
        dependsOn("createDebugUnitTestCoverageReport")
        classpath = coberturaCli
        mainClass.set("org.jacoco.cli.internal.Main")
        val unitarias = layout.buildDirectory.file("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec").get().asFile
        val instrumentadas = layout.buildDirectory.file("outputs/code_coverage/manual5556/coverage.ec").get().asFile
        val kotlin = layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes").get().asFile
        val java = layout.buildDirectory.dir("intermediates/javac/debug/compileDebugJavaWithJavac/classes").get().asFile
        val informe = layout.buildDirectory.dir("reports/coverage/combinada").get().asFile
        inputs.files(unitarias, instrumentadas)
        inputs.dir(kotlin)
        inputs.dir(java)
        outputs.dir(informe)
        // Siempre conservar diagnóstico de IDs incompatibles, no aceptar un informe antiguo.
        outputs.upToDateWhen { false }
        args("report", unitarias.absolutePath, instrumentadas.absolutePath,
            "--classfiles", kotlin.absolutePath, "--classfiles", java.absolutePath,
            "--sourcefiles", file("src/main/java").absolutePath,
            "--xml", informe.resolve("report.xml").absolutePath,
            "--html", informe.resolve("html").absolutePath,
            "--name", "EspaLearn debug JVM+5556")
    }
}