package com.example.assets

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import com.example.R
import com.example.sim.model.CharacterRole
import com.example.sim.model.ProgrammeGenre
import com.example.sim.model.RoomId

/**
 * Central Asset Manifest for Prime Time '95.
 * Registers all 16-bit SVGA building components, 10 room backgrounds,
 * 12 animated character sprite sheets, interface elements, 9 VHS covers,
 * and offline station music tracks.
 */
object AssetManifest {

  enum class AssetCategory {
    HERO_ART,
    BUILDING_COMPONENT,
    ROOM_BACKGROUND,
    CHARACTER_SPRITE_SHEET,
    INTERFACE,
    VHS_COVER,
    AUDIO_MUSIC,
  }

  data class MusicTrackEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    @RawRes val rawRes: Int?,
    val durationSeconds: Int,
  )

  val musicTracks: List<MusicTrackEntry> = listOf(
    MusicTrackEntry(
      id = "sign_off",
      title = "Sign Off",
      subtitle = "1995 Late-Night Broadcast Theme · Stereo Master",
      rawRes = R.raw.music_sign_off,
      durationSeconds = 180,
    ),
    MusicTrackEntry(
      id = "prime_time_tycoon",
      title = "Prime Time Tycoon",
      subtitle = "1995 Daytime Broadcast Groove · Stereo Master",
      rawRes = R.raw.music_prime_time_tycoon,
      durationSeconds = 177,
    ),
    MusicTrackEntry(
      id = "cubicle_breeze_95",
      title = "Cubicle Breeze '95",
      subtitle = "1995 Executive Lounge & Office Synth · Stereo Master",
      rawRes = R.raw.music_cubicle_breeze_95,
      durationSeconds = 173,
    ),
    MusicTrackEntry(
      id = "lobby_level_4",
      title = "Lobby Level 4",
      subtitle = "1995 Elevator Lounge & Reception Theme · Stereo Master",
      rawRes = R.raw.music_lobby_level_4,
      durationSeconds = 105,
    ),
    MusicTrackEntry(
      id = "breaking_news_95",
      title = "Breaking News '95",
      subtitle = "1995 Live Newsroom & Bulletin Theme · Stereo Master",
      rawRes = R.raw.music_breaking_news_95,
      durationSeconds = 61,
    ),
    MusicTrackEntry(
      id = "shady_agency",
      title = "Shady Agency",
      subtitle = "1995 Ad Agency Brass & Funk Groove · Stereo Master",
      rawRes = R.raw.music_shady_agency,
      durationSeconds = 179,
    ),
    MusicTrackEntry(
      id = "midi_synth_95",
      title = "Channel Pulse '95 (MIDI Synth)",
      subtitle = "Built-in 16-bit FM Chiptune Loop",
      rawRes = null,
      durationSeconds = 0,
    ),
  )

  val defaultMusicTrack: MusicTrackEntry
    get() = musicTracks.first()

  fun musicTrackById(id: String): MusicTrackEntry {
    return musicTracks.firstOrNull { it.id == id } ?: defaultMusicTrack
  }

  data class VisualAssetEntry(
    val key: String,
    val description: String,
    val category: AssetCategory,
    @DrawableRes val drawableRes: Int,
    val widthPx: Int,
    val heightPx: Int,
    val frames: Int = 1,
  )

  val titleBanner = VisualAssetEntry("hero_title_banner", "1995 Control Room & Broadcast Tower Banner", AssetCategory.HERO_ART, R.drawable.img_title_banner_1797307813926, 1376, 768)
  val directorPortrait = VisualAssetEntry("portrait_director", "Programming Director Portrait", AssetCategory.HERO_ART, R.drawable.img_director_portrait_1797307815405, 1024, 1024)
  val stationSkyline = VisualAssetEntry("bg_station_skyline", "1995 Twilight Neon City Skyline", AssetCategory.HERO_ART, R.drawable.img_station_skyline_1797307815730, 1376, 768)
  val launcherCrtIcon = VisualAssetEntry("icon_crt_emblem", "Retro 1995 CRT Broadcast Monitor Emblem", AssetCategory.HERO_ART, R.drawable.launcher_icon_art_1797307813682, 1024, 1024)

  val buildingComponents: List<VisualAssetEntry> = listOf(
    VisualAssetEntry("bldg_exterior_wall", "Exterior brick & steel beam wall tile", AssetCategory.BUILDING_COMPONENT, R.drawable.bldg_exterior_wall, 128, 128),
    VisualAssetEntry("bldg_corridor_tile", "Office corridor wallpaper & oak floor tile", AssetCategory.BUILDING_COMPONENT, R.drawable.bldg_corridor_tile, 128, 128),
    VisualAssetEntry("bldg_elevator_shaft", "Elevator shaft rails & cables", AssetCategory.BUILDING_COMPONENT, R.drawable.bldg_elevator_shaft, 128, 128),
    VisualAssetEntry("bldg_elevator_doors", "Brass & teal 90s elevator doors", AssetCategory.BUILDING_COMPONENT, R.drawable.bldg_elevator_doors, 128, 128),
    VisualAssetEntry("bldg_office_door", "Walnut office door with frosted glass", AssetCategory.BUILDING_COMPONENT, R.drawable.bldg_office_door, 96, 128),
    VisualAssetEntry("bldg_reception_desk", "Curved mahogany & marble reception desk", AssetCategory.BUILDING_COMPONENT, R.drawable.bldg_reception_desk, 192, 96),
    VisualAssetEntry("bldg_window", "Twilight city window with blinds", AssetCategory.BUILDING_COMPONENT, R.drawable.bldg_window, 96, 96),
    VisualAssetEntry("bldg_staircase", "Stairwell steps with brass rail", AssetCategory.BUILDING_COMPONENT, R.drawable.bldg_staircase, 128, 128),
    VisualAssetEntry("bldg_plant", "Terracotta potted office fern", AssetCategory.BUILDING_COMPONENT, R.drawable.bldg_plant, 64, 96),
    VisualAssetEntry("bldg_signage", "Directional corridor arrow plaque", AssetCategory.BUILDING_COMPONENT, R.drawable.bldg_signage, 128, 64),
  )

  val roomBackgrounds: Map<RoomId, VisualAssetEntry> = mapOf(
    RoomId.EXECUTIVE_OFFICE to VisualAssetEntry("room_bg_executive", "Executive Office Background", AssetCategory.ROOM_BACKGROUND, R.drawable.room_bg_executive, 448, 336),
    RoomId.DISTRIBUTOR to VisualAssetEntry("room_bg_distributor", "Film Distributor Vault Background", AssetCategory.ROOM_BACKGROUND, R.drawable.room_bg_distributor, 448, 336),
    RoomId.ADVERTISING_AGENCY to VisualAssetEntry("room_bg_advertising", "Advertising Agency Background", AssetCategory.ROOM_BACKGROUND, R.drawable.room_bg_advertising, 448, 336),
    RoomId.NEWSROOM to VisualAssetEntry("room_bg_newsroom", "Television Newsroom Background", AssetCategory.ROOM_BACKGROUND, R.drawable.room_bg_newsroom, 448, 336),
    RoomId.PROGRAMME_ARCHIVE to VisualAssetEntry("room_bg_archive", "Programme Tape Archive Background", AssetCategory.ROOM_BACKGROUND, R.drawable.room_bg_archive, 448, 336),
    RoomId.PRODUCTION_STUDIO to VisualAssetEntry("room_bg_studio", "Production Soundstage Background", AssetCategory.ROOM_BACKGROUND, R.drawable.room_bg_studio, 448, 336),
    RoomId.FINANCIAL_OFFICE to VisualAssetEntry("room_bg_bank", "Bank Manager Office Background", AssetCategory.ROOM_BACKGROUND, R.drawable.room_bg_bank, 448, 336),
    RoomId.BROADCAST_ENGINEERING to VisualAssetEntry("room_bg_engineering", "Broadcast Engineering Control Room Background", AssetCategory.ROOM_BACKGROUND, R.drawable.room_bg_engineering, 448, 336),
    RoomId.RECEPTION to VisualAssetEntry("room_bg_reception", "Station Reception Lobby Background", AssetCategory.ROOM_BACKGROUND, R.drawable.room_bg_reception, 448, 336),
    RoomId.COMPETITOR_OFFICES to VisualAssetEntry("room_bg_rivals", "Rival Station War Room Background", AssetCategory.ROOM_BACKGROUND, R.drawable.room_bg_rivals, 448, 336),
  )

  val characterSpriteSheets: List<VisualAssetEntry> = listOf(
    VisualAssetEntry("char_director_sheet", "Programming Director (Idle + 4-Frame Walk)", AssetCategory.CHARACTER_SPRITE_SHEET, R.drawable.char_director_sheet, 320, 96, frames = 5),
    VisualAssetEntry("char_rival_maxxtv_sheet", "Rival Executive MaxxTV Ch.4 (Idle + 4-Frame Walk)", AssetCategory.CHARACTER_SPRITE_SHEET, R.drawable.char_rival_maxxtv_sheet, 320, 96, frames = 5),
    VisualAssetEntry("char_rival_crown_sheet", "Rival Executive Crown Ch.9 (Idle + 4-Frame Walk)", AssetCategory.CHARACTER_SPRITE_SHEET, R.drawable.char_rival_crown_sheet, 320, 96, frames = 5),
    VisualAssetEntry("char_receptionist_sheet", "Station Receptionist (Idle + 4-Frame Walk)", AssetCategory.CHARACTER_SPRITE_SHEET, R.drawable.char_receptionist_sheet, 320, 96, frames = 5),
    VisualAssetEntry("char_distributor_sheet", "Film Distributor (Idle + 4-Frame Walk)", AssetCategory.CHARACTER_SPRITE_SHEET, R.drawable.char_distributor_sheet, 320, 96, frames = 5),
    VisualAssetEntry("char_adsales_sheet", "Advertising Salesperson (Idle + 4-Frame Walk)", AssetCategory.CHARACTER_SPRITE_SHEET, R.drawable.char_adsales_sheet, 320, 96, frames = 5),
    VisualAssetEntry("char_news_editor_sheet", "News Editor (Idle + 4-Frame Walk)", AssetCategory.CHARACTER_SPRITE_SHEET, R.drawable.char_news_editor_sheet, 320, 96, frames = 5),
    VisualAssetEntry("char_producer_sheet", "Television Producer (Idle + 4-Frame Walk)", AssetCategory.CHARACTER_SPRITE_SHEET, R.drawable.char_producer_sheet, 320, 96, frames = 5),
    VisualAssetEntry("char_engineer_sheet", "Broadcast Engineer (Idle + 4-Frame Walk)", AssetCategory.CHARACTER_SPRITE_SHEET, R.drawable.char_engineer_sheet, 320, 96, frames = 5),
    VisualAssetEntry("char_bank_manager_sheet", "Bank Manager (Idle + 4-Frame Walk)", AssetCategory.CHARACTER_SPRITE_SHEET, R.drawable.char_bank_manager_sheet, 320, 96, frames = 5),
    VisualAssetEntry("char_worker_a_sheet", "Office Worker A (Idle + 4-Frame Walk)", AssetCategory.CHARACTER_SPRITE_SHEET, R.drawable.char_worker_a_sheet, 320, 96, frames = 5),
    VisualAssetEntry("char_worker_b_sheet", "Office Worker B (Idle + 4-Frame Walk)", AssetCategory.CHARACTER_SPRITE_SHEET, R.drawable.char_worker_b_sheet, 320, 96, frames = 5),
  )

  val interfaceAssets: List<VisualAssetEntry> = listOf(
    VisualAssetEntry("ui_crt_tv_frame", "Retro 1995 CRT TV Frame (Transparent Screen)", AssetCategory.INTERFACE, R.drawable.ui_crt_tv_frame, 256, 192),
    VisualAssetEntry("ui_vhs_cassette", "VHS Cassette Icon", AssetCategory.INTERFACE, R.drawable.ui_vhs_cassette, 96, 64),
    VisualAssetEntry("ui_ad_folder", "Advertising Contract Folder", AssetCategory.INTERFACE, R.drawable.ui_ad_folder, 96, 96),
    VisualAssetEntry("ui_news_bulletin", "News Teletype Bulletin", AssetCategory.INTERFACE, R.drawable.ui_news_bulletin, 96, 96),
    VisualAssetEntry("ui_financial_ledger", "Financial Accounting Ledger", AssetCategory.INTERFACE, R.drawable.ui_financial_ledger, 96, 96),
    VisualAssetEntry("ui_programme_card", "Programme Index Card", AssetCategory.INTERFACE, R.drawable.ui_programme_card, 128, 96),
    VisualAssetEntry("ui_button_bevel", "Retro 3D Bevel Button", AssetCategory.INTERFACE, R.drawable.ui_button_bevel, 192, 64),
    VisualAssetEntry("ui_panel_border", "Riveted SVGA Panel Border", AssetCategory.INTERFACE, R.drawable.ui_panel_border, 192, 192),
    VisualAssetEntry("ui_genre_comedy", "Comedy Genre Icon", AssetCategory.INTERFACE, R.drawable.ui_genre_comedy, 64, 64),
    VisualAssetEntry("ui_genre_action", "Action Genre Icon", AssetCategory.INTERFACE, R.drawable.ui_genre_action, 64, 64),
    VisualAssetEntry("ui_genre_scifi", "Sci-Fi Genre Icon", AssetCategory.INTERFACE, R.drawable.ui_genre_scifi, 64, 64),
    VisualAssetEntry("ui_genre_romance", "Romance Genre Icon", AssetCategory.INTERFACE, R.drawable.ui_genre_romance, 64, 64),
    VisualAssetEntry("ui_genre_horror", "Horror Genre Icon", AssetCategory.INTERFACE, R.drawable.ui_genre_horror, 64, 64),
    VisualAssetEntry("ui_genre_documentary", "Documentary Genre Icon", AssetCategory.INTERFACE, R.drawable.ui_genre_documentary, 64, 64),
    VisualAssetEntry("ui_genre_cartoon", "Cartoon Genre Icon", AssetCategory.INTERFACE, R.drawable.ui_genre_cartoon, 64, 64),
    VisualAssetEntry("ui_genre_gameshow", "Game Show Genre Icon", AssetCategory.INTERFACE, R.drawable.ui_genre_gameshow, 64, 64),
    VisualAssetEntry("ui_genre_sports", "Sports Genre Icon", AssetCategory.INTERFACE, R.drawable.ui_genre_sports, 64, 64),
    VisualAssetEntry("ui_genre_news", "News Genre Icon", AssetCategory.INTERFACE, R.drawable.ui_genre_news, 64, 64),
    VisualAssetEntry("ui_genre_filler", "Filler Genre Icon", AssetCategory.INTERFACE, R.drawable.ui_genre_filler, 64, 64),
  )

  val vhsCovers: List<VisualAssetEntry> = listOf(
    VisualAssetEntry("vhs_cover_comedy", "VHS Cover: Comedy", AssetCategory.VHS_COVER, R.drawable.vhs_cover_comedy, 256, 256),
    VisualAssetEntry("vhs_cover_action", "VHS Cover: Action", AssetCategory.VHS_COVER, R.drawable.vhs_cover_action, 256, 256),
    VisualAssetEntry("vhs_cover_scifi", "VHS Cover: Sci-Fi", AssetCategory.VHS_COVER, R.drawable.vhs_cover_scifi, 256, 256),
    VisualAssetEntry("vhs_cover_romance", "VHS Cover: Romance", AssetCategory.VHS_COVER, R.drawable.vhs_cover_romance, 256, 256),
    VisualAssetEntry("vhs_cover_horror", "VHS Cover: Horror", AssetCategory.VHS_COVER, R.drawable.vhs_cover_horror, 256, 256),
    VisualAssetEntry("vhs_cover_documentary", "VHS Cover: Documentary", AssetCategory.VHS_COVER, R.drawable.vhs_cover_documentary, 256, 256),
    VisualAssetEntry("vhs_cover_cartoon", "VHS Cover: Cartoon", AssetCategory.VHS_COVER, R.drawable.vhs_cover_cartoon, 256, 256),
    VisualAssetEntry("vhs_cover_gameshow", "VHS Cover: Game Show", AssetCategory.VHS_COVER, R.drawable.vhs_cover_gameshow, 256, 256),
    VisualAssetEntry("vhs_cover_sports", "VHS Cover: Sports", AssetCategory.VHS_COVER, R.drawable.vhs_cover_sports, 256, 256),
  )

  val allEntries: List<VisualAssetEntry> =
    listOf(titleBanner, directorPortrait, stationSkyline, launcherCrtIcon) +
      buildingComponents + roomBackgrounds.values + characterSpriteSheets + interfaceAssets + vhsCovers

  @DrawableRes
  fun roomBackgroundFor(room: RoomId): Int {
    return roomBackgrounds[room]?.drawableRes ?: R.drawable.room_bg_executive
  }

  @DrawableRes
  fun characterSheetFor(role: CharacterRole): Int {
    return when (role) {
      CharacterRole.PLAYER -> R.drawable.char_director_sheet
      CharacterRole.RIVAL_1_MANAGER -> R.drawable.char_rival_maxxtv_sheet
      CharacterRole.RIVAL_2_MANAGER -> R.drawable.char_rival_crown_sheet
      CharacterRole.ENGINEER -> R.drawable.char_engineer_sheet
      CharacterRole.NEWS_RUNNER -> R.drawable.char_news_editor_sheet
    }
  }

  @DrawableRes
  fun vhsCoverFor(genre: ProgrammeGenre, title: String): Int {
    val lower = title.lowercase()
    return when {
      lower.contains("vampire") || lower.contains("phantom") || lower.contains("x-files") || lower.contains("ufo") -> R.drawable.vhs_cover_horror
      lower.contains("starship") || lower.contains("galactic") || lower.contains("cyber") || lower.contains("quantum") || lower.contains("neon precinct") -> R.drawable.vhs_cover_scifi
      lower.contains("sunset") || lower.contains("baroness") || lower.contains("vineyard") -> R.drawable.vhs_cover_romance
      genre == ProgrammeGenre.SITCOM -> R.drawable.vhs_cover_comedy
      genre == ProgrammeGenre.MOVIE -> R.drawable.vhs_cover_action
      genre == ProgrammeGenre.SERIES -> R.drawable.vhs_cover_action
      genre == ProgrammeGenre.DOCUMENTARY -> R.drawable.vhs_cover_documentary
      genre == ProgrammeGenre.CARTOON -> R.drawable.vhs_cover_cartoon
      genre == ProgrammeGenre.GAME_SHOW -> R.drawable.vhs_cover_gameshow
      genre == ProgrammeGenre.SPORTS -> R.drawable.vhs_cover_sports
      genre == ProgrammeGenre.NEWS -> R.drawable.ui_news_bulletin
      else -> R.drawable.ui_vhs_cassette
    }
  }

  @DrawableRes
  fun genreIconFor(genre: ProgrammeGenre, title: String = ""): Int {
    val lower = title.lowercase()
    return when {
      lower.contains("vampire") || lower.contains("phantom") -> R.drawable.ui_genre_horror
      lower.contains("starship") || lower.contains("galactic") || lower.contains("cyber") -> R.drawable.ui_genre_scifi
      lower.contains("sunset") || lower.contains("vineyard") -> R.drawable.ui_genre_romance
      genre == ProgrammeGenre.SITCOM -> R.drawable.ui_genre_comedy
      genre == ProgrammeGenre.MOVIE || genre == ProgrammeGenre.SERIES -> R.drawable.ui_genre_action
      genre == ProgrammeGenre.DOCUMENTARY -> R.drawable.ui_genre_documentary
      genre == ProgrammeGenre.CARTOON -> R.drawable.ui_genre_cartoon
      genre == ProgrammeGenre.GAME_SHOW -> R.drawable.ui_genre_gameshow
      genre == ProgrammeGenre.SPORTS -> R.drawable.ui_genre_sports
      genre == ProgrammeGenre.NEWS -> R.drawable.ui_genre_news
      else -> R.drawable.ui_genre_filler
    }
  }
}
