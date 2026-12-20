plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "cl.anteverto.app"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "cl.anteverto.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // Mide qué parte del código recorren las pruebas unitarias (JaCoCo)
            enableUnitTestCoverage = true
            // El backend en tu PC: el emulador ve "localhost" del PC como 10.0.2.2
            buildConfigField("String", "URL_BACKEND", "\"http://127.0.0.1:8080/\"")
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
            // Versión final: SOLO https (se cambia cuando el servidor esté publicado)
            buildConfigField("String", "URL_BACKEND", "\"https://api.anteverto.cl/\"")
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
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.androidx.core.splashscreen)
}

// Seguridad: las herramientas de compilación (Lint, KSP, etc.) traen versiones con
// vulnerabilidades conocidas. Se fuerza la versión corregida en TODO el módulo.
//  - Bouncy Castle < 1.85: GHSA-9pwp-9qqc-pr26 (crítica) y GHSA-qp49-qgx5-5m26 (alta)
//  - Guava < 33.7.2: GHSA-xxph-c9ww-hj94 (alta)
// Cuando AGP traiga estas versiones por sí solo, este bloque se puede borrar.
configurations.configureEach {
    resolutionStrategy.eachDependency {
        when {
            requested.group == "org.bouncycastle" && requested.name == "bcprov-jdk18on" -> {
                useVersion("1.85.2")
                because("GHSA-9pwp-9qqc-pr26 y GHSA-qp49-qgx5-5m26")
            }
            requested.group == "org.bouncycastle" &&
                (requested.name == "bcpkix-jdk18on" || requested.name == "bcutil-jdk18on") -> {
                useVersion("1.85")
                because("GHSA-9pwp-9qqc-pr26 y GHSA-qp49-qgx5-5m26")
            }
            requested.group == "com.google.guava" && requested.name == "guava" -> {
                // Respeta la variante: la de Android para Android, la normal para el resto
                val variante = if (requested.version?.endsWith("-android") == true) "android" else "jre"
                useVersion("33.7.2-$variante")
                because("GHSA-xxph-c9ww-hj94")
            }
        }
    }
}
