package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.model.AnimeItem
import com.example.domain.model.EpisodeItem
import com.example.domain.model.Movie
import com.example.domain.model.SeasonItem
import com.example.domain.model.SeriesItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class ContentRepository(
    private val db: FirebaseFirestore,
    private val auditRepo: AdminAuthRepository,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Admin must sign in before accessing content catalog.")

    private fun <T> observeCollection(
        collection: String,
        clazz: Class<T>,
        sortSelector: (T) -> Long
    ): Flow<List<T>> = flow {
        val uid = requireUid()
        db.collection(collection)
            .snapshots()
            .map { snap ->
                snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending(sortSelector)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, collection)
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeMovies(): Flow<List<Movie>> =
        observeCollection("movies", Movie::class.java) { it.updatedAt?.seconds ?: 0L }

    fun observeSeries(): Flow<List<SeriesItem>> =
        observeCollection("series", SeriesItem::class.java) { it.updatedAt?.seconds ?: 0L }

    fun observeSeasons(): Flow<List<SeasonItem>> =
        observeCollection("seasons", SeasonItem::class.java) { it.seasonNumber.toLong() }

    fun observeEpisodes(): Flow<List<EpisodeItem>> =
        observeCollection("episodes", EpisodeItem::class.java) { it.episodeNumber.toLong() }

    fun observeAnime(): Flow<List<AnimeItem>> =
        observeCollection("anime", AnimeItem::class.java) { it.updatedAt?.seconds ?: 0L }

    suspend fun saveMovie(movie: Movie): Result<String> {
        val docRef = if (movie.id.isBlank()) db.collection("movies").document() else db.collection("movies").document(movie.id)
        val path = docRef.path
        return try {
            val uid = requireUid()
            require(movie.title.isNotBlank()) { "Movie title is required." }
            require(movie.releaseYear in 1888..2100) { "Release year must be between 1888 and 2100." }
            require(movie.runtimeMinutes in 0..1200) { "Runtime must be between 0 and 1200 minutes." }
            if (movie.id.isBlank()) {
                val payload = mapOf(
                    "title" to movie.title.trim(),
                    "originalTitle" to movie.originalTitle.trim(),
                    "description" to movie.description.trim(),
                    "posterUrl" to movie.posterUrl.trim(),
                    "backdropUrl" to movie.backdropUrl.trim(),
                    "thumbnailUrl" to movie.thumbnailUrl.trim(),
                    "releaseYear" to movie.releaseYear,
                    "runtimeMinutes" to movie.runtimeMinutes,
                    "genres" to movie.genres.take(15),
                    "language" to movie.language.trim(),
                    "country" to movie.country.trim(),
                    "director" to movie.director.trim(),
                    "producer" to movie.producer.trim(),
                    "cast" to movie.cast.take(30),
                    "imdbId" to movie.imdbId.trim(),
                    "tmdbId" to movie.tmdbId.trim(),
                    "imdbRating" to movie.imdbRating.coerceIn(0.0, 10.0),
                    "ageRating" to movie.ageRating.trim(),
                    "contentWarning" to movie.contentWarning.trim(),
                    "status" to movie.status,
                    "featured" to movie.featured,
                    "trending" to movie.trending,
                    "recommended" to movie.recommended,
                    "popular" to movie.popular,
                    "hidden" to movie.hidden,
                    "tags" to movie.tags.take(20),
                    "relatedMovieIds" to movie.relatedMovieIds.take(20),
                    "viewsCount" to movie.viewsCount,
                    "downloadsCount" to movie.downloadsCount,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                auditRepo.recordAuditLog("CREATE_MOVIE", "movies", docRef.id, newSummary = movie.title)
            } else {
                val payload = mapOf(
                    "title" to movie.title.trim(),
                    "originalTitle" to movie.originalTitle.trim(),
                    "description" to movie.description.trim(),
                    "posterUrl" to movie.posterUrl.trim(),
                    "backdropUrl" to movie.backdropUrl.trim(),
                    "thumbnailUrl" to movie.thumbnailUrl.trim(),
                    "releaseYear" to movie.releaseYear,
                    "runtimeMinutes" to movie.runtimeMinutes,
                    "genres" to movie.genres.take(15),
                    "language" to movie.language.trim(),
                    "country" to movie.country.trim(),
                    "director" to movie.director.trim(),
                    "producer" to movie.producer.trim(),
                    "cast" to movie.cast.take(30),
                    "imdbId" to movie.imdbId.trim(),
                    "tmdbId" to movie.tmdbId.trim(),
                    "imdbRating" to movie.imdbRating.coerceIn(0.0, 10.0),
                    "ageRating" to movie.ageRating.trim(),
                    "contentWarning" to movie.contentWarning.trim(),
                    "status" to movie.status,
                    "featured" to movie.featured,
                    "trending" to movie.trending,
                    "recommended" to movie.recommended,
                    "popular" to movie.popular,
                    "hidden" to movie.hidden,
                    "tags" to movie.tags.take(20),
                    "relatedMovieIds" to movie.relatedMovieIds.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(payload).await()
                auditRepo.recordAuditLog("UPDATE_MOVIE", "movies", docRef.id, newSummary = "${movie.title} (${movie.status})")
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (movie.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMovieStatus(movieId: String, status: String): Result<Unit> {
        val path = "movies/$movieId"
        return try {
            requireUid()
            db.document(path).update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())).await()
            auditRepo.recordAuditLog("STATUS_MOVIE_$status", "movies", movieId, newSummary = status)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun bulkUpdateMovieFlags(movieIds: List<String>, status: String, featured: Boolean? = null): Result<Int> {
        return try {
            requireUid()
            var count = 0
            val batch = db.batch()
            movieIds.take(50).forEach { id ->
                val updates = mutableMapOf<String, Any>(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (featured != null) updates["featured"] = featured
                batch.update(db.collection("movies").document(id), updates)
                count++
            }
            batch.commit().await()
            auditRepo.recordAuditLog("BULK_UPDATE_MOVIES", "movies", "batch_$count", newSummary = "status=$status")
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "movies")
            Result.failure(e)
        }
    }

    suspend fun importMoviesJson(jsonString: String): Result<Int> {
        return try {
            val uid = requireUid()
            val arr = JSONArray(jsonString)
            require(arr.length() in 1..50) { "Import JSON array must contain 1 to 50 movie objects." }
            var imported = 0
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val title = obj.optString("title").trim()
                if (title.isBlank()) continue
                val docRef = db.collection("movies").document()
                val genres = mutableListOf<String>()
                obj.optJSONArray("genres")?.let { gArr ->
                    for (g in 0 until minOf(gArr.length(), 15)) genres.add(gArr.optString(g))
                }
                val payload = mapOf(
                    "title" to title.take(200),
                    "description" to obj.optString("description", "Imported movie record").take(4000),
                    "posterUrl" to obj.optString("posterUrl", ""),
                    "releaseYear" to obj.optInt("releaseYear", 2025).coerceIn(1888, 2100),
                    "runtimeMinutes" to obj.optInt("runtimeMinutes", 120).coerceIn(0, 1200),
                    "genres" to genres,
                    "language" to obj.optString("language", "English"),
                    "country" to obj.optString("country", "USA"),
                    "status" to obj.optString("status", "draft").let { if (it in listOf("draft", "published", "scheduled")) it else "draft" },
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                imported++
            }
            auditRepo.recordAuditLog("BULK_IMPORT_MOVIES", "movies", "import_$imported", newSummary = "Imported $imported movies")
            Result.success(imported)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "movies")
            Result.failure(e)
        }
    }

    fun exportMoviesJson(movies: List<Movie>): String {
        val arr = JSONArray()
        movies.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("title", m.title)
                put("releaseYear", m.releaseYear)
                put("runtimeMinutes", m.runtimeMinutes)
                put("language", m.language)
                put("status", m.status)
                put("imdbRating", m.imdbRating)
                put("genres", JSONArray(m.genres))
            })
        }
        return arr.toString(2)
    }

    suspend fun deleteMoviePermanently(movieId: String): Result<Unit> {
        val path = "movies/$movieId"
        return try {
            requireUid()
            db.document(path).delete().await()
            auditRepo.recordAuditLog("DELETE_MOVIE_PERMANENT", "movies", movieId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSeries(series: SeriesItem): Result<String> {
        val docRef = if (series.id.isBlank()) db.collection("series").document() else db.collection("series").document(series.id)
        val path = docRef.path
        return try {
            val uid = requireUid()
            require(series.title.isNotBlank()) { "Series title is required." }
            if (series.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "title" to series.title.trim(),
                        "description" to series.description.trim(),
                        "posterUrl" to series.posterUrl.trim(),
                        "backdropUrl" to series.backdropUrl.trim(),
                        "trailerUrl" to series.trailerUrl.trim(),
                        "releaseYear" to series.releaseYear.coerceIn(1900, 2100),
                        "genres" to series.genres.take(15),
                        "language" to series.language.trim(),
                        "completionStatus" to series.completionStatus,
                        "autoNextEpisode" to series.autoNextEpisode,
                        "nextEpisodePreviewSeconds" to series.nextEpisodePreviewSeconds,
                        "status" to series.status,
                        "viewsCount" to series.viewsCount,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("CREATE_SERIES", "series", docRef.id, newSummary = series.title)
            } else {
                docRef.update(
                    mapOf(
                        "title" to series.title.trim(),
                        "description" to series.description.trim(),
                        "posterUrl" to series.posterUrl.trim(),
                        "backdropUrl" to series.backdropUrl.trim(),
                        "trailerUrl" to series.trailerUrl.trim(),
                        "releaseYear" to series.releaseYear.coerceIn(1900, 2100),
                        "genres" to series.genres.take(15),
                        "language" to series.language.trim(),
                        "completionStatus" to series.completionStatus,
                        "autoNextEpisode" to series.autoNextEpisode,
                        "nextEpisodePreviewSeconds" to series.nextEpisodePreviewSeconds,
                        "status" to series.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("UPDATE_SERIES", "series", docRef.id, newSummary = series.title)
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSeason(season: SeasonItem): Result<String> {
        val docRef = if (season.id.isBlank()) db.collection("seasons").document() else db.collection("seasons").document(season.id)
        return try {
            requireUid()
            require(season.parentId.isNotBlank() && season.title.isNotBlank()) { "Parent ID and season title are required." }
            if (season.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "parentId" to season.parentId,
                        "seasonNumber" to season.seasonNumber.coerceIn(0, 200),
                        "title" to season.title.trim(),
                        "posterUrl" to season.posterUrl.trim(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "seasonNumber" to season.seasonNumber.coerceIn(0, 200),
                        "title" to season.title.trim(),
                        "posterUrl" to season.posterUrl.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveEpisode(episode: EpisodeItem): Result<String> {
        val docRef = if (episode.id.isBlank()) db.collection("episodes").document() else db.collection("episodes").document(episode.id)
        return try {
            requireUid()
            require(episode.parentId.isNotBlank() && episode.title.isNotBlank()) { "Parent series/anime and episode title are required." }
            if (episode.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "parentId" to episode.parentId,
                        "seasonNumber" to episode.seasonNumber.coerceIn(0, 200),
                        "episodeNumber" to episode.episodeNumber.coerceIn(1, 5000),
                        "title" to episode.title.trim(),
                        "description" to episode.description.trim(),
                        "thumbnailUrl" to episode.thumbnailUrl.trim(),
                        "runtimeMinutes" to episode.runtimeMinutes.coerceIn(0, 600),
                        "releaseDate" to episode.releaseDate.trim(),
                        "streamUrl" to episode.streamUrl.trim(),
                        "status" to episode.status,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "seasonNumber" to episode.seasonNumber.coerceIn(0, 200),
                        "episodeNumber" to episode.episodeNumber.coerceIn(1, 5000),
                        "title" to episode.title.trim(),
                        "description" to episode.description.trim(),
                        "thumbnailUrl" to episode.thumbnailUrl.trim(),
                        "runtimeMinutes" to episode.runtimeMinutes.coerceIn(0, 600),
                        "releaseDate" to episode.releaseDate.trim(),
                        "streamUrl" to episode.streamUrl.trim(),
                        "status" to episode.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAnime(anime: AnimeItem): Result<String> {
        val docRef = if (anime.id.isBlank()) db.collection("anime").document() else db.collection("anime").document(anime.id)
        return try {
            val uid = requireUid()
            require(anime.title.isNotBlank()) { "Anime title is required." }
            if (anime.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "title" to anime.title.trim(),
                        "description" to anime.description.trim(),
                        "posterUrl" to anime.posterUrl.trim(),
                        "animeType" to anime.animeType,
                        "audioClassification" to anime.audioClassification,
                        "audioLanguages" to anime.audioLanguages.take(10),
                        "subtitleLanguages" to anime.subtitleLanguages.take(15),
                        "genres" to anime.genres.take(15),
                        "episodeCount" to anime.episodeCount,
                        "watchedProgressTracking" to anime.watchedProgressTracking,
                        "completionStatus" to anime.completionStatus,
                        "status" to anime.status,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("CREATE_ANIME", "anime", docRef.id, newSummary = anime.title)
            } else {
                docRef.update(
                    mapOf(
                        "title" to anime.title.trim(),
                        "description" to anime.description.trim(),
                        "posterUrl" to anime.posterUrl.trim(),
                        "animeType" to anime.animeType,
                        "audioClassification" to anime.audioClassification,
                        "audioLanguages" to anime.audioLanguages.take(10),
                        "subtitleLanguages" to anime.subtitleLanguages.take(15),
                        "genres" to anime.genres.take(15),
                        "episodeCount" to anime.episodeCount,
                        "watchedProgressTracking" to anime.watchedProgressTracking,
                        "completionStatus" to anime.completionStatus,
                        "status" to anime.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("UPDATE_ANIME", "anime", docRef.id, newSummary = anime.title)
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCatalogDoc(collection: String, docId: String): Result<Unit> {
        val path = "$collection/$docId"
        return try {
            requireUid()
            db.document(path).delete().await()
            auditRepo.recordAuditLog("DELETE_$collection", collection, docId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
