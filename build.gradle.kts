// Top-level build file where you can add configuration options common to all sub-projects/modules.

// Seguridad: AGP trae librerías con vulnerabilidades conocidas (ver Security →
// Dependabot alerts). Se pide la primera versión corregida de cada una; si algo
// pide una más nueva, Gradle usa la más nueva.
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
            classpath("org.bitbucket.b_c:jose4j:0.9.6") {
                because("GHSA-3677-xxcr-wjqv")
            }
            classpath("org.jdom:jdom2:2.0.6.1") {
                because("GHSA-2363-cqg2-863c")
            }
            classpath("org.apache.commons:commons-lang3:3.18.0") {
                because("GHSA-j288-q9x7-2f5v")
            }
            classpath("org.apache.httpcomponents:httpclient:4.5.14") {
                because("XSS en HttpClient < 4.5.13")
            }
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
