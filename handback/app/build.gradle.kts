import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * Copies the prebuilt Three.js overview (web3d/dist, built by `tools/run.sh web3d`) into generated assets.
 * Only the three allow-listed files are copied; anything else in dist is ignored.
 */
abstract class SyncWeb3d : DefaultTask() {
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val dist: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val out: DirectoryProperty

    @get:Input
    abstract val required: Property<Boolean>

    @TaskAction
    fun sync() {
        val target = out.get().asFile.resolve("web3d")
        target.deleteRecursively()
        target.mkdirs()
        val names = listOf("index.html", "overview.js", "overview.css")
        val files = dist.files.associateBy { it.name }
        val missing = names.filter { files[it]?.isFile != true }
        if (missing.isNotEmpty()) {
            if (required.get()) throw GradleException("web3d bundle missing $missing — run tools/run.sh web3d")
            logger.warn("web3d bundle missing $missing; the app will use the native overview only")
            return
        }
        names.forEach { files.getValue(it).copyTo(target.resolve(it), overwrite = true) }
    }
}

val web3dDir = rootProject.layout.projectDirectory.dir("web3d/dist")
val syncWeb3d = tasks.register<SyncWeb3d>("syncWeb3d") {
    dist.from(web3dDir.file("index.html"), web3dDir.file("overview.js"), web3dDir.file("overview.css"))
    required.set(providers.gradleProperty("handback.requireWeb3d").map { it.toBoolean() }.orElse(false))
}

android {
    namespace = "dev.tmp.handback"
    compileSdk = 36

    defaultConfig {
        // Temporary development namespace until a verified publisher namespace exists (see release/status.md).
        applicationId = providers.gradleProperty("handback.applicationId").get()
        minSdk = 26
        targetSdk = 36
        versionCode = providers.gradleProperty("handback.versionCode").map { it.toInt() }.getOrElse(1)
        versionName = providers.gradleProperty("handback.versionName").getOrElse("1.0.0")
        vectorDrawables { useSupportLibrary = false }
    }

    androidResources {
        generateLocaleConfig = true
        // The detector model is memory-mapped straight from the APK.
        noCompress += "tflite"
    }

    buildTypes {
        debug {
            // en-XA (long, accented) and ar-XB (mirrored) for layout testing only; never in release or Play.
            isPseudoLocalesEnabled = true
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // No signing config on purpose: release bundles are emitted unsigned until a verified upload
            // identity is provided through approved secret storage.
            signingConfig = null
        }
        create("qa") {
            initWith(getByName("release"))
            // Separately labeled QA build, signed with the local Android debug test key. Not for distribution.
            applicationIdSuffix = ".qa"
            versionNameSuffix = "-qa-test-signed"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    bundle {
        language { enableSplit = false }
        density { enableSplit = true }
        abi { enableSplit = true }
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += listOf("META-INF/*.kotlin_module", "META-INF/AL2.0", "META-INF/LGPL2.1", "DebugProbesKt.bin", "kotlin-tooling-metadata.json")
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        warningsAsErrors = false
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "ObsoleteLintCustomCheck")
        htmlReport = true
        xmlReport = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = "4g"
                it.systemProperty("robolectric.graphicsMode", "NATIVE")
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                it.systemProperty("handback.captureTablet", providers.gradleProperty("handback.captureTablet").getOrElse("true"))
                it.systemProperty("handback.capturePromo", providers.gradleProperty("handback.capturePromo").getOrElse("false"))
                it.systemProperty("handback.a11yOut", rootProject.layout.projectDirectory.dir("evidence/a11y").asFile.absolutePath)
                it.systemProperty("handback.captureOut", rootProject.layout.projectDirectory.dir("evidence/raw").asFile.absolutePath)
                it.systemProperty("handback.locales", providers.gradleProperty("handback.captureLocales").getOrElse(""))
                it.systemProperty("handback.reportOut", layout.buildDirectory.dir("reports/handback").get().asFile.absolutePath)
            }
        }
    }
}

// Store screenshots only run when asked for: -Phandback.captureLocales=en-US,de-DE (or "all").
tasks.withType<Test>().configureEach {
    if (!providers.gradleProperty("handback.captureLocales").isPresent) filter.excludeTestsMatching("*StoreCaptureTest")
    // Accessibility captures + ATF checks (200% font, dark, pseudolocales): -Phandback.captureA11y=true
    if (!providers.gradleProperty("handback.captureA11y").isPresent) filter.excludeTestsMatching("*A11yCaptureTest")
}

/** Pinned bundletool (resolved from Google Maven like any dependency). Usage: ./gradlew :app:bundletool -Pargs="validate --bundle=..." */
val bundletoolClasspath: Configuration by configurations.creating { isCanBeConsumed = false }
tasks.register<JavaExec>("bundletool") {
    classpath = bundletoolClasspath
    mainClass.set("com.android.tools.build.bundletool.BundleToolMain")
    args = providers.gradleProperty("args").getOrElse("version").split(" ").filter { it.isNotBlank() }
    workingDir = rootProject.projectDir
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(syncWeb3d, SyncWeb3d::out)
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    bundletoolClasspath(libs.bundletool)
    implementation(project(":domain"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.exifinterface)
    implementation(libs.litert)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
