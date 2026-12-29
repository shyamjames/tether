/*
 * SPDX-FileCopyrightText: 2014 Albert Vaca Cintora <albertvaka@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */
package org.kde.kdeconnect.ui

import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.annotation.UiThread
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import androidx.core.content.getSystemService
import androidx.core.view.MenuProvider
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import kotlinx.coroutines.launch
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.kde.kdeconnect.BackgroundService
import org.kde.kdeconnect.Device
import org.kde.kdeconnect.Device.PluginsChangedListener
import org.kde.kdeconnect.KdeConnect
import org.kde.kdeconnect.PairingHandler
import org.kde.kdeconnect.base.BaseFragment
import org.kde.kdeconnect.extensions.setupBottomPadding
import org.kde.kdeconnect.helpers.security.SslHelper
import org.kde.kdeconnect.plugins.Plugin
import org.kde.kdeconnect.plugins.battery.BatteryPlugin
import org.kde.kdeconnect.plugins.clipboard.ClipboardPlugin
import org.kde.kdeconnect.plugins.mousepad.MousePadPlugin
import org.kde.kdeconnect.plugins.mpris.MprisPlugin
import org.kde.kdeconnect.plugins.runcommand.RunCommandPlugin
import org.kde.kdeconnect.plugins.share.SharePlugin
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect.ui.compose.screen.device.DeviceErrorScreen
import org.kde.kdeconnect.ui.compose.screen.device.DevicePairingScreen
import org.kde.kdeconnect.ui.compose.screen.device.DeviceViewModel
import org.kde.kdeconnect.ui.compose.screen.home.HomeAction
import org.kde.kdeconnect.ui.compose.screen.home.HomeCommand
import org.kde.kdeconnect.ui.compose.screen.home.HomeDevice
import org.kde.kdeconnect.ui.compose.screen.home.HomeScreen
import org.kde.kdeconnect.ui.compose.screen.home.HomeUiState
import org.kde.kdeconnect_tp.R
import org.kde.kdeconnect_tp.databinding.ActivityDeviceBinding

/**
 * Main view. Displays the current device and its plugins
 */
class DeviceFragment : BaseFragment<ActivityDeviceBinding>() {

    companion object {
        private const val ARG_DEVICE_ID = "deviceId"
        private const val ARG_FROM_DEVICE_LIST = "fromDeviceList"
        private const val TAG = "KDE/DeviceFragment"
        fun newInstance(deviceId: String, fromDeviceList: Boolean): DeviceFragment {
            val frag = DeviceFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_DEVICE_ID, deviceId)
                    putBoolean(ARG_FROM_DEVICE_LIST, fromDeviceList)
                }
            }
            return frag
        }
    }

    val deviceId: String by lazy {
        arguments?.getString(ARG_DEVICE_ID)
            ?: throw RuntimeException("You must instantiate a new DeviceFragment using DeviceFragment.newInstance()")
    }

    private val device by lazy { KdeConnect.getInstance().getDevice(deviceId) }

    private val viewModel by viewModels<DeviceViewModel>()

    override fun onInflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): ActivityDeviceBinding {
        val fromDeviceList = requireArguments().getBoolean(ARG_FROM_DEVICE_LIST, false)
        if (fromDeviceList) {
            val callback = object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // Handle back button, so we go to the list of devices in case we came from there
                    (activity as? MainActivity)?.onDeviceSelected(null)
                }
            }
            requireActivity().onBackPressedDispatcher.addCallback(getViewLifecycleOwner(), callback)
        }
        return ActivityDeviceBinding.inflate(inflater, container, false)
    }

    private val menuProvider = object : MenuProvider {
        override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
            menu.clear()
            val device = device ?: return

            for ((name, onClick) in menuItems(device)) {
                menu.add(name).setOnMenuItemClickListener {
                    onClick()
                    true
                }
            }
        }

        override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
            return true
        }
    }

    private fun menuItems(device: Device): List<Pair<String, () -> Unit>> = buildList {
        if (device.isReachable) {
            device.loadedPlugins.values.flatMap { it.getUiMenuEntries() }.forEach { entry ->
                add(entry.name to { entry.onClick(requireActivity()) })
            }
        }
        if (device.isPaired || device.isReachable) {
            add(getString(R.string.device_menu_plugins) to {
                startActivity(PluginSettingsActivity.createIntent(requireActivity(), deviceId))
            })
        }
        if (device.isReachable) {
            add(getString(R.string.encryption_info_title) to { showEncryptionInfo(device) })
        }
        if (device.isPaired) {
            add(getString(R.string.device_menu_unpair) to {
                device.apply {
                    // Remove listener so buttons don't show for an instant before changing the view
                    removePairingCallback(pairingCallback)
                    removePluginsChangedListener(pluginsChangedListener)
                    unpair()
                }
                (activity as? MainActivity)?.onDeviceSelected(null)
            })
        }
        if (device.pairStatus == PairingHandler.PairState.Requested) {
            add(getString(R.string.cancel_pairing) to { device.cancelPairing() })
        }
    }

    private fun showEncryptionInfo(device: Device) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.encryption_info_title)
            .setPositiveButton(R.string.ok) { dialog, _ -> dialog.dismiss() }
            .setMessage(
                "${getString(R.string.my_device_fingerprint)} \n ${SslHelper.getCertificateHash(SslHelper.certificate)} \n\n " +
                    "${getString(R.string.remote_device_fingerprint)} \n ${SslHelper.getCertificateHash(device.certificate)} \n\n " +
                    "${getString(R.string.protocol_version)} ${device.protocolVersion}"
            )
            .show()
    }

    /** Lists the plugins that are missing permissions, and explains the one that gets picked. */
    private fun showMissingPermissions(plugins: List<Pair<Plugin, Boolean>>) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.home_permissions_needed)
            .setItems(plugins.map { (plugin, _) -> plugin.displayName }.toTypedArray()) { _, which ->
                val (plugin, isOptional) = plugins[which]
                val dialog = if (isOptional) plugin.optionalPermissionExplanationDialog else plugin.permissionExplanationDialog
                dialog.show(childFragmentManager, null)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun homeState(device: Device): HomeUiState {
        val activity = requireActivity()
        val isConnected = device.isReachable
        val shareButtons = device.getPlugin<SharePlugin>()?.getUiButtons().orEmpty()
        val touchpadButtons = device.getPlugin<MousePadPlugin>()?.getUiButtons().orEmpty()
        val mediaButtons = device.getPlugin<MprisPlugin>()?.getUiButtons().orEmpty()
        val clipboardPlugin = device.getPlugin<ClipboardPlugin>()
        // The clipboard action is a button or a menu entry depending on whether it can sync automatically
        val sendClipboard: (() -> Unit)? = clipboardPlugin?.getUiButtons()?.firstOrNull()?.let { { it.onClick(activity) } }
            ?: clipboardPlugin?.getUiMenuEntries()?.firstOrNull()?.let { { it.onClick(activity) } }

        val actions = if (!isConnected) emptyList() else buildList {
            shareButtons.firstOrNull()?.let { add(HomeAction(getString(R.string.send_files), R.drawable.ic_home_file) { it.onClick(activity) }) }
            sendClipboard?.let { add(HomeAction(getString(R.string.home_clipboard), R.drawable.ic_home_clipboard, it)) }
            touchpadButtons.firstOrNull()?.let {
                val label = if (it.iconRes == R.drawable.touchpad_plugin_action_24dp) getString(R.string.home_touchpad) else it.name
                add(HomeAction(label, R.drawable.ic_home_touchpad) { it.onClick(activity) })
            }
            mediaButtons.firstOrNull()?.let { add(HomeAction(getString(R.string.home_media), R.drawable.ic_home_media) { it.onClick(activity) }) }
        }

        val runCommandPlugin = device.getPlugin<RunCommandPlugin>()
        val commands = runCommandPlugin?.commandList.orEmpty()
        val openCommands = runCommandPlugin?.getUiButtons()?.firstOrNull()

        // Everything that doesn't have its own place in the screen goes in the menu
        val menu = buildList {
            if (isConnected) {
                val shownPlugins = setOfNotNull(
                    device.getPlugin<SharePlugin>(), clipboardPlugin, device.getPlugin<MousePadPlugin>(),
                    device.getPlugin<MprisPlugin>(), runCommandPlugin.takeIf { commands.isNotEmpty() },
                )
                val otherButtons = device.loadedPlugins.values.filter { it !in shownPlugins }.flatMap { it.getUiButtons() } +
                    touchpadButtons.drop(1)
                otherButtons.forEach { button -> add(button.name to { button.onClick(activity) }) }
                val missingPermissions = device.pluginsWithoutPermissions.values.map { it to false } +
                    device.pluginsWithoutOptionalPermissions.values.map { it to true }
                val enabledMissing = missingPermissions.filter { (plugin, _) -> device.isPluginEnabled(plugin.pluginKey) }
                if (enabledMissing.isNotEmpty()) {
                    add(getString(R.string.home_permissions_needed) to { showMissingPermissions(enabledMissing) })
                }
            }
            addAll(menuItems(device))
        }

        val battery = device.getPlugin<BatteryPlugin>()?.remoteBatteryInfo?.takeIf { it.currentCharge in 0..100 }
        return HomeUiState(
            device = HomeDevice(device),
            batteryText = battery?.let {
                getString(if (it.isCharging) R.string.home_battery_charging else R.string.home_battery, it.currentCharge)
            },
            linkText = when {
                "LanLink" in device.linkNames -> getString(R.string.home_local_network)
                "BluetoothLink" in device.linkNames -> getString(R.string.home_bluetooth)
                else -> null
            },
            otherDevices = KdeConnect.getInstance().devices.values
                .filter { it.isPaired && it.deviceId != device.deviceId }
                .sortedWith(compareByDescending<Device> { it.isReachable }.thenBy { it.name })
                .map { HomeDevice(it) },
            mprisPlugin = device.getPlugin<MprisPlugin>().takeIf { isConnected },
            actions = actions,
            commands = if (isConnected) commands.take(2).map { command ->
                HomeCommand(command.name) {
                    runCommandPlugin?.runCommand(command.key)
                    Toast.makeText(activity, getString(R.string.home_command_sent, command.name), Toast.LENGTH_SHORT).show()
                }
            } else emptyList(),
            onAllCommands = { openCommands?.onClick?.invoke(activity) },
            menu = menu,
        )
    }

    /** Saves it as the theme preference, the same one that can be changed in the settings. */
    private fun setDarkTheme(isDark: Boolean) {
        val theme = if (isDark) ThemeUtil.DARK_MODE else ThemeUtil.LIGHT_MODE
        PreferenceManager.getDefaultSharedPreferences(requireContext()).edit { putString(SettingsFragment.KEY_APP_THEME, theme) }
        ThemeUtil.applyTheme(theme)
    }

    private val deviceListChangedCallback = KdeConnect.DeviceListChangedCallback { activity?.runOnUiThread { refreshUI() } }

    override fun onStart() {
        super.onStart()
        KdeConnect.getInstance().addDeviceListChangedCallback("DeviceFragment", deviceListChangedCallback)
        refreshUI()
    }

    override fun onStop() {
        KdeConnect.getInstance().removeDeviceListChangedCallback("DeviceFragment")
        super.onStop()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.deviceView.setupBottomPadding()
        device?.apply {
            removePairingCallback(pairingCallback)
            addPairingCallback(pairingCallback)
            removePluginsChangedListener(pluginsChangedListener)
            addPluginsChangedListener(pluginsChangedListener)
            viewLifecycleOwner.lifecycleScope.launch {
                viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    nameFlow.collect { setActionBarTitle(it) }
                }
            }
        } ?: run { // device is null
            Log.e(TAG, "Trying to display a device fragment but the device is not present")
            (activity as? MainActivity)?.onDeviceSelected(null)
        }
        activity?.addMenuProvider(menuProvider, viewLifecycleOwner)
        refreshUI()
    }

    private fun refreshDevicesAction() {
        BackgroundService.ForceRefreshConnections(requireContext())
        viewModel.setRefreshing(refreshing = true)
        binding.deviceView.postDelayed({
            if (isResumed && !isDetached) { // the view might be destroyed by now
                viewModel.setRefreshing(refreshing = false)
            }
        }, 1500)
    }

    override fun onPause() {
        viewModel.setRefreshing(refreshing = false)
        super.onPause()
    }

    private val pluginsChangedListener =
        PluginsChangedListener { activity?.runOnUiThread { refreshUI() } }

    override fun onDestroyView() {
        device?.apply {
            removePluginsChangedListener(pluginsChangedListener)
            removePairingCallback(pairingCallback)
        }
        super.onDestroyView()
    }

    override fun onResume() {
        super.onResume()
        with(requireView()) {
            isFocusableInTouchMode = true
            requestFocus()
        }
    }

    @UiThread
    private fun refreshUI() {
        if (!hasBinding) return // in case onDestroyView has already been called
        val device = device ?: return

        //Once in-app, there is no point in keep displaying the notification if any
        device.hidePairingNotification()

        val mainActivity = activity as? MainActivity
        val homeState = if (device.isPaired) homeState(device) else null
        mainActivity?.setToolbarVisible(homeState == null)

        binding.deviceView.apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KdeTheme(context) {
                    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
                    val pairingErrorMessage by viewModel.pairingErrorMessage.collectAsStateWithLifecycle()

                    when (device.pairStatus) {
                        PairingHandler.PairState.Paired -> homeState?.let { state ->
                            HomeScreen(
                                state = state,
                                isRefreshing = isRefreshing,
                                onOpenDrawer = mainActivity?.takeIf { it.hasDrawer }?.let { { it.openDrawer() } },
                                onSetDarkTheme = { setDarkTheme(it) },
                                onPairNew = { mainActivity?.openPairingScreen() },
                                onSelectDevice = { mainActivity?.onDeviceSelected(it) },
                                onRetry = { refreshDevicesAction() },
                                onCustomise = { nickname, logo -> device.setLooks(nickname, logo) },
                            )
                        }

                        else -> if (!device.isReachable) {
                            DeviceErrorScreen(
                                message = stringResource(id = R.string.unreachable_unpaired_description),
                                isRefreshing = isRefreshing,
                                onRefresh = { refreshDevicesAction() }
                            )
                        } else {
                            DevicePairingScreen(
                                pairStatus = device.pairStatus,
                                verificationKey = device.verificationKey ?: "",
                                pairMessage = pairingErrorMessage,
                                onRequestPairing = {
                                    viewModel.setPairingErrorMessage(message =null)
                                    device.requestPairing()
                                    refreshUI()
                                },
                                onAcceptPairing = {
                                    device.acceptPairing()
                                    refreshUI()
                                },
                                onRejectPairing = {
                                    device.apply {
                                        // Remove listener so buttons don't show for an instant before changing the view
                                        removePluginsChangedListener(pluginsChangedListener)
                                        removePairingCallback(pairingCallback)
                                        cancelPairing()
                                    }
                                    (activity as? MainActivity)?.onDeviceSelected(null)
                                }
                            )
                        }
                    }
                }
            }
        }
        activity?.invalidateOptionsMenu()
    }

    private val pairingCallback: PairingHandler.PairingCallback =
        object : PairingHandler.PairingCallback {
            override fun incomingPairRequest() {
                activity?.runOnUiThread { refreshUI() }
            }

            override fun pairingSuccessful() {
                val accessibilityManager = requireContext().getSystemService<AccessibilityManager>()
                if (accessibilityManager?.isEnabled == true) {
                    @Suppress("DEPRECATION")
                    val event = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        AccessibilityEvent(AccessibilityEvent.TYPE_ANNOUNCEMENT)
                    } else {
                        AccessibilityEvent.obtain(AccessibilityEvent.TYPE_ANNOUNCEMENT)
                    }
                    event.text.add(getString(R.string.pair_succeeded))
                    accessibilityManager.sendAccessibilityEvent(event)
                }
                activity?.runOnUiThread { refreshUI() }
            }

            override fun pairingFailed(error: String) {
                activity?.runOnUiThread {
                    viewModel.setPairingErrorMessage(message =error)
                    refreshUI()
                }
            }

            override fun unpaired(device: Device) {
                activity?.runOnUiThread {
                    viewModel.setPairingErrorMessage(message =null)
                    refreshUI()
                }
            }
        }

}
