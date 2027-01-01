/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.share

import android.content.Intent
import android.net.ConnectivityManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDialogFragment
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.getSystemService
import androidx.fragment.app.clearFragmentResult
import androidx.fragment.app.setFragmentResult
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mozilla.components.browser.state.action.ContentAction
import mozilla.components.browser.state.selector.findTabOrCustomTab
import mozilla.components.concept.base.crash.Breadcrumb
import mozilla.components.concept.engine.prompt.PromptRequest
import mozilla.components.concept.sync.DeviceType
import mozilla.components.feature.accounts.push.SendTabUseCases
import mozilla.components.feature.share.RecentAppsStorage
import mozilla.components.support.utils.ext.packageManagerCompatHelper
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.ext.requireComponents
import org.mozilla.fenix.kako.KakoHints
import org.mozilla.fenix.kako.KakoShareActivity
import org.mozilla.fenix.kako.KakoShareDialog
import org.mozilla.fenix.kako.KakoShareLinks
import org.mozilla.fenix.kako.KakoShareOwn
import org.mozilla.fenix.share.DefaultShareController.Companion.ACTION_COPY_LINK_TO_CLIPBOARD
import org.mozilla.fenix.share.listadapters.AppShareOption
import org.mozilla.fenix.share.listadapters.SyncShareOption
import org.mozilla.fenix.theme.FirefoxTheme
import org.mozilla.fenix.theme.getThemeProvider

class ShareFragment : AppCompatDialogFragment() {

    private val args by navArgs<ShareFragmentArgs>()
    private val viewModel: ShareViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = requireActivity().application
                return ShareViewModel(
                    fxaAccountManager = requireComponents.backgroundServices.accountManager,
                    recentAppsStorage = RecentAppsStorage(app),
                    connectivityManager = app.getSystemService<ConnectivityManager>(),
                    packageManager = app.packageManager,
                    packageName = app.packageName,
                    getCopyApp = ::getCopyApp,
                    queryIntentActivitiesCompat = { intent ->
                        app.packageManagerCompatHelper.queryIntentActivitiesCompat(intent, 0).orEmpty()
                    },
                )
                    as T
            }
        }
    }

    private lateinit var shareInteractor: ShareInteractor
    private var picking = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        context?.components?.analytics?.crashReporter?.recordCrashBreadcrumb(Breadcrumb("ShareFragment onCreate"))
        setStyle(STYLE_NO_TITLE, R.style.ShareDialogStyle)
    }

    override fun onPause() {
        super.onPause()
        // Fork: another app is open to have a direct target chosen, and the dialog waits for it.
        if (picking) return
        context?.components?.analytics?.crashReporter?.recordCrashBreadcrumb(Breadcrumb("ShareFragment dismiss"))
        consumePrompt { onDismiss() }
        dismiss()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        requireComponents.useCases.sessionUseCases.exitFullscreen.invoke()
        val shareData = args.data.toList()

        val accountManager = requireComponents.backgroundServices.accountManager

        val controller =
                DefaultShareController(
                    context = requireContext(),
                    appStore = requireComponents.appStore,
                    shareSubject = args.shareSubject,
                    shareData = shareData,
                    navController = findNavController(),
                    sendTabUseCases = SendTabUseCases(accountManager),
                    saveToPdfUseCase = requireComponents.useCases.sessionUseCases.saveToPdf,
                    printUseCase = requireComponents.useCases.sessionUseCases.printContent,
                    sentFromFirefoxManager = requireComponents.core.sentFromFirefoxManager,
                    recentAppsStorage = RecentAppsStorage(requireContext()),
                    scope = viewLifecycleOwner.lifecycleScope,
                    applicationScope = requireComponents.applicationScope,
                    dismiss = ::finishWith,
                )
        shareInteractor = ShareInteractor(controller)


        // Fork: the app's own share dialog, in the place of upstream's sheet. What upstream offered
        // beside the apps — copy, the devices of the account, PDF, print — are pills in it.
        val send =
            Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, controller.getShareText())
                .putExtra(Intent.EXTRA_SUBJECT, controller.getShareSubject())
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                FirefoxTheme(theme = getThemeProvider().provideNonPrivateTheme()) {
                    val state by viewModel.uiState.collectAsState()
                    KakoShareDialog(
                        send = send,
                        own = ownPills(state.devices),
                        onApp = {
                            shareInteractor.onShareToApp(
                                AppShareOption(it.label, it.icon, it.component.packageName, it.component.className)
                            )
                        },
                        onLink = { link -> sendTo(link, send) },
                        onPicking = { picking = true },
                        onDismiss = { shareInteractor.onShareClosed() },
                    )
                }
            }
        }
    }

    /** What the browser itself does with a page; print and PDF want a tab that is open. */
    private fun ownPills(devices: List<SyncShareOption>): List<KakoShareOwn> {
        val pills = mutableListOf<KakoShareOwn>()
        pills +=
            KakoShareOwn(
                KakoShareActivity.COPY,
                getString(R.string.share_copy_link_to_clipboard),
                iconsR.drawable.mozac_ic_copy_24,
            ) {
                getCopyApp()?.let { shareInteractor.onShareToApp(it) }
            }
        devices.forEach { option ->
            when (option) {
                is SyncShareOption.SingleDevice ->
                    pills +=
                        KakoShareOwn(
                            "own:device:${option.device.id}",
                            option.device.displayName,
                            if (option.device.deviceType == DeviceType.MOBILE) {
                                iconsR.drawable.mozac_ic_device_mobile_24
                            } else {
                                iconsR.drawable.mozac_ic_device_desktop_24
                            },
                        ) {
                            shareInteractor.onShareToDevice(option.device)
                        }
                is SyncShareOption.SendAll ->
                    pills +=
                        KakoShareOwn(
                            "own:devices",
                            getString(R.string.sync_send_to_all),
                            iconsR.drawable.mozac_ic_device_desktop_send_24,
                        ) {
                            shareInteractor.onShareToAllDevices(option.devices)
                        }
                else -> Unit
            }
        }
        if (args.showPage) {
            pills +=
                KakoShareOwn("own:pdf", getString(R.string.share_save_to_pdf), iconsR.drawable.mozac_ic_save_file_24) {
                    shareInteractor.onSaveToPDF(tabId = args.sessionId)
                }
            pills +=
                KakoShareOwn("own:print", getString(R.string.menu_print), iconsR.drawable.mozac_ic_print_24) {
                    shareInteractor.onPrint(tabId = args.sessionId)
                }
        }
        return pills
    }

    private fun sendTo(link: KakoShareLinks.Link, send: Intent) {
        val context = requireActivity()
        viewLifecycleOwner.lifecycleScope.launch {
            val sent = withContext(Dispatchers.IO) { KakoShareLinks.deliver(context, link, send) }
            if (!sent) KakoHints.toast(context, context.getString(R.string.kako_share_app_gone))
            if (isAdded) finishWith(if (sent) ShareController.Result.SUCCESS else ShareController.Result.SHARE_ERROR)
        }
    }

    private fun finishWith(result: ShareController.Result) {
        consumePrompt {
            when (result) {
                ShareController.Result.DISMISSED -> onDismiss()
                ShareController.Result.SHARE_ERROR -> onFailure()
                ShareController.Result.SUCCESS -> onSuccess()
            }
        }
        super.dismiss()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.initDataLoad()
    }

    override fun onResume() {
        super.onResume()
        picking = false
    }

    override fun onDestroy() {
        context?.components?.analytics?.crashReporter?.recordCrashBreadcrumb(Breadcrumb("ShareFragment onDestroy"))
        setFragmentResult(RESULT_KEY, Bundle())
        // Clear the stored result in case there is no listener with the same key set.
        clearFragmentResult(RESULT_KEY)

        super.onDestroy()
    }

    /**
     * If [ShareFragmentArgs.sessionId] is set and the session has a pending Web Share prompt request, call [consume]
     * then clean up the prompt.
     */
    private fun consumePrompt(consume: PromptRequest.Share.() -> Unit) {
        val browserStore = requireComponents.core.store
        args.sessionId
            ?.let { sessionId -> browserStore.state.findTabOrCustomTab(sessionId) }
            ?.let { tab ->
                val promptRequest = tab.content.promptRequests.lastOrNull { it is PromptRequest.Share }
                if (promptRequest is PromptRequest.Share) {
                    consume(promptRequest)
                    browserStore.dispatch(ContentAction.ConsumePromptRequestAction(tab.id, promptRequest))
                }
            }
    }

    private fun getCopyApp(): AppShareOption? {
        val copyIcon = AppCompatResources.getDrawable(requireContext(), R.drawable.ic_share_clipboard)

        return copyIcon?.let {
            AppShareOption(
                requireContext().getString(R.string.share_copy_link_to_clipboard),
                copyIcon,
                ACTION_COPY_LINK_TO_CLIPBOARD,
                "",
            )
        }
    }

    companion object {
        const val SHOW_PAGE_ALPHA = 0.6f
        const val RESULT_KEY = "shareFragmentResultKey"
    }
}
