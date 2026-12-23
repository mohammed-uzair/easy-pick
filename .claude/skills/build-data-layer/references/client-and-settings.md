# Interceptors, upload and settings store

Not part of the reference build. The calls below were compiled against the pinned library versions; names of app types (`TicketDto`, `StoredSettings`) are yours to complete.

## Header and host interceptors
Both read values already in memory and never block. `appVersion` is `context.packageManager.getPackageInfo(context.packageName, 0).versionName`.
```kotlin
interface ClientInfoProvider { fun deviceId(): String? }      // null until settings are read
interface ServerAddressProvider { fun current(): ServerAddress? }

internal class HeadersInterceptor(private val client: ClientInfoProvider, private val appVersion: String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .header("X-App-Version", appVersion)
            .header("Accept-Language", Locale.getDefault().toLanguageTag())
        client.deviceId()?.let { request.header("X-Device-Id", it) }
        return chain.proceed(request.build())
    }
}

internal class HostInterceptor(private val server: ServerAddressProvider) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val address = server.current() ?: return chain.proceed(request)
        val url = request.url.newBuilder().scheme("http").host(address.host).port(address.port).build()
        return chain.proceed(request.newBuilder().url(url).build())
    }
}
```
Add them in this order: headers, host, logging, then the fake backend last.

## Multipart upload
The kotlinx converter writes the `ticket` part as JSON.
```kotlin
class TicketFile(val name: String, val mimeType: String, val bytes: ByteArray)   // public: :core:data fills it

internal interface TicketsApi {
    @Multipart
    @POST("api/v1/tickets")
    suspend fun create(@Part("ticket") ticket: TicketDto, @Part files: List<MultipartBody.Part>): TicketNumberDto
}

internal fun TicketFile.toPart(): MultipartBody.Part =
    MultipartBody.Part.createFormData("files", name, bytes.toRequestBody(mimeType.toMediaTypeOrNull()))
```
Imports: `okhttp3.RequestBody.Companion.toRequestBody`, `okhttp3.MediaType.Companion.toMediaTypeOrNull`.

## Settings store
Typed DataStore (`libs.androidx.datastore`, not preferences). `java.time.LocalDate` has no built-in serializer: store ISO text.
```kotlin
internal object StoredSettingsSerializer : Serializer<StoredSettings> {
    override val defaultValue = StoredSettings()

    override suspend fun readFrom(input: InputStream): StoredSettings =
        try {
            Json.decodeFromString<StoredSettings>(input.readBytes().decodeToString())
        } catch (e: SerializationException) {
            throw CorruptionException("Unreadable settings", e)
        }

    override suspend fun writeTo(t: StoredSettings, output: OutputStream) {
        output.write(Json.encodeToString(t).encodeToByteArray())
    }
}

val store: DataStore<StoredSettings> =
    DataStoreFactory.create(
        serializer = StoredSettingsSerializer,
        corruptionHandler = ReplaceFileCorruptionHandler { error ->
            Timber.w(error)
            StoredSettings()
        },
        scope = scope, // application-lived, on the injected IO dispatcher
        produceFile = { context.dataStoreFile("settings.json") }, // androidx.datastore.dataStoreFile
    )

// read: store.data is a Flow<StoredSettings>
// write: updateData returns the new value
suspend fun deviceId(): String =
    store.updateData { if (it.deviceId.isEmpty()) it.copy(deviceId = UUID.randomUUID().toString()) else it }.deviceId
```
