import com.android.build.api.artifact.SingleArtifact

plugins {
    id("com.android.application") version "9.2.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10"
}
val versao = "1.1.0"
val chave: String? = System.getenv("FOCA_CHAVE")
val sufixo: String = System.getenv("FOCA_SUFIXO").orEmpty()

android {
    namespace = "com.fksoftwares.focaai"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.fksoftwares.focaai"
        minSdk = 29
        targetSdk = 37
        versionCode = versao.split(".").fold(0) { total, parte -> total * 100 + parte.toInt() }
        versionName = versao
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        if (chave != null)
            create("fixa") {
                storeFile = file(chave)
                storeType = "pkcs12"
                storePassword = System.getenv("FOCA_CHAVE_SENHA")
                keyAlias = "focaai"
                keyPassword = System.getenv("FOCA_CHAVE_SENHA")
            }
    }
    buildTypes { release { signingConfig = signingConfigs.findByName("fixa") } }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}
androidComponents {
    onVariants(selector().withBuildType("release")) { variante ->
        tasks.register<Copy>("apkVersionado") {
            from(variante.artifacts.get(SingleArtifact.APK)) { include("*.apk") }
            into(layout.buildDirectory.dir("entrega"))
            rename { "foca_ai_v${versao.replace('.', '_')}$sufixo.apk" }
        }
    }
}
dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation("com.google.code.gson:gson:2.13.1")
    implementation("androidx.room:room-runtime:2.7.2")
    annotationProcessor("androidx.room:room-compiler:2.7.2")
    implementation(platform("androidx.compose:compose-bom:2025.06.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.9.1")
    implementation("androidx.lifecycle:lifecycle-livedata:2.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("com.tngtech.archunit:archunit:1.4.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.06.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

tasks.withType<Test>().configureEach {
    testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}
