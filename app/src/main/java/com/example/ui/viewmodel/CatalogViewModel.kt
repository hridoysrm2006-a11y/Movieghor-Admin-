package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.unwrapFirestoreError
import com.example.data.repository.ContentRepository
import com.example.data.repository.StreamCheckResult
import com.example.data.repository.StreamingRepository
import com.example.domain.model.AnimeItem
import com.example.domain.model.EpisodeItem
import com.example.domain.model.Movie
import com.example.domain.model.SeasonItem
import com.example.domain.model.SeriesItem
import com.example.domain.model.StreamSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ContentQualityIssue(
    val contentType: String,
    val contentId: String,
    val title: String,
    val missingFields: List<String>,
    val severity: String
)

class CatalogViewModel(
    private val contentRepo: ContentRepository,
    private val streamingRepo: StreamingRepository
) : ViewModel() {

    val moviesState: StateFlow<UiState<List<Movie>>> = contentRepo.observeMovies()
        .map<List<Movie>, UiState<List<Movie>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            Log.w("CatalogVM", "Error observing movies", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load movies"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val seriesState: StateFlow<UiState<List<SeriesItem>>> = contentRepo.observeSeries()
        .map<List<SeriesItem>, UiState<List<SeriesItem>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load series"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val seasonsState: StateFlow<UiState<List<SeasonItem>>> = contentRepo.observeSeasons()
        .map<List<SeasonItem>, UiState<List<SeasonItem>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load seasons"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val episodesState: StateFlow<UiState<List<EpisodeItem>>> = contentRepo.observeEpisodes()
        .map<List<EpisodeItem>, UiState<List<EpisodeItem>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load episodes"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val animeState: StateFlow<UiState<List<AnimeItem>>> = contentRepo.observeAnime()
        .map<List<AnimeItem>, UiState<List<AnimeItem>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load anime"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val streamsState: StateFlow<UiState<List<StreamSource>>> = streamingRepo.observeStreamSources()
        .map<List<StreamSource>, UiState<List<StreamSource>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load stream sources"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private val _streamCheckResult = MutableStateFlow<Pair<String, StreamCheckResult>?>(null)
    val streamCheckResult: StateFlow<Pair<String, StreamCheckResult>?> = _streamCheckResult.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    fun clearFeedback() { _feedback.value = null }
    fun clearExport() { _exportedJson.value = null }

    fun saveMovie(movie: Movie) {
        viewModelScope.launch {
            contentRepo.saveMovie(movie)
                .onSuccess { _feedback.value = "Movie '${movie.title}' saved." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun updateMovieStatus(movieId: String, status: String) {
        viewModelScope.launch {
            contentRepo.updateMovieStatus(movieId, status)
                .onSuccess { _feedback.value = "Movie marked as $status." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun bulkUpdateMovies(movieIds: List<String>, status: String, featured: Boolean? = null) {
        viewModelScope.launch {
            contentRepo.bulkUpdateMovieFlags(movieIds, status, featured)
                .onSuccess { count -> _feedback.value = "Updated $count movies to $status." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun importMoviesJson(json: String) {
        viewModelScope.launch {
            contentRepo.importMoviesJson(json)
                .onSuccess { count -> _feedback.value = "Imported $count movies." }
                .onFailure { _feedback.value = "Import failed: ${it.localizedMessage}" }
        }
    }

    fun exportMovies(movies: List<Movie>) {
        _exportedJson.value = contentRepo.exportMoviesJson(movies)
    }

    fun deleteMoviePermanently(movieId: String) {
        viewModelScope.launch {
            contentRepo.deleteMoviePermanently(movieId)
                .onSuccess { _feedback.value = "Movie deleted permanently." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun saveSeries(series: SeriesItem) {
        viewModelScope.launch {
            contentRepo.saveSeries(series)
                .onSuccess { _feedback.value = "Series '${series.title}' saved." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun saveSeason(season: SeasonItem) {
        viewModelScope.launch {
            contentRepo.saveSeason(season)
                .onSuccess { _feedback.value = "Season ${season.seasonNumber} saved." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun saveEpisode(episode: EpisodeItem) {
        viewModelScope.launch {
            contentRepo.saveEpisode(episode)
                .onSuccess { _feedback.value = "Episode ${episode.episodeNumber} saved." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun saveAnime(anime: AnimeItem) {
        viewModelScope.launch {
            contentRepo.saveAnime(anime)
                .onSuccess { _feedback.value = "Anime '${anime.title}' saved." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun deleteCatalogDoc(collection: String, docId: String) {
        viewModelScope.launch {
            contentRepo.deleteCatalogDoc(collection, docId)
                .onSuccess { _feedback.value = "Deleted from $collection." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun saveStreamSource(source: StreamSource) {
        viewModelScope.launch {
            streamingRepo.saveStreamSource(source)
                .onSuccess { _feedback.value = "Stream source '${source.label}' saved." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun deleteStreamSource(sourceId: String) {
        viewModelScope.launch {
            streamingRepo.deleteStreamSource(sourceId)
                .onSuccess { _feedback.value = "Stream source deleted." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun checkStreamHealth(source: StreamSource) {
        viewModelScope.launch {
            _feedback.value = "Checking ${source.label}…"
            streamingRepo.checkStreamHealth(source)
                .onSuccess { result ->
                    _streamCheckResult.value = source.id to result
                    _feedback.value = "${source.label}: ${result.status.uppercase()} (${result.message})"
                }
                .onFailure { _feedback.value = "Health check error: ${it.localizedMessage}" }
        }
    }

    fun computeQualityIssues(
        movies: List<Movie>,
        series: List<SeriesItem>,
        episodes: List<EpisodeItem>,
        anime: List<AnimeItem>,
        streams: List<StreamSource>
    ): List<ContentQualityIssue> {
        val issues = mutableListOf<ContentQualityIssue>()
        val titleCounts = movies.groupingBy { it.title.trim().lowercase() }.eachCount()
        val streamsByContent = streams.groupBy { it.contentId }

        movies.filter { it.status != "deleted" }.forEach { m ->
            val missing = mutableListOf<String>()
            if (m.posterUrl.isBlank()) missing.add("Missing posterUrl")
            if (m.description.isBlank()) missing.add("Missing description")
            if (m.genres.isEmpty()) missing.add("No genres")
            if ((streamsByContent[m.id] ?: emptyList()).isEmpty()) missing.add("No stream source")
            if ((titleCounts[m.title.trim().lowercase()] ?: 0) > 1) missing.add("Duplicate title")
            if (missing.isNotEmpty()) {
                issues.add(
                    ContentQualityIssue(
                        contentType = "Movie",
                        contentId = m.id,
                        title = m.title,
                        missingFields = missing,
                        severity = if (missing.any { "stream" in it.lowercase() || "poster" in it.lowercase() }) "high" else "medium"
                    )
                )
            }
        }

        series.filter { it.status != "deleted" }.forEach { s ->
            val missing = mutableListOf<String>()
            if (s.posterUrl.isBlank()) missing.add("Missing posterUrl")
            if (s.description.isBlank()) missing.add("Missing description")
            val epCount = episodes.count { it.parentId == s.id }
            if (epCount == 0) missing.add("Incomplete series (0 episodes)")
            if (missing.isNotEmpty()) {
                issues.add(ContentQualityIssue("Series", s.id, s.title, missing, "high"))
            }
        }

        anime.filter { it.status != "deleted" }.forEach { a ->
            val missing = mutableListOf<String>()
            if (a.posterUrl.isBlank()) missing.add("Missing posterUrl")
            if (a.subtitleLanguages.isEmpty()) missing.add("Missing subtitle languages")
            if (a.audioLanguages.isEmpty()) missing.add("Missing audio track")
            if (missing.isNotEmpty()) {
                issues.add(ContentQualityIssue("Anime", a.id, a.title, missing, "medium"))
            }
        }

        return issues
    }
}
