# Interceptor, upload and settings store

## Header interceptor
`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/HeadersInterceptor.kt`
```kotlin
internal class HeadersInterceptor(
    private val appVersion: String,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request =
            chain
                .request()
                .newBuilder()
                .header("X-App-Version", appVersion)
                .header("Accept-Language", Locale.getDefault().toLanguageTag())
        return chain.proceed(request.build())
    }
}
```

## Multipart upload
`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/TicketsApi.kt`
```kotlin
internal interface TicketsApi {
    @Multipart
    @POST("tickets.post.json")
    suspend fun create(
        @Part("ticket") ticket: TicketDto,
        @Part files: List<MultipartBody.Part>,
    ): TicketNumberDto
}
```

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/TicketRemoteDataSource.kt`
```kotlin
private fun TicketFile.toPart(): MultipartBody.Part =
    MultipartBody.Part.createFormData("files", name, bytes.toRequestBody(mimeType.toMediaTypeOrNull()))
```

## Settings store
Typed DataStore with a corruption handler, one instance, one suspend setter per setting.

`core/datastore/src/main/kotlin/com/mohammeduzair/easypick/core/datastore/StoredSettingsSerializer.kt`
```kotlin
internal fun createSettingsStore(
    scope: CoroutineScope,
    produceFile: () -> File,
): DataStore<StoredSettings> =
    DataStoreFactory.create(
        serializer = StoredSettingsSerializer,
        corruptionHandler =
            ReplaceFileCorruptionHandler { error ->
                Timber.w(error)
                StoredSettings()
            },
        scope = scope,
        produceFile = produceFile,
    )
```

`core/datastore/src/main/kotlin/com/mohammeduzair/easypick/core/datastore/DataStoreSettingsDataSource.kt`
```kotlin
private suspend fun update(change: (StoredSettings) -> StoredSettings) {
    store.updateData { change(it) }
}
```
