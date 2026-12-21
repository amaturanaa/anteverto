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

// Seguridad: las herramientas de compilación (Lint, KSP, AGP) traen librerías con
// vulnerabilidades conocidas (ver Security → Dependabot alerts). Se sube cada una a su
// primera versión corregida. NUNCA se baja una versión: si algo ya pide una más nueva, se respeta.
// No van dentro de la app. Cuando AGP traiga estas versiones por sí solo, se puede borrar.
val versionesCorregidas = mapOf(
    "org.bouncycastle:bcprov-jdk18on" to "1.85.2",       // GHSA-9pwp-9qqc-pr26, GHSA-qp49-qgx5-5m26
    "org.bouncycastle:bcpkix-jdk18on" to "1.85",
    "org.bouncycastle:bcutil-jdk18on" to "1.85",
    "org.bitbucket.b_c:jose4j" to "0.9.6",               // GHSA-3677-xxcr-wjqv
    "org.jdom:jdom2" to "2.0.6.1",                       // GHSA-2363-cqg2-863c (XXE)
    "org.apache.commons:commons-lang3" to "3.18.0",      // GHSA-j288-q9x7-2f5v
    "org.apache.httpcomponents:httpclient" to "4.5.14",  // XSS en HttpClient < 4.5.13
)

/** true si la versión [actual] es menor que [minima] (ej. 1.80.2 < 1.85.2). */
fun esMenor(actual: String?, minima: String): Boolean {
    if (actual.isNullOrBlank()) return false
    val a = actual.split('.', '-').map { it.toIntOrNull() ?: 0 }
    val b = minima.split('.', '-').map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x < y
    }
    return false
}

configurations.configureEach {
    resolutionStrategy.eachDependency {
        val pedida = requested.version
        val segura = versionesCorregidas["${requested.group}:${requested.name}"]
        if (segura != null && esMenor(pedida, segura)) {
            useVersion(segura)
            because("Versión con vulnerabilidad conocida; se usa la primera corregida")
        }
        // Guava: GHSA-xxph-c9ww-hj94. Respeta la variante (-android o -jre).
        if (requested.group == "com.google.guava" && requested.name == "guava" && esMenor(pedida, "33.7.2")) {
            val variante = if (pedida?.endsWith("-android") == true) "android" else "jre"
            useVersion("33.7.2-$variante")
            because("GHSA-xxph-c9ww-hj94")
        }
    }
}
