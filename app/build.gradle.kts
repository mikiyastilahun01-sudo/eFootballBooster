    defaultConfig {
        // የነበሩህን applicationId / minSdk / targetSdk አትንካ
        versionCode = 2
        versionName = "1.1.0"
    }

    val ksFile = file("release.jks")
    val ksPass = System.getenv("KEYSTORE_PASSWORD")
    val ksAlias = System.getenv("KEY_ALIAS")
    val kPass = System.getenv("KEY_PASSWORD")
    val hasKeystore = ksFile.exists() &&
        !ksPass.isNullOrBlank() &&
        !ksAlias.isNullOrBlank() &&
        !kPass.isNullOrBlank()

    signingConfigs {
        create("release") {
            if (hasKeystore) {
                storeFile = ksFile
                storePassword = ksPass
                keyAlias = ksAlias
                keyPassword = kPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
