import li.gkd.gradle.ValidateStringResourcesTask

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.cmp)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

compose.resources {
    publicResClass = true
    packageOfResClass = "li.gkd.app.resources"
}

val validateStringResources =
    tasks.register<ValidateStringResourcesTask>("validateStringResources") {
        resourceDirectory.set(layout.projectDirectory.dir("src/commonMain/composeResources"))
    }

tasks
    .matching { it.name == "prepareComposeResourcesTaskForCommonMain" }
    .configureEach {
        dependsOn(validateStringResources)
    }

kotlin {
    android {
        namespace = "li.gkd.app"
        androidResources.enable = true
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.cmp.resources)
            api(project(":gkd-db"))
            api(project(":gkd-selector"))
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.atomicfu)
            implementation(libs.expression)
            api(libs.coil.compose)
            api(libs.coil.network)
            api(libs.ktor.client.okhttp)
            api(libs.ktor.client.content.negotiation)
            api(libs.ktor.serialization.kotlinx.json)
            api(libs.reorderable)
            api(libs.kmp.viewmodel)
            api(libs.kmp.lifecycle)
            api(libs.kmp.navigation3)
            api(libs.androidx.navigation3.runtime)
            api(libs.kmp.viewmodel.navigation3)
            api(libs.compose.runtime)
            api(libs.cmp.foundation)
            api(libs.cmp.ui)
            api(libs.cmp.ui.graphics)
            api(libs.cmp.animation)
            api(libs.cmp.material3)
            api(libs.cmp.icons)
            api(libs.morph.compose)
            api(libs.priv.kit.ui)
            api(libs.json5)
            api(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            compileOnly(project(":gkd-hidden-api"))
            api(libs.priv.kit.input)
            api(project(":gkd-aidl"))
            api(libs.androidx.lifecycle.service)
            api(libs.compose.activity)
            api(libs.rikka.shizuku.api)
            api(libs.rikka.shizuku.provider)
            api(libs.lsposed.hiddenapibypass)
            api(libs.google.accompanist.drawablepainter)
            api(libs.androidx.splashscreen)
            api(libs.toaster)
            api(libs.coil.gif)
            api(libs.permissions)
            api(libs.device)
            api(libs.androidx.core.ktx)
            api(libs.compose.animation)
            api(libs.compose.foundation)
            api(libs.compose.material3)
            api(libs.compose.ui)
            api(libs.compose.ui.graphics)
        }
    }
}
