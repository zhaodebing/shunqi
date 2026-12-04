package li.gkd.app.notif

import android.app.Service
import kotlin.reflect.KClass
import li.gkd.app.META
import li.gkd.app.resources.*
import li.gkd.app.service.LifecycleHookService
import li.gkd.app.service.ScreenshotService
import li.gkd.app.service.TrackService
import org.jetbrains.compose.resources.StringResource

enum class ForegroundNotificationKey(
    val id: Int,
    val channel: AppNotificationChannel = AppNotificationChannel.Service,
) {
    Status(id = 100),
    Screenshot(id = 101),
    Button(id = 102),
    Debug(id = 103),
    Expose(id = 104),
    Activity(id = 106),
    Event(id = 107),
    Track(id = 108),
    MatchDiagnostic(id = 109),
}

enum class PostedNotificationKey(
    val id: Int,
    val channel: AppNotificationChannel,
) {
    SnapshotSaved(id = 105, channel = AppNotificationChannel.Snapshot),
    MatchDiagnosticSaved(id = 110, channel = AppNotificationChannel.Service),
}

sealed interface AppNotificationSpec {
    val id: Int
    val channel: AppNotificationChannel
    val title: String
    val text: String?
    val uri: String?
    val ongoing: Boolean
    val autoCancel: Boolean
    val stopService: KClass<out Service>?
}

data class ForegroundNotification(
    val key: ForegroundNotificationKey,
    private val titleValue: String = "",
    private val textValue: String? = null,
    private val titleResource: StringResource? = null,
    private val textResource: StringResource? = null,
    override val uri: String? = null,
    override val stopService: KClass<out Service>? = null,
) : AppNotificationSpec {
    override val title: String
        get() = titleResource?.getSync() ?: titleValue

    override val text: String?
        get() = textResource?.getSync() ?: textValue

    override val id: Int
        get() = key.id

    override val channel: AppNotificationChannel
        get() = key.channel

    override val ongoing = true
    override val autoCancel = false

    context(service: LifecycleHookService)
    fun startForeground() = service.showForegroundNotification(this)
}

data class PostedNotification(
    val key: PostedNotificationKey,
    override val title: String,
    override val text: String? = null,
    override val uri: String? = null,
    override val ongoing: Boolean = false,
    override val autoCancel: Boolean = true,
) : AppNotificationSpec {
    override val id: Int
        get() = key.id

    override val channel: AppNotificationChannel
        get() = key.channel

    override val stopService: KClass<out Service>? = null

    fun post() {
        NotificationDispatcher.post(this)
    }
}

object NotificationCatalog {
    fun status(
        title: String = META.appName,
        text: String? = Res.string.a11y_running.getSync(),
        uri: String? = null,
    ) = ForegroundNotification(
        key = ForegroundNotificationKey.Status,
        titleValue = title,
        textValue = text,
        uri = uri,
    )

    fun expose() =
        ForegroundNotification(
            key = ForegroundNotificationKey.Expose,
            titleResource = Res.string.external_call_processing,
            textResource = Res.string.external_call_notification_description,
        )

    fun screenshot() =
        ForegroundNotification(
            key = ForegroundNotificationKey.Screenshot,
            titleResource = Res.string.screenshot_capture_enabled,
            textResource = Res.string.screenshot_capture_notification_description,
            stopService = ScreenshotService::class,
        )

    fun snapshotSaved(
        appName: String,
        activityId: String? = null,
        savedToDownloads: Boolean = false,
        exportDetail: String? = null,
    ) =
        PostedNotification(
            key = PostedNotificationKey.SnapshotSaved,
            title = Res.string.snapshot_saved_app.getSync(appName),
            text = listOfNotNull(activityId, exportDetail).joinToString(" · ").ifEmpty { null },
        )

    fun track() =
        ForegroundNotification(
            key = ForegroundNotificationKey.Track,
            titleResource = Res.string.a11y_running,
            textResource = Res.string.status_statistics_description,
            stopService = TrackService::class,
        )
}
