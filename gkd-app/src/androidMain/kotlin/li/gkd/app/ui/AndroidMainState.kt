package li.gkd.app.ui

import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import li.gkd.app.crash.FileCrashStorage
import li.gkd.app.entry.EntryActivity
import li.gkd.app.entry.OpenFileActivity
import li.gkd.app.logging.LogUtils
import li.gkd.app.permission.PermissionRequests
import li.gkd.app.permission.PermissionStates
import li.gkd.app.platform.service.ServiceController
import li.gkd.app.resources.*
import li.gkd.app.settings.SettingsRepository
import li.gkd.app.storage.FileSource
import li.gkd.app.storage.HistoryDirectory
import li.gkd.app.storage.StorageMaintenance
import li.gkd.app.ui.navigation.GkdLink
import li.gkd.app.ui.navigation.PrivilegeServiceRoute
import li.gkd.app.ui.share.ActivityResultRequests
import li.gkd.app.ui.share.launchUi
import li.gkd.app.util.AndroidStorage
import li.gkd.app.util.IntentUtils
import li.gkd.app.util.ToastUtils
import li.gkd.app.util.launchLogged

fun createMainViewModel(): MainViewModel {
    lateinit var vm: MainViewModel
    val permissions = PermissionRequests { vm.navigator.navigate(PrivilegeServiceRoute) }
    vm = MainViewModel(permissions)
    vm.addCloseable("android", AndroidMainState(vm, permissions))
    return vm
}

val MainViewModel.androidState: AndroidMainState
    get() = requireNotNull(getCloseable<AndroidMainState>("android"))

class AndroidMainState(
    private val mainVm: MainViewModel,
    val permissionRequests: PermissionRequests,
) : AutoCloseable {
    /** Returns whether the start request was issued; observe StatusService for running state. */
    suspend fun enableStatusService(): Boolean {
        if (
            !permissionRequests.ensurePermissions(
                PermissionStates.foregroundServiceSpecialUse,
                PermissionStates.notification,
            )
        )
            return false
        ServiceController.setStatusEnabled(true)
        return true
    }

    val activityResults = ActivityResultRequests()

    fun handleGkdUri(uri: Uri) {
        when (val link = GkdLink.parse(uri.toString())) {
            is GkdLink.Home -> mainVm.navigator.openHome(link.tab)
            is GkdLink.Page -> mainVm.navigator.openPage(link)
            GkdLink.WeChatScanner -> IntentUtils.openWeChatScanner()
            null -> ToastUtils.show(Res.string.uri_unknown.getSync(uri))
        }
    }

    fun handleIntent(intent: Intent) =
        mainVm.scope.launchUi {
            LogUtils.i(intent)
            val uri = intent.data?.normalizeScheme()
            val source = intent.getStringExtra(EntryActivity.activityNavSourceName)
            if (uri?.scheme == "gkd") {
                handleGkdUri(uri)
            } else if (source == OpenFileActivity::class.java.name && uri != null) {
            }
        }

    override fun close() {}

    init {
        mainVm.scope.launchLogged(Dispatchers.IO) {
            // 每次进入删除缓存
            StorageMaintenance.clearExpired(AndroidStorage.storage)
        }

    }
}
