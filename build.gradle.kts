// Top-level build file where you can add configuration options common to all sub-projects/modules.

// Seguridad: AGP trae Bouncy Castle 1.80.2, que tiene vulnerabilidades conocidas
// (GHSA-9pwp-9qqc-pr26 crítica y GHSA-qp49-qgx5-5m26 alta), y Guava antiguo
// (GHSA-xxph-c9ww-hj94 alta). Se fuerzan las versiones corregidas.
// Solo afecta a las herramientas de compilación; no va dentro de la app.
// Cuando AGP traiga esas versiones por sí solo, este bloque se puede borrar.
buildscript {
    dependencies {
        constraints {
            classpath("org.bouncycastle:bcprov-jdk18on:1.85.2") {
                because("GHSA-9pwp-9qqc-pr26 y GHSA-qp49-qgx5-5m26")
            }
            classpath("org.bouncycastle:bcpkix-jdk18on:1.85")
            classpath("org.bouncycastle:bcutil-jdk18on:1.85")
            classpath("com.google.guava:guava:33.7.2-jre") {
                because("GHSA-xxph-c9ww-hj94")
            }
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
