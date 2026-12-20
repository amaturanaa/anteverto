// Top-level build file where you can add configuration options common to all sub-projects/modules.

// Seguridad: AGP trae Bouncy Castle 1.80.2, que tiene vulnerabilidades conocidas
// (GHSA-9pwp-9qqc-pr26 crítica y GHSA-qp49-qgx5-5m26 alta). Se fuerza la versión corregida.
// Solo afecta a las herramientas de compilación; no va dentro de la app.
// Cuando AGP traiga 1.85 o superior por sí solo, este bloque se puede borrar.
buildscript {
    dependencies {
        constraints {
            classpath("org.bouncycastle:bcprov-jdk18on:1.85.2") {
                because("GHSA-9pwp-9qqc-pr26 y GHSA-qp49-qgx5-5m26")
            }
            classpath("org.bouncycastle:bcpkix-jdk18on:1.85")
            classpath("org.bouncycastle:bcutil-jdk18on:1.85")
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
