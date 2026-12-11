plugins {
    id("com.android.library")
}

android {
    namespace = "io.github.rosemoe.sora.langs.textmate"
    compileSdk = 37

    defaultConfig {
        minSdk = 23
        consumerProguardFiles("consumer-rules.pro")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    compileOnly(project(":editor"))
    compileOnly("io.github.rosemoe:oniguruma-native:0.24.4")
    implementation("androidx.annotation:annotation:1.11.0")
    implementation("androidx.collection:collection:1.7.0")
    implementation("com.google.code.gson:gson:2.15.0")
    implementation("org.jruby.jcodings:jcodings:1.0.67")
    implementation("org.jruby.joni:joni:2.2.12")
    implementation("org.snakeyaml:snakeyaml-engine:3.2")
    implementation("org.eclipse.jdt:org.eclipse.jdt.annotation:2.4.100")
}
