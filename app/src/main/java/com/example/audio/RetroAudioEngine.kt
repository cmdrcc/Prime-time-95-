package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import com.example.assets.AssetManifest
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class SoundEffect {
  CLICK,
  ELEVATOR_DING,
  CASH_IN,
  BROADCAST_JINGLE,
  ALERT_PENALTY,
  NEWS_TELETYPE,
}

/**
 * 100% offline 1995 broadcast audio engine.
 * Plays bundled master music tracks via Android MediaPlayer (from res/raw)
 * as well as procedural 1995 MIDI-inspired synth loops and TV station jingles.
 */
class RetroAudioEngine(
  private val appContext: Context? = null,
) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var synthMusicJob: Job? = null
  private var mediaPlayer: MediaPlayer? = null
  private var preparedTrackId: String? = null

  @Volatile
  var sfxVolume: Float = 0.7f

  @Volatile
  var musicVolume: Float = 0.45f

  @Volatile
  var currentTrackId: String = AssetManifest.defaultMusicTrack.id
    private set

  @Volatile
  var autoCycleTracks: Boolean = true
    private set

  @Volatile
  private var isPausedByLifecycle = false

  var onTrackAutoAdvanced: ((String) -> Unit)? = null

  fun configureMusic(
    sfx: Float,
    music: Float,
    trackId: String = currentTrackId,
    autoCycle: Boolean = autoCycleTracks,
  ) {
    sfxVolume = sfx.coerceIn(0f, 1f)
    musicVolume = music.coerceIn(0f, 1f)
    val resolvedId = AssetManifest.musicTrackById(trackId).id
    val trackChanged = resolvedId != currentTrackId
    currentTrackId = resolvedId
    autoCycleTracks = autoCycle

    if (musicVolume <= 0.01f) {
      stopMusic()
      return
    }

    if (trackChanged) {
      stopMusic()
    } else {
      val bundledCount = AssetManifest.musicTracks.count { it.rawRes != null }
      runCatching {
        mediaPlayer?.setVolume(musicVolume, musicVolume)
        mediaPlayer?.isLooping = !(autoCycleTracks && bundledCount > 1)
      }
    }

    if (!isPausedByLifecycle) {
      startMusic()
    }
  }

  fun updateVolumes(sfx: Float, music: Float) {
    configureMusic(sfx = sfx, music = music, trackId = currentTrackId, autoCycle = autoCycleTracks)
  }

  fun selectTrack(trackId: String) {
    configureMusic(
      sfx = sfxVolume,
      music = musicVolume,
      trackId = trackId,
      autoCycle = autoCycleTracks,
    )
  }

  fun nextTrack(): String {
    val tracks = AssetManifest.musicTracks
    val idx = tracks.indexOfFirst { it.id == currentTrackId }
    val next = tracks[(idx + 1).mod(tracks.size)]
    selectTrack(next.id)
    return next.id
  }

  fun currentTrack(): AssetManifest.MusicTrackEntry {
    return AssetManifest.musicTrackById(currentTrackId)
  }

  fun startMusic() {
    if (musicVolume <= 0.01f || isPausedByLifecycle) return

    val entry = AssetManifest.musicTrackById(currentTrackId)
    val rawRes = entry.rawRes

    if (rawRes != null && appContext != null) {
      stopSynthMusic()
      val existing = mediaPlayer
      if (existing != null && preparedTrackId == entry.id) {
        runCatching {
          existing.setVolume(musicVolume, musicVolume)
          if (!existing.isPlaying) {
            existing.start()
          }
        }.onSuccess { return }
      }
      releaseMediaPlayer()
      val created = createMediaPlayer(rawRes, entry.id)
      if (created != null) {
        mediaPlayer = created
        preparedTrackId = entry.id
        return
      }
      // Fallback to procedural synth if platform decoder is unavailable
    }

    releaseMediaPlayer()
    startSynthMusic()
  }

  private fun createMediaPlayer(rawRes: Int, trackId: String): MediaPlayer? {
    val ctx = appContext ?: return null
    return runCatching {
      val afd = ctx.resources.openRawResourceFd(rawRes) ?: return null
      val player = MediaPlayer()
      player.setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_GAME)
          .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
          .build()
      )
      afd.use {
        player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
      }
      val bundledPlaylist = AssetManifest.musicTracks.filter { it.rawRes != null }
      player.isLooping = !(autoCycleTracks && bundledPlaylist.size > 1)
      player.setOnCompletionListener {
        val shouldCycleNow = autoCycleTracks && bundledPlaylist.size > 1
        if (shouldCycleNow && !isPausedByLifecycle && musicVolume > 0.01f) {
          val curIdx = bundledPlaylist.indexOfFirst { it.id == currentTrackId }
          val nextEntry = bundledPlaylist[(curIdx + 1).mod(bundledPlaylist.size)]
          currentTrackId = nextEntry.id
          onTrackAutoAdvanced?.invoke(nextEntry.id)
          stopMusic()
          startMusic()
        }
      }
      player.setOnErrorListener { _, _, _ ->
        releaseMediaPlayer()
        true
      }
      player.prepare()
      player.setVolume(musicVolume, musicVolume)
      player.start()
      player
    }.getOrNull()
  }

  private fun startSynthMusic() {
    if (synthMusicJob?.isActive == true) return
    synthMusicJob = scope.launch {
      // Upbeat 1995 TV station synth groove (MIDI notes)
      val leadMelody = intArrayOf(
        72, 76, 79, 76, 74, 77, 81, 77,
        79, 83, 84, 79, 76, 74, 72, 0,
        72, 76, 79, 84, 83, 81, 79, 76,
        74, 77, 79, 74, 72, 0, 79, 0,
      )
      val bassLine = intArrayOf(
        48, 48, 55, 48, 50, 50, 57, 50,
        55, 55, 59, 55, 48, 55, 48, 43,
        48, 48, 55, 48, 53, 53, 57, 53,
        55, 55, 50, 55, 48, 48, 55, 48,
      )
      var step = 0
      while (isActive) {
        val vol = musicVolume
        if (vol > 0.01f && !isPausedByLifecycle) {
          val lead = leadMelody[step % leadMelody.size]
          val bass = bassLine[step % bassLine.size]
          playDualTone(
            freq1 = if (lead > 0) midiToFreq(lead) else 0.0,
            freq2 = midiToFreq(bass),
            durationMs = 190,
            gain = vol * 0.14f,
          )
          step++
        }
        delay(220)
      }
    }
  }

  private fun stopSynthMusic() {
    synthMusicJob?.cancel()
    synthMusicJob = null
  }

  private fun releaseMediaPlayer() {
    runCatching {
      mediaPlayer?.apply {
        if (isPlaying) stop()
        release()
      }
    }
    mediaPlayer = null
    preparedTrackId = null
  }

  fun stopMusic() {
    stopSynthMusic()
    releaseMediaPlayer()
  }

  fun onLifecyclePause() {
    isPausedByLifecycle = true
    stopSynthMusic()
    runCatching {
      mediaPlayer?.let {
        if (it.isPlaying) it.pause()
      }
    }
  }

  fun onLifecycleResume() {
    isPausedByLifecycle = false
    if (musicVolume > 0.01f) {
      startMusic()
    }
  }

  fun playSfx(effect: SoundEffect) {
    val vol = sfxVolume
    if (vol <= 0.01f || isPausedByLifecycle) return
    scope.launch {
      when (effect) {
        SoundEffect.CLICK -> playSequence(listOf(880.0 to 45), vol * 0.25f)
        SoundEffect.ELEVATOR_DING -> playSequence(listOf(1046.5 to 90, 1318.5 to 180), vol * 0.30f)
        SoundEffect.CASH_IN -> playSequence(listOf(523.25 to 70, 659.25 to 70, 783.99 to 70, 1046.5 to 170), vol * 0.35f)
        SoundEffect.BROADCAST_JINGLE -> playSequence(listOf(392.0 to 90, 523.25 to 90, 659.25 to 90, 783.99 to 220), vol * 0.32f)
        SoundEffect.ALERT_PENALTY -> playSequence(listOf(330.0 to 130, 261.63 to 220), vol * 0.32f)
        SoundEffect.NEWS_TELETYPE -> playSequence(listOf(1200.0 to 30, 1450.0 to 30, 1200.0 to 30), vol * 0.24f)
      }
    }
  }

  private fun midiToFreq(midi: Int): Double {
    return 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
  }

  private fun playSequence(notes: List<Pair<Double, Int>>, gain: Float) {
    for ((freq, ms) in notes) {
      playDualTone(freq, 0.0, ms, gain)
    }
  }

  private fun playDualTone(freq1: Double, freq2: Double, durationMs: Int, gain: Float) {
    runCatching {
      val sampleRate = 22050
      val count = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(128)
      val buffer = ShortArray(count)
      for (i in 0 until count) {
        val t = i.toDouble() / sampleRate
        val env = when {
          i < 120 -> i / 120.0
          i > count - 200 -> ((count - i).coerceAtLeast(0)) / 200.0
          else -> 1.0
        }
        // Retro square-ish harmonic blend
        val s1 = if (freq1 > 0) (sin(2.0 * PI * freq1 * t) + 0.35 * sin(6.0 * PI * freq1 * t)) * 0.6 else 0.0
        val s2 = if (freq2 > 0) sin(2.0 * PI * freq2 * t) * 0.55 else 0.0
        val sample = ((s1 + s2) * env * gain * Short.MAX_VALUE).toInt()
          .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
        buffer[i] = sample.toShort()
      }

      val minBuf = AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
      ).coerceAtLeast(count * 2)

      val track = AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        )
        .setBufferSizeInBytes(minBuf)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()

      track.write(buffer, 0, count)
      track.play()
      Thread.sleep(durationMs.toLong() + 15L)
      track.stop()
      track.release()
    }
  }
}
