plugins {
    id("easypick.android.library")
    id("easypick.hilt")
}
android { namespace = "com.mohammeduzair.easypick.core.network.fake" }
dependencies { implementation(project(":core:network")) }
