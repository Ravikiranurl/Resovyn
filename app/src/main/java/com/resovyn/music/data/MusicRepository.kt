package com.resovyn.music.data

import com.resovyn.music.data.db.ArtistPlayStat
import com.resovyn.music.data.db.PlayHistoryEntity
import com.resovyn.music.data.db.PlaylistEntity
import com.resovyn.music.data.db.PlaylistSongCrossRef
import com.resovyn.music.data.db.PlaylistWithCount
import com.resovyn.music.data.db.SongEntity
import com.resovyn.music.data.db.ResovynDatabase
import com.resovyn.music.data.download.OfflineDownloadManager
import com.resovyn.music.data.innertube.HomeFeedResult
import com.resovyn.music.data.innertube.InnerTubeClient
import com.resovyn.music.data.innertube.YouTubeAccountInfo
import com.resovyn.music.data.local.LocalMusicRepository
import com.resovyn.music.data.lyrics.LyricsClient
import com.resovyn.music.data.prefs.AppPreferences
import com.resovyn.music.data.prefs.UserSettings
import com.resovyn.music.data.spotify.SpotifyClient
import com.resovyn.music.data.spotify.SpotifyEntityType
import com.resovyn.music.domain.AudioQuality
import com.resovyn.music.domain.DetailPageData
import com.resovyn.music.domain.DownloadInfo
import com.resovyn.music.domain.LyricsResult
import com.resovyn.music.domain.PlaylistSummary
import com.resovyn.music.domain.SearchFilter
import com.resovyn.music.domain.SearchResults
import com.resovyn.music.domain.Song
import com.resovyn.music.domain.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.UUID

data class SpotifyImportSummary(
    val playlistId: String,
    val title: String,
    val totalTracks: Int,
    val matchedTracks: Int,
    val singleSong: Song? = null
)

class MusicRepository(
    private val db: ResovynDatabase,
    val innerTube: InnerTubeClient,
    private val lyricsClient: LyricsClient,
    private val localMusicRepo: LocalMusicRepository,
    val downloadManager: OfflineDownloadManager,
    private val prefs: AppPreferences,
    private val spotifyClient: SpotifyClient = SpotifyClient()
) {
    val settings: Flow<UserSettings> = prefs.settings

    val likedSongs: Flow<List<Song>> = db.songDao().observeLikedSongs().map { list -> list.map { it.toDomain() } }
    val likedSongIds: Flow<Set<String>> = db.songDao().observeLikedSongIds().map { it.toSet() }
    val recentlyPlayed: Flow<List<Song>> = db.songDao().observeRecentlyPlayed(30).map { list -> list.map { it.toDomain() } }
    val mostPlayedSongs: Flow<List<Pair<Song, Int>>> = db.songDao().observeMostPlayed(20).map { list -> list.map { it.toDomain() to it.playCount } }
    val totalPlays: Flow<Int> = db.songDao().observeTotalPlays()
    val topArtists: Flow<List<ArtistPlayStat>> = db.songDao().observeTopArtists(15)
    val playlists: Flow<List<PlaylistWithCount>> = db.playlistDao().observePlaylistsWithCount()
    val downloadedSongs: Flow<List<Song>> = db.downloadDao().observeDownloadedSongs().map { list -> list.map { it.toDomain() } }
    val downloadedIds: Flow<Set<String>> = downloadManager.downloadedIds.map { it.toSet() }
    val downloadTotalBytes: Flow<Long> = downloadManager.totalBytes
    val activeDownloads: StateFlow<Map<String, DownloadInfo>> = downloadManager.activeDownloads

    suspend fun fetchHome(params: String? = null): HomeFeedResult = innerTube.fetchHome(params)
    suspend fun fetchSearchSuggestions(query: String): List<String> = innerTube.fetchSearchSuggestions(query)
    suspend fun search(query: String, filter: SearchFilter): SearchResults = innerTube.search(query, filter)
    suspend fun fetchRadio(videoId: String): List<Song> = innerTube.fetchNextRadio(videoId)
    suspend fun fetchAlbumOrPlaylist(browseId: String): DetailPageData = innerTube.fetchAlbumOrPlaylist(browseId)
    suspend fun fetchArtist(browseId: String): DetailPageData = innerTube.fetchArtist(browseId)
    suspend fun fetchAccountPlaylists(): List<PlaylistSummary> = innerTube.fetchAccountPlaylists()
    suspend fun fetchLyrics(song: Song): LyricsResult = lyricsClient.getLyrics(song)
    suspend fun scanLocalAudio(): List<Song> = localMusicRepo.scanDeviceAudio()

    /**
     * Imports a public Spotify playlist, album, or track by matching each entry to its exact
     * original YouTube Music song and saving lists directly into Room under `spotify_<id>`.
     */
    suspend fun importSpotifyLink(rawUrlOrUri: String): SpotifyImportSummary = coroutineScope {
        val list = spotifyClient.fetchList(rawUrlOrUri)
        if (list.tracks.isEmpty()) {
            throw IllegalStateException("No tracks found in \"${list.title}\". Make sure the Spotify list is public.")
        }

        if (list.ref.type == SpotifyEntityType.TRACK) {
            val t = list.tracks.first()
            val matched = innerTube.matchOriginalYouTubeSong(t.title, t.artist, t.durationMs, t.thumbnailUrl)
                ?: throw IllegalStateException("Couldn't find original YouTube Music version of \"${t.title}\".")
            return@coroutineScope SpotifyImportSummary(
                playlistId = "",
                title = matched.title,
                totalTracks = 1,
                matchedTracks = 1,
                singleSong = matched
            )
        }

        val sem = Semaphore(3)
        val matchedSongs = list.tracks.mapIndexed { idx, track ->
            async(Dispatchers.IO) {
                sem.withPermit {
                    idx to runCatching {
                        innerTube.matchOriginalYouTubeSong(
                            title = track.title,
                            artist = track.artist,
                            durationMs = track.durationMs,
                            fallbackThumbnail = track.thumbnailUrl
                        )
                    }.getOrNull()
                }
            }
        }.awaitAll()
            .sortedBy { it.first }
            .mapNotNull { it.second }

        if (matchedSongs.isEmpty()) {
            throw IllegalStateException("Couldn't match tracks from \"${list.title}\" on YouTube Music.")
        }

        val playlistId = "spotify_${list.ref.type.pathSegment}_${list.ref.id}"
        db.playlistDao().insertPlaylist(
            PlaylistEntity(
                id = playlistId,
                name = list.title,
                description = "Imported from Spotify (${matchedSongs.size}/${list.tracks.size} matched)",
                thumbnailUrl = list.thumbnailUrl,
                isRemote = true
            )
        )
        matchedSongs.forEachIndexed { pos, song ->
            db.songDao().upsertPreservingState(SongEntity.fromDomain(song))
            db.playlistDao().addSongToPlaylist(
                PlaylistSongCrossRef(playlistId = playlistId, songId = song.id, position = pos)
            )
        }

        SpotifyImportSummary(
            playlistId = playlistId,
            title = list.title,
            totalTracks = list.tracks.size,
            matchedTracks = matchedSongs.size
        )
    }

    suspend fun recordPlay(song: Song) {
        val now = System.currentTimeMillis()
        db.songDao().upsertPreservingState(SongEntity.fromDomain(song))
        db.songDao().incrementPlayCount(song.id, now)
        db.historyDao().insert(PlayHistoryEntity(songId = song.id, playedAt = now))
    }

    suspend fun toggleLike(song: Song): Boolean {
        val existing = db.songDao().getById(song.id)
        return if (existing == null) {
            db.songDao().insertIgnore(SongEntity.fromDomain(song, isLiked = true, likedAt = System.currentTimeMillis()))
            true
        } else {
            val newState = !existing.isLiked
            db.songDao().setLiked(song.id, newState, if (newState) System.currentTimeMillis() else 0L)
            newState
        }
    }

    suspend fun createPlaylist(name: String, description: String = ""): String {
        val id = "user_${UUID.randomUUID()}"
        db.playlistDao().insertPlaylist(
            PlaylistEntity(id = id, name = name.trim(), description = description.trim(), isRemote = false)
        )
        return id
    }

    suspend fun renamePlaylist(id: String, name: String, description: String = "") {
        db.playlistDao().updatePlaylist(id, name.trim(), description.trim())
    }

    suspend fun deletePlaylist(id: String) {
        db.playlistDao().deletePlaylist(id)
    }

    suspend fun addSongToPlaylist(playlistId: String, song: Song) {
        db.songDao().upsertPreservingState(SongEntity.fromDomain(song))
        val nextPos = db.playlistDao().nextPosition(playlistId)
        db.playlistDao().addSongToPlaylist(
            PlaylistSongCrossRef(playlistId = playlistId, songId = song.id, position = nextPos)
        )
    }

    suspend fun removeSongFromPlaylist(playlistId: String, songId: String) {
        db.playlistDao().removeSongFromPlaylist(playlistId, songId)
    }

    suspend fun getPlaylistMeta(playlistId: String): PlaylistEntity? =
        db.playlistDao().getPlaylistById(playlistId)

    fun observeSongsForPlaylist(playlistId: String): Flow<List<Song>> =
        db.playlistDao().observeSongsForPlaylist(playlistId).map { list -> list.map { it.toDomain() } }

    fun observePlaylistIdsContaining(songId: String): Flow<Set<String>> =
        db.playlistDao().observePlaylistIdsContaining(songId).map { it.toSet() }

    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setDynamicAccent(enabled: Boolean) = prefs.setDynamicAccent(enabled)
    suspend fun setAudioQuality(quality: AudioQuality) = prefs.setAudioQuality(quality)
    suspend fun setSkipSilence(enabled: Boolean) = prefs.setSkipSilence(enabled)
    suspend fun setAutoplayRadio(enabled: Boolean) = prefs.setAutoplayRadio(enabled)
    suspend fun setLoudnessNormalization(enabled: Boolean) = prefs.setLoudnessNormalization(enabled)
    suspend fun setHighRefreshRate(enabled: Boolean) = prefs.setHighRefreshRate(enabled)
    suspend fun setPlaybackSpeed(speed: Float) = prefs.setPlaybackSpeed(speed)
    suspend fun setEqSettings(eq: com.resovyn.music.playback.EqSettings) = prefs.setEqSettings(eq)
    suspend fun addRecentSearch(query: String) = prefs.addRecentSearch(query)
    suspend fun removeRecentSearch(query: String) = prefs.removeRecentSearch(query)
    suspend fun clearRecentSearches() = prefs.clearRecentSearches()

    suspend fun clearLyricsCache() = db.lyricsDao().clearAll()

    suspend fun clearHistory() {
        db.historyDao().clearAll()
        db.songDao().clearPlaybackHistory()
    }

    suspend fun clearAllDownloads() = downloadManager.clearAllDownloads()

    fun applyAuthCookie(cookie: String?) {
        innerTube.authCookie = cookie?.takeIf { it.isNotBlank() }
    }

    suspend fun saveYouTubeLogin(cookie: String): YouTubeAccountInfo? {
        innerTube.authCookie = cookie
        val info = runCatching { innerTube.fetchAccountInfo() }.getOrNull()
        prefs.setYouTubeAccount(
            cookie = cookie,
            name = info?.name ?: "YouTube Music Account",
            handle = info?.handle.orEmpty(),
            avatarUrl = info?.avatarUrl
        )
        return info
    }

    suspend fun signOutYouTube() {
        innerTube.authCookie = null
        prefs.clearYouTubeAccount()
    }
}
