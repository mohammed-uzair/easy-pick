plugins {
    id("easypick.jvm.library")
    id("easypick.hilt")
}

dependencies {
    api(project(":core:model"))
    api(libs.javax.inject)
}
