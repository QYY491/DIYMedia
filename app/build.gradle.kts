import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
}

// 签名材料不入库：在项目根目录放 keystore.properties（已被 .gitignore 忽略）
//   storeFile=../MediaDIY/keystore/diy.jks
//   storePassword=...
//   keyAlias=diy
//   keyPassword=...
// 没有该文件时 release 退回 debug 签名，功能一致，只是签名证书不同（会与已安装版本冲突，需先卸载）。
val keystoreProps = Properties().also { props ->
    val file = rootProject.file("keystore.properties")
    if (file.exists()) FileInputStream(file).use { props.load(it) }
}

fun signingValue(key: String): String? = keystoreProps.getProperty(key) ?: System.getenv(key)

val releaseKeystore = signingValue("storeFile")?.let { rootProject.file(it) }
val hasReleaseKeystore = releaseKeystore != null && releaseKeystore.exists()

android {
    namespace = "q.diy.media"
    compileSdk = 35

    defaultConfig {
        applicationId = "q.diy.media"
        minSdk = 33
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = signingValue("storePassword")
                keyAlias = signingValue("keyAlias")
                keyPassword = signingValue("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                logger.warn("keystore.properties 缺失或 storeFile 不存在，release 使用 debug 签名")
                signingConfigs.getByName("debug")
            }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets.getByName("main").resources.srcDir("src/main/resources")
}

dependencies {
    // libxposed API 102 (classes.jar extracted from io.github.libxposed:api:102.0.0 AAR)
    compileOnly(files("libs/libxposed-api-102.jar"))
    // LSPosed remote preference service client: lets the module app push settings to the live
    // remote-preferences store that SystemUI reads.
    implementation(files(
        "libs/libxposed-service-102.jar",
        "libs/libxposed-service-interface-102.jar"
    ))
}
