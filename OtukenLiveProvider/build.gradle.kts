dependencies {
    implementation("com.google.android.material:material:1.12.0")
}

version = 1

cloudstream {
    description = "Otuken Canli TV Saglayicisi"
    authors = listOf("Otuken")
    status = 1
    tvTypes = listOf("Live")
    requiresResources = false
    language = "tr"
}

android {
    buildFeatures {
        buildConfig = true
    }
}
