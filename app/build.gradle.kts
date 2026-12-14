import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// مفتاح التوقيع الشخصي يُقرأ من ملف خارج المستودع؛ إن غاب فالمشروع يُبنى بلا توقيع.
val keystoreProps: Properties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "com.fahad.photojournal"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.fahad.photojournal"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2"

        // نسخة الهاتف فقط: مكتبات MapLibre الأصلية تُضاعف الحجم، ولا حاجة لمعماريات المحاكي
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    signingConfigs {
        if (keystoreProps.getProperty("storeFile") != null) {
            create("personal") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // تقليل الحجم وإزالة الرموز غير المستخدمة — مع قواعد الاحتفاظ في proguard-rules.pro
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("personal")
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = false
    }

    // اسم الملف الناتج: photojournal-<الإصدار>.apk (و -debug لنسخة التطوير)
    applicationVariants.all {
        outputs.all {
            val out = this as com.android.build.gradle.internal.api.BaseVariantOutputImpl
            val suffix = if (buildType.name == "release") "" else "-${buildType.name}"
            out.outputFileName = "photojournal-${versionName}$suffix.apk"
        }
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

// مخطط Room المرجعي: يُحفظ في المستودع لتُقارن به الترقيات
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.coil.compose)
    implementation(libs.androidx.exifinterface)

    // الإعدادات والتذكير والقفل
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.fragment)

    // الخريطة (بلا مفتاح API) + تحديد الموقع
    implementation(libs.maplibre)
    implementation(libs.maplibre.annotation)
    implementation(libs.play.services.location)

    // اختبارات الوحدة: الحسابات والتطبيع خالصة بلا أندرويد، فتعمل على JVM
    testImplementation(libs.junit)
}
