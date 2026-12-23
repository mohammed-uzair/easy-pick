plugins { id("easypick.jvm.library") }

dependencies {
    api(project(":core:model"))
    implementation(libs.javax.inject)
}
