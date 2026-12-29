/*
 * SPDX-FileCopyrightText: 2023 Albert Vaca Cintora <albertvaka@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */
package org.kde.kdeconnect.plugins.mpris

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import org.kde.kdeconnect.KdeConnect
import org.kde.kdeconnect.helpers.DEFAULT_MAX_VOLUME
import org.kde.kdeconnect.helpers.DEFAULT_VOLUME_STEP
import org.kde.kdeconnect.helpers.VideoUrlsHelper
import org.kde.kdeconnect.helpers.calculateNewVolume
import org.kde.kdeconnect.plugins.systemvolume.SystemVolumePlugin
import org.kde.kdeconnect.ui.PluginSettingsActivity
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect_tp.R
import java.net.MalformedURLException

class MprisNowPlayingFragment : Fragment(), VolumeKeyListener {
    private var plugin: MprisPlugin? = null
    private var state by mutableStateOf<PlayerUiState?>(null)

    /** The player the user picked, or was sent to. Without one, whichever is playing gets shown. */
    private var targetPlayerName: String? = null

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val activityIntent = requireActivity().intent
        targetPlayerName = activityIntent.getStringExtra(MprisActivity.EXTRA_PLAYER) ?: savedInstanceState?.getString(STATE_PLAYER)
        activityIntent.removeExtra(MprisActivity.EXTRA_PLAYER)

        val view = ComposeView(requireContext())
        val plugin = KdeConnect.getInstance().getDevicePlugin<MprisPlugin>(requireArguments().getString(EXTRA_DEVICE_ID)) ?: run {
            requireActivity().finish()
            return view
        }
        this.plugin = plugin

        // Despite being a number, mpris_time_key is a ListPreference, which are always stored as String
        val seekInterval = (plugin.preferences.getString(getString(R.string.mpris_time_key), null) ?: getString(R.string.mpris_time_default)).toInt()

        view.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        view.setContent {
            KdeTheme(requireContext()) {
                PlayerScreen(
                    state = state,
                    deviceName = plugin.device.name,
                    seekInterval = seekInterval,
                    menu = menuItems(plugin, state),
                    onSelectPlayer = { selectPlayer(plugin, it) },
                    onBack = { requireActivity().onBackPressedDispatcher.onBackPressed() },
                )
            }
        }

        // The plugin calls these from other threads
        val onChange: () -> Unit = { handler.post { update(plugin) } }
        plugin.setPlayerStatusUpdatedHandler(HANDLER_ID, onChange)
        plugin.setPlayerListUpdatedHandler(HANDLER_ID, onChange)
        update(plugin)
        plugin.refreshPlayers()
        return view
    }

    override fun onDestroyView() {
        plugin?.removePlayerStatusUpdatedHandler(HANDLER_ID)
        plugin?.removePlayerListUpdatedHandler(HANDLER_ID)
        handler.removeCallbacksAndMessages(null)
        super.onDestroyView()
    }

    override fun onResume() {
        super.onResume()
        plugin?.isControlActivityVisible = true
    }

    override fun onPause() {
        plugin?.isControlActivityVisible = false
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_PLAYER, targetPlayerName)
    }

    private fun update(plugin: MprisPlugin) {
        val players = plugin.playerList
        val player = plugin.getPlayerStatus(targetPlayerName)
            ?: plugin.playingPlayer
            ?: players.firstOrNull()?.let { plugin.getPlayerStatus(it) }
        // Stay in the same player from now on, also when it gets paused.
        if (player != null) targetPlayerName = player.playerName
        state = player?.let { PlayerUiState(it, players) }
    }

    private fun selectPlayer(plugin: MprisPlugin, name: String) {
        targetPlayerName = name
        update(plugin)
        val player = plugin.getPlayerStatus(name)
        if (player?.isPlaying == true) MprisMediaSession.instance.playerSelected(player)
    }

    private fun menuItems(plugin: MprisPlugin, state: PlayerUiState?): List<Pair<String, () -> Unit>> = buildList {
        if (plugin.device.getPlugin<SystemVolumePlugin>() != null) {
            add(getString(R.string.player_sound_outputs) to { (requireActivity() as MprisActivity).showSoundOutputs() })
        }
        if (state != null && !state.player.getHttpUrl().isNullOrEmpty()) {
            add(getString(R.string.mpris_open_url) to { continueHere(state.player) })
        }
        add(getString(R.string.device_menu_plugins) to {
            startActivity(PluginSettingsActivity.createIntent(requireContext(), plugin.device.deviceId, MprisPlugin::class.java.simpleName))
        })
    }

    private fun continueHere(player: MprisPlugin.MprisPlayer) {
        try {
            val url = VideoUrlsHelper.formatUriWithSeek(
                VideoUrlsHelper.convertToAndFromYoutubeTvLinks(player.getHttpUrl() ?: return), player.position
            )
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
            player.sendPause()
        } catch (e: MalformedURLException) {
            showCantOpenUrl(e)
        } catch (e: ActivityNotFoundException) {
            showCantOpenUrl(e)
        }
    }

    private fun showCantOpenUrl(e: Exception) {
        e.printStackTrace()
        Toast.makeText(requireContext(), getString(R.string.cant_open_url), Toast.LENGTH_LONG).show()
    }

    /** @param step change of the volume, in percent */
    private fun updateVolume(step: Int) {
        val player = state?.player ?: return
        val newVolume = calculateNewVolume(player.volume, DEFAULT_MAX_VOLUME, step)
        if (player.volume != newVolume) player.sendSetVolume(newVolume)
    }

    override fun onVolumeUp() = updateVolume(DEFAULT_VOLUME_STEP)

    override fun onVolumeDown() = updateVolume(-DEFAULT_VOLUME_STEP)

    companion object {
        const val EXTRA_DEVICE_ID: String = "deviceId"
        private const val STATE_PLAYER = "targetPlayer"
        private const val HANDLER_ID = "activity"

        fun newInstance(deviceId: String): MprisNowPlayingFragment = MprisNowPlayingFragment().apply {
            arguments = Bundle().apply { putString(EXTRA_DEVICE_ID, deviceId) }
        }
    }
}
