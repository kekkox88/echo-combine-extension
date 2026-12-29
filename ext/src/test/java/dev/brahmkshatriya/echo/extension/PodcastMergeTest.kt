package dev.brahmkshatriya.echo.extension

import dev.brahmkshatriya.echo.common.MusicExtension
import dev.brahmkshatriya.echo.common.clients.ExtensionClient
import dev.brahmkshatriya.echo.common.clients.FollowClient
import dev.brahmkshatriya.echo.common.clients.HomeFeedClient
import dev.brahmkshatriya.echo.common.clients.PlaylistClient
import dev.brahmkshatriya.echo.common.clients.SearchFeedClient
import dev.brahmkshatriya.echo.common.clients.TrackClient
import dev.brahmkshatriya.echo.common.helpers.Injectable
import dev.brahmkshatriya.echo.common.models.*
import dev.brahmkshatriya.echo.common.models.Feed.Companion.toFeed
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class PodcastMergeTest {
    private open class Base(var shelves: List<Shelf> = emptyList()) : ExtensionClient, TrackClient, SearchFeedClient,
        HomeFeedClient, PlaylistClient, FollowClient {
        override suspend fun getSettingItems() = emptyList<dev.brahmkshatriya.echo.common.settings.Setting>()
        override fun setSettings(settings: dev.brahmkshatriya.echo.common.settings.Settings) {}
        val opened = mutableListOf<String>()
        val searchQueries = mutableListOf<String>()
        var mediaLoads = 0

        override suspend fun loadHomeFeed(): Feed<Shelf> = shelves.toFeed()
        override suspend fun loadSearchFeed(query: String): Feed<Shelf> {
            searchQueries.add(query)
            return shelves.toFeed()
        }
        override suspend fun loadTrack(track: Track, isDownload: Boolean): Track = track.copy(
            streamables = listOf(Streamable.server("rss:" + track.id, 30, "RSS",
                mapOf("url" to "https://cdn.test/ep.mp3", "mime" to "audio/mpeg")))
        )
        override suspend fun loadStreamableMedia(streamable: Streamable, isDownload: Boolean): Streamable.Media {
            mediaLoads++
            return Streamable.Media.Server(listOf(Streamable.Source.Http(
                NetworkRequest("https://cdn.test/ep.mp3"), quality = 30, title = "RSS")), false)
        }
        override suspend fun loadFeed(track: Track): Feed<Shelf>? = null
        override suspend fun loadPlaylist(playlist: Playlist): Playlist {
            opened.add(playlist.id)
            return playlist
        }
        override suspend fun loadTracks(playlist: Playlist): Feed<Track> = emptyList<Track>().toFeed()
        override suspend fun loadFeed(playlist: Playlist): Feed<Shelf>? = null
        override suspend fun isFollowing(item: EchoMediaItem): Boolean = false
        override suspend fun getFollowersCount(item: EchoMediaItem): Long? = null
        override suspend fun followItem(item: EchoMediaItem, shouldFollow: Boolean) {
            opened.add((if (shouldFollow) "follow:" else "unfollow:") + item.id)
        }
    }

    private fun extension(id: String, provider: Base): MusicExtension = MusicExtension(
        Metadata("", "", ImportType.File, ExtensionType.MUSIC, id, id, "1", "", ""),
        Injectable<ExtensionClient>({ provider }, emptyList())
    )

    private fun combine(settings: MockedSettings, meta: Base, audio: Base, podcast: Base) = CombineExtension().apply {
        setSettings(settings)
        setMusicExtensions(listOf(
            extension("metadata", meta), extension("audio", audio), extension("nalivy_podcast", podcast)
        ))
    }

    private fun settings() = MockedSettings().apply {
        putString(CombineExtension.KEY_METADATA_EXT, "metadata")
        putString(CombineExtension.KEY_STREAM_EXT, "audio")
    }

    private val show = Playlist(id = "show:abc", title = "Show", isEditable = false, extras = mapOf("feed" to "https://feed.test/rss"))
    private val musicShelf = Shelf.Lists.Tracks("music", "Music", listOf(
        Track("t1", "Song", artists = listOf(Artist("a", "A")))
    ))
    private val podcastShelf = Shelf.Lists.Items("podcast_followed", "I tuoi podcast", listOf(show))
    private val episode = Track(id = "ep:1", title = "Ep", extras = mapOf(
        "enc" to "https://cdn.test/ep.mp3", "feed" to "https://feed.test/rss"))

    private suspend fun homeIds(combine: CombineExtension): List<String> {
        val feed = combine.loadHomeFeed()
        return feed.getPagedData(feed.notSortTabs.firstOrNull()).pagedData.loadAll().map { it.id }
    }

    private suspend fun searchIds(combine: CombineExtension, query: String): List<String> {
        val feed = combine.loadSearchFeed(query)
        return feed.getPagedData(feed.notSortTabs.firstOrNull()).pagedData.loadAll().map { it.id }
    }

    @Test
    fun homePutsPodcastsAfterMusicByDefaultAndOnTopWhenSet() = runTest {
        val config = settings()
        val meta = Base(listOf(musicShelf))
        val audio = Base()
        val podcast = Base(listOf(podcastShelf))
        val combine = combine(config, meta, audio, podcast)
        assertEquals(listOf("music", "podcast_followed"), homeIds(combine))
        config.putBoolean(CombineExtension.KEY_PODCAST_TOP, true)
        assertEquals(listOf("podcast_followed", "music"), homeIds(combine))
        config.putBoolean(CombineExtension.KEY_PODCAST_HOME, false)
        assertEquals(listOf("music"), homeIds(combine))
    }

    @Test
    fun homeStaysMusicOnlyWhenNalivyPodcastIsMissingOrFails() = runTest {
        val meta = Base(listOf(musicShelf))
        val combineWithout = CombineExtension().apply {
            setSettings(settings())
            setMusicExtensions(listOf(extension("metadata", meta), extension("audio", Base())))
        }
        assertEquals(listOf("music"), homeIds(combineWithout))
        val failing = object : Base(listOf(podcastShelf)) {
            override suspend fun loadHomeFeed(): Feed<Shelf> = throw IllegalStateException("podcast down")
        }
        val combine = combine(settings(), meta, Base(), failing)
        assertEquals(listOf("music"), homeIds(combine))
    }

    @Test
    fun podcastShowAndEpisodeAreRoutedToNalivyPodcastWithoutAudioProviders() = runTest {
        val meta = Base(listOf(musicShelf))
        val audio = Base()
        val podcast = Base(listOf(podcastShelf))
        val combine = combine(settings(), meta, audio, podcast)

        combine.loadPlaylist(show)
        assertEquals(listOf("show:abc"), podcast.opened)
        assertTrue(meta.opened.isEmpty())
        combine.loadTracks(show)
        assertTrue(meta.opened.isEmpty())

        val loaded = combine.loadTrack(episode, false)
        assertEquals("https://cdn.test/ep.mp3", loaded.streamables.single().extras["url"])
        val media = combine.loadStreamableMedia(loaded.streamables.single(), false)
        assertTrue(media is Streamable.Media.Server)
        assertEquals(1, podcast.mediaLoads)
        assertEquals(0, audio.mediaLoads)

        combine.followItem(show, true)
        assertTrue(podcast.opened.contains("follow:show:abc"))
    }

    @Test
    fun searchAppendsPodcastShelfOnlyWhenNalivyPodcastIsOn() = runTest {
        val meta = Base(listOf(Shelf.Lists.Tracks("songs", "Songs", emptyList())))
        val podcast = Base(listOf(Shelf.Lists.Items("podcast_shows", "Podcast", listOf(show))))
        val combine = combine(settings(), meta, Base(), podcast)
        assertEquals(listOf("songs", "podcast_shows"), searchIds(combine, "test"))
        assertEquals(listOf("test"), podcast.searchQueries)
        assertEquals(listOf("songs"), searchIds(combine, "  "))
        assertEquals(listOf("test"), podcast.searchQueries)
    }

    @Test
    fun searchHidesSpotifyPodcastsAndKeepsMusicAndNalivyPodcasts() = runTest {
        val spotifyShow = Album(id = "spotify:show:abc", title = "Show", type = Album.Type.Show)
        val spotifyEpisode = Track(id = "spotify:episode:1", title = "Ep", type = Track.Type.Podcast,
            album = Album("spotify:show:abc", "Show", type = Album.Type.Show))
        val spotifyPlaylistShow = Playlist(id = "spotify:show:xyz", title = "Show 2", isEditable = false)
        val meta = Base(listOf(
            Shelf.Lists.Tracks("songs", "Songs", listOf(
                Track("t1", "Song", artists = listOf(Artist("a", "A"))), spotifyEpisode)),
            Shelf.Lists.Items("podcasts", "Podcasts", listOf(spotifyShow, spotifyPlaylistShow)),
            Shelf.Lists.Items("albums", "Albums", listOf(Album("spotify:album:1", "Album")))
        ))
        val podcast = Base(listOf(Shelf.Lists.Items("podcast_shows", "Podcast", listOf(show))))
        val combine = combine(settings(), meta, Base(), podcast)
        val feed = combine.loadSearchFeed("test")
        val shelves = feed.getPagedData(feed.notSortTabs.firstOrNull()).pagedData.loadAll()
        assertEquals(listOf("songs", "albums", "podcast_shows"), shelves.map { it.id })
        assertEquals(listOf("t1"), (shelves[0] as Shelf.Lists.Tracks).list.map { it.id })
        val combineOff = combine(settings().apply { putBoolean(CombineExtension.KEY_PODCAST_HOME, false) }, meta, Base(), podcast)
        val filtered = combineOff.loadSearchFeed("test")
        val filteredShelves = filtered.getPagedData(filtered.notSortTabs.firstOrNull()).pagedData.loadAll()
        assertEquals(listOf("songs", "albums"), filteredShelves.map { it.id })
    }
}
