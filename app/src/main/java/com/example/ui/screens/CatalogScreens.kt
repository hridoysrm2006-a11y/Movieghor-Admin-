package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.UiState
import com.example.domain.model.AnimeItem
import com.example.domain.model.EpisodeItem
import com.example.domain.model.Movie
import com.example.domain.model.SeasonItem
import com.example.domain.model.SeriesItem
import com.example.domain.model.StreamSource
import com.example.ui.components.AdminSectionHeader
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnterpriseCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.SearchAndFilterBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.viewmodel.ContentQualityIssue

@Composable
fun MoviesScreen(
    moviesState: UiState<List<Movie>>,
    exportedJson: String?,
    onSaveMovie: (Movie) -> Unit,
    onUpdateStatus: (String, String) -> Unit,
    onBulkUpdate: (List<String>, String, Boolean?) -> Unit,
    onImportJson: (String) -> Unit,
    onExportMovies: (List<Movie>) -> Unit,
    onClearExport: () -> Unit,
    onDeletePermanent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var editingMovie by remember { mutableStateOf<Movie?>(null) }
    var showBulkImport by remember { mutableStateOf(false) }
    var deleteConfirmId by remember { mutableStateOf<String?>(null) }
    val selectedIds = remember { mutableStateListOf<String>() }

    when (moviesState) {
        is UiState.Loading -> LoadingStateView("Loading movies catalog…")
        is UiState.Error -> ErrorStateCard(moviesState.message)
        is UiState.Success -> {
            val allMovies = moviesState.data
            val duplicates = allMovies.groupingBy { it.title.trim().lowercase() }.eachCount()
            val filtered = allMovies.filter { m ->
                val matchesQuery = query.isBlank() || m.title.contains(query, true) || m.genres.any { it.contains(query, true) } || m.imdbId.contains(query, true)
                val matchesFilter = when (filter) {
                    "all" -> m.status != "deleted"
                    "featured" -> m.featured && m.status != "deleted"
                    "trending" -> m.trending && m.status != "deleted"
                    "duplicates" -> (duplicates[m.title.trim().lowercase()] ?: 0) > 1
                    else -> m.status == filter
                }
                matchesQuery && matchesFilter
            }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AdminSectionHeader(
                        title = "Movie Catalog CMS",
                        subtitle = "${allMovies.size} total • Drafts, scheduled publishing, bulk import/export & duplicate checks",
                        actionLabel = "Add Movie",
                        actionIcon = Icons.Default.Add,
                        onActionClick = { editingMovie = Movie() }
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showBulkImport = true }) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bulk Import JSON")
                        }
                        OutlinedButton(onClick = { onExportMovies(filtered) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export (${filtered.size})")
                        }
                    }
                }

                item {
                    SearchAndFilterBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Search title, genre, IMDb ID…",
                        filterOptions = listOf("all", "published", "draft", "scheduled", "featured", "trending", "duplicates", "deleted"),
                        selectedFilter = filter,
                        onFilterSelected = { filter = it }
                    )
                }

                if (selectedIds.isNotEmpty()) {
                    item {
                        EnterpriseCard(borderColor = ElectricCyan) {
                            Text("${selectedIds.size} selected for bulk action", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    onBulkUpdate(selectedIds.toList(), "published", null)
                                    selectedIds.clear()
                                }) { Text("Publish All") }
                                OutlinedButton(onClick = {
                                    onBulkUpdate(selectedIds.toList(), "published", true)
                                    selectedIds.clear()
                                }) { Text("Mark Featured") }
                                TextButton(onClick = { selectedIds.clear() }) { Text("Clear") }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No matching movies",
                            description = "Create a movie entry or adjust your filters.",
                            icon = Icons.Default.Movie,
                            actionLabel = "Create Movie",
                            onAction = { editingMovie = Movie() }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { movie ->
                        val isDup = (duplicates[movie.title.trim().lowercase()] ?: 0) > 1
                        EnterpriseCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = selectedIds.contains(movie.id),
                                    onCheckedChange = { checked ->
                                        if (checked) selectedIds.add(movie.id) else selectedIds.remove(movie.id)
                                    }
                                )
                                if (movie.posterUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = movie.posterUrl,
                                        contentDescription = movie.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp, 78.dp)
                                            .clip(MaterialTheme.shapes.small)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(movie.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${movie.releaseYear} • ${movie.runtimeMinutes}m • ${movie.language} • ★ ${movie.imdbRating}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusBadge(movie.status)
                                        if (movie.featured) StatusBadge("featured")
                                        if (isDup) StatusBadge("duplicate")
                                    }
                                }
                                IconButton(onClick = { editingMovie = movie }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit ${movie.title}")
                                }
                                if (movie.status == "deleted") {
                                    IconButton(onClick = { onUpdateStatus(movie.id, "draft") }) {
                                        Icon(Icons.Default.Restore, contentDescription = "Restore movie", tint = EmeraldSuccess)
                                    }
                                    IconButton(onClick = { deleteConfirmId = movie.id }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete permanently", tint = RoseError)
                                    }
                                } else {
                                    IconButton(onClick = { onUpdateStatus(movie.id, "deleted") }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Move to trash", tint = AmberWarning)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingMovie?.let { movie ->
        MovieEditorDialog(
            initial = movie,
            onSave = {
                onSaveMovie(it)
                editingMovie = null
            },
            onDismiss = { editingMovie = null }
        )
    }

    if (showBulkImport) {
        var jsonInput by remember { mutableStateOf("[{\"title\":\"Inception\",\"releaseYear\":2010,\"runtimeMinutes\":148,\"language\":\"English\",\"genres\":[\"Sci-Fi\"],\"status\":\"draft\"}]") }
        AlertDialog(
            onDismissRequest = { showBulkImport = false },
            title = { Text("Bulk Import Movies (JSON)") },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    label = { Text("JSON Array of Movies") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onImportJson(jsonInput)
                    showBulkImport = false
                }) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkImport = false }) { Text("Cancel") }
            }
        )
    }

    exportedJson?.let { json ->
        AlertDialog(
            onDismissRequest = onClearExport,
            title = { Text("Exported Movie Catalog JSON") },
            text = {
                OutlinedTextField(
                    value = json,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().height(240.dp)
                )
            },
            confirmButton = {
                Button(onClick = onClearExport) { Text("Done") }
            }
        )
    }

    deleteConfirmId?.let { id ->
        ConfirmActionDialog(
            title = "Permanently Delete Movie?",
            message = "This removes the movie document permanently from Firestore (Super Admin only).",
            confirmLabel = "Delete Forever",
            isDestructive = true,
            onConfirm = {
                onDeletePermanent(id)
                deleteConfirmId = null
            },
            onDismiss = { deleteConfirmId = null }
        )
    }
}

@Composable
private fun MovieEditorDialog(
    initial: Movie,
    onSave: (Movie) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var originalTitle by remember { mutableStateOf(initial.originalTitle) }
    var description by remember { mutableStateOf(initial.description) }
    var posterUrl by remember { mutableStateOf(initial.posterUrl) }
    var backdropUrl by remember { mutableStateOf(initial.backdropUrl) }
    var yearStr by remember { mutableStateOf(initial.releaseYear.toString()) }
    var runtimeStr by remember { mutableStateOf(initial.runtimeMinutes.toString()) }
    var genresStr by remember { mutableStateOf(initial.genres.joinToString(", ")) }
    var language by remember { mutableStateOf(initial.language) }
    var country by remember { mutableStateOf(initial.country) }
    var director by remember { mutableStateOf(initial.director) }
    var castStr by remember { mutableStateOf(initial.cast.joinToString(", ")) }
    var imdbId by remember { mutableStateOf(initial.imdbId) }
    var tmdbId by remember { mutableStateOf(initial.tmdbId) }
    var ratingStr by remember { mutableStateOf(initial.imdbRating.toString()) }
    var ageRating by remember { mutableStateOf(initial.ageRating) }
    var warning by remember { mutableStateOf(initial.contentWarning) }
    var status by remember { mutableStateOf(initial.status) }
    var featured by remember { mutableStateOf(initial.featured) }
    var trending by remember { mutableStateOf(initial.trending) }
    var recommended by remember { mutableStateOf(initial.recommended) }
    var popular by remember { mutableStateOf(initial.popular) }
    var hidden by remember { mutableStateOf(initial.hidden) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Add Movie" else "Edit Movie") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true)
                OutlinedTextField(value = originalTitle, onValueChange = { originalTitle = it }, label = { Text("Original Title") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 3)
                OutlinedTextField(value = posterUrl, onValueChange = { posterUrl = it }, label = { Text("Poster URL") }, singleLine = true)
                OutlinedTextField(value = backdropUrl, onValueChange = { backdropUrl = it }, label = { Text("Backdrop URL") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = yearStr, onValueChange = { yearStr = it }, label = { Text("Year") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = runtimeStr, onValueChange = { runtimeStr = it }, label = { Text("Runtime (m)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = genresStr, onValueChange = { genresStr = it }, label = { Text("Genres (comma-separated)") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = director, onValueChange = { director = it }, label = { Text("Director") }, singleLine = true)
                OutlinedTextField(value = castStr, onValueChange = { castStr = it }, label = { Text("Cast (comma-separated)") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = imdbId, onValueChange = { imdbId = it }, label = { Text("IMDb ID") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = tmdbId, onValueChange = { tmdbId = it }, label = { Text("TMDB ID") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ratingStr, onValueChange = { ratingStr = it }, label = { Text("IMDb Rating") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ageRating, onValueChange = { ageRating = it }, label = { Text("Age Rating") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = warning, onValueChange = { warning = it }, label = { Text("Content Warning") })

                Text("Publishing Status", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("draft", "published", "scheduled").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Featured")
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Trending")
                    Switch(checked = trending, onCheckedChange = { trending = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Recommended")
                    Switch(checked = recommended, onCheckedChange = { recommended = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Popular / Hidden")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = popular, onCheckedChange = { popular = it })
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = hidden, onCheckedChange = { hidden = it })
                    }
                }

                validationError?.let { Text(it, color = RoseError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val yr = yearStr.toIntOrNull()
                val rt = runtimeStr.toIntOrNull()
                val rating = ratingStr.toDoubleOrNull() ?: 0.0
                if (title.isBlank()) {
                    validationError = "Movie title is required."
                    return@Button
                }
                if (yr == null || yr !in 1888..2100) {
                    validationError = "Enter a valid year (1888-2100)."
                    return@Button
                }
                if (rt == null || rt !in 0..1200) {
                    validationError = "Enter runtime between 0 and 1200 minutes."
                    return@Button
                }
                onSave(
                    initial.copy(
                        title = title.trim(),
                        originalTitle = originalTitle.trim(),
                        description = description.trim(),
                        posterUrl = posterUrl.trim(),
                        backdropUrl = backdropUrl.trim(),
                        releaseYear = yr,
                        runtimeMinutes = rt,
                        genres = genresStr.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        language = language.trim(),
                        country = country.trim(),
                        director = director.trim(),
                        cast = castStr.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        imdbId = imdbId.trim(),
                        tmdbId = tmdbId.trim(),
                        imdbRating = rating.coerceIn(0.0, 10.0),
                        ageRating = ageRating.trim(),
                        contentWarning = warning.trim(),
                        status = status,
                        featured = featured,
                        trending = trending,
                        recommended = recommended,
                        popular = popular,
                        hidden = hidden
                    )
                )
            }) { Text("Save Movie") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SeriesScreen(
    seriesState: UiState<List<SeriesItem>>,
    seasonsState: UiState<List<SeasonItem>>,
    episodesState: UiState<List<EpisodeItem>>,
    onSaveSeries: (SeriesItem) -> Unit,
    onSaveSeason: (SeasonItem) -> Unit,
    onSaveEpisode: (EpisodeItem) -> Unit,
    onDeleteDoc: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var editingSeries by remember { mutableStateOf<SeriesItem?>(null) }
    var selectedSeries by remember { mutableStateOf<SeriesItem?>(null) }
    var addingSeasonFor by remember { mutableStateOf<String?>(null) }
    var addingEpisodeFor by remember { mutableStateOf<String?>(null) }

    when (seriesState) {
        is UiState.Loading -> LoadingStateView("Loading series catalog…")
        is UiState.Error -> ErrorStateCard(seriesState.message)
        is UiState.Success -> {
            val seasons = (seasonsState as? UiState.Success)?.data ?: emptyList()
            val episodes = (episodesState as? UiState.Success)?.data ?: emptyList()
            val list = seriesState.data.filter { query.isBlank() || it.title.contains(query, true) }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AdminSectionHeader(
                        title = "Series, Seasons & Episodes",
                        subtitle = "${seriesState.data.size} series • ${seasons.size} seasons • ${episodes.size} episodes",
                        actionLabel = "Add Series",
                        actionIcon = Icons.Default.Add,
                        onActionClick = { editingSeries = SeriesItem() }
                    )
                }
                item {
                    SearchAndFilterBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Search series title…",
                        filterOptions = emptyList(),
                        selectedFilter = "",
                        onFilterSelected = {}
                    )
                }
                if (list.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Series Added",
                            description = "Create a series to manage seasons, episodes, trailers & auto-next settings.",
                            actionLabel = "Create Series",
                            onAction = { editingSeries = SeriesItem() }
                        )
                    }
                } else {
                    items(list, key = { it.id }) { s ->
                        val sSeasons = seasons.filter { it.parentId == s.id }
                        val sEps = episodes.filter { it.parentId == s.id }
                        EnterpriseCard(onClick = { selectedSeries = if (selectedSeries?.id == s.id) null else s }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${s.releaseYear} • ${sSeasons.size} seasons • ${sEps.size} episodes • Auto-Next: ${if (s.autoNextEpisode) "ON" else "OFF"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusBadge(s.status)
                                        StatusBadge(s.completionStatus)
                                    }
                                }
                                IconButton(onClick = { editingSeries = s }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit ${s.title}")
                                }
                                IconButton(onClick = { onDeleteDoc("series", s.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete ${s.title}", tint = RoseError)
                                }
                            }
                            if (selectedSeries?.id == s.id) {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { addingSeasonFor = s.id }) { Text("+ Season") }
                                    Button(onClick = { addingEpisodeFor = s.id }) { Text("+ Episode") }
                                }
                                if (sEps.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    sEps.sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber })).forEach { ep ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("S${ep.seasonNumber}E${ep.episodeNumber} — ${ep.title} (${ep.runtimeMinutes}m)", style = MaterialTheme.typography.bodySmall)
                                            StatusBadge(ep.status)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingSeries?.let { s ->
        var title by remember { mutableStateOf(s.title) }
        var desc by remember { mutableStateOf(s.description) }
        var trailer by remember { mutableStateOf(s.trailerUrl) }
        var completion by remember { mutableStateOf(s.completionStatus) }
        var status by remember { mutableStateOf(s.status) }
        var autoNext by remember { mutableStateOf(s.autoNextEpisode) }
        AlertDialog(
            onDismissRequest = { editingSeries = null },
            title = { Text(if (s.id.isBlank()) "Create Series" else "Edit Series") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Series Title *") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    OutlinedTextField(value = trailer, onValueChange = { trailer = it }, label = { Text("Trailer URL") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ongoing", "completed").forEach { c ->
                            FilterChip(selected = completion == c, onClick = { completion = c }, label = { Text(c) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("draft", "published", "scheduled").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Auto Next Episode")
                        Switch(checked = autoNext, onCheckedChange = { autoNext = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onSaveSeries(s.copy(title = title.trim(), description = desc.trim(), trailerUrl = trailer.trim(), completionStatus = completion, status = status, autoNextEpisode = autoNext))
                        editingSeries = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingSeries = null }) { Text("Cancel") } }
        )
    }

    addingSeasonFor?.let { parentId ->
        var num by remember { mutableStateOf("1") }
        var title by remember { mutableStateOf("Season 1") }
        AlertDialog(
            onDismissRequest = { addingSeasonFor = null },
            title = { Text("Add Season") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = num, onValueChange = { num = it }, label = { Text("Season Number") })
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Season Title") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveSeason(SeasonItem(parentId = parentId, seasonNumber = num.toIntOrNull() ?: 1, title = title.ifBlank { "Season $num" }))
                    addingSeasonFor = null
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { addingSeasonFor = null }) { Text("Cancel") } }
        )
    }

    addingEpisodeFor?.let { parentId ->
        var sNum by remember { mutableStateOf("1") }
        var eNum by remember { mutableStateOf("1") }
        var title by remember { mutableStateOf("") }
        var streamUrl by remember { mutableStateOf("") }
        var runtime by remember { mutableStateOf("45") }
        AlertDialog(
            onDismissRequest = { addingEpisodeFor = null },
            title = { Text("Add Episode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sNum, onValueChange = { sNum = it }, label = { Text("Season #") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = eNum, onValueChange = { eNum = it }, label = { Text("Episode #") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Episode Title *") })
                    OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it }, label = { Text("Stream Source URL") })
                    OutlinedTextField(value = runtime, onValueChange = { runtime = it }, label = { Text("Runtime (min)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onSaveEpisode(
                            EpisodeItem(
                                parentId = parentId,
                                seasonNumber = sNum.toIntOrNull() ?: 1,
                                episodeNumber = eNum.toIntOrNull() ?: 1,
                                title = title.trim(),
                                streamUrl = streamUrl.trim(),
                                runtimeMinutes = runtime.toIntOrNull() ?: 45,
                                status = "published"
                            )
                        )
                        addingEpisodeFor = null
                    }
                }) { Text("Add Episode") }
            },
            dismissButton = { TextButton(onClick = { addingEpisodeFor = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AnimeScreen(
    animeState: UiState<List<AnimeItem>>,
    onSaveAnime: (AnimeItem) -> Unit,
    onDeleteAnime: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var editing by remember { mutableStateOf<AnimeItem?>(null) }

    when (animeState) {
        is UiState.Loading -> LoadingStateView("Loading anime catalog…")
        is UiState.Error -> ErrorStateCard(animeState.message)
        is UiState.Success -> {
            val filtered = animeState.data.filter { a ->
                val matchesQ = query.isBlank() || a.title.contains(query, true)
                val matchesF = filter == "all" || a.audioClassification == filter || a.animeType == filter
                matchesQ && matchesF
            }
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AdminSectionHeader(
                        title = "Anime Catalog",
                        subtitle = "Anime series & movies • Japanese/Bangla/Hindi/English dub & subtitle tracking",
                        actionLabel = "Add Anime",
                        actionIcon = Icons.Default.Add,
                        onActionClick = { editing = AnimeItem() }
                    )
                }
                item {
                    SearchAndFilterBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Search anime title…",
                        filterOptions = listOf("all", "series", "movie", "subbed", "dubbed", "dual_audio"),
                        selectedFilter = filter,
                        onFilterSelected = { filter = it }
                    )
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Anime Entries",
                            description = "Add subbed, dubbed, or dual-audio anime series and movies.",
                            actionLabel = "Add Anime",
                            onAction = { editing = AnimeItem() }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { a ->
                        EnterpriseCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(a.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${a.animeType.uppercase()} • ${a.audioLanguages.joinToString("/")} • Subs: ${a.subtitleLanguages.joinToString("/")} • ${a.episodeCount} eps",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusBadge(a.status)
                                        StatusBadge(a.audioClassification)
                                        StatusBadge(a.completionStatus)
                                    }
                                }
                                IconButton(onClick = { editing = a }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit anime")
                                }
                                IconButton(onClick = { onDeleteAnime(a.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete anime", tint = RoseError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { a ->
        var title by remember { mutableStateOf(a.title) }
        var type by remember { mutableStateOf(a.animeType) }
        var audioClass by remember { mutableStateOf(a.audioClassification) }
        var audioLangs by remember { mutableStateOf(a.audioLanguages.joinToString(", ")) }
        var subLangs by remember { mutableStateOf(a.subtitleLanguages.joinToString(", ")) }
        var episodesCount by remember { mutableStateOf(a.episodeCount.toString()) }
        var completion by remember { mutableStateOf(a.completionStatus) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (a.id.isBlank()) "Add Anime" else "Edit Anime") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("series", "movie").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("subbed", "dubbed", "dual_audio").forEach { c ->
                            FilterChip(selected = audioClass == c, onClick = { audioClass = c }, label = { Text(c) })
                        }
                    }
                    OutlinedTextField(value = audioLangs, onValueChange = { audioLangs = it }, label = { Text("Audio (Japanese, Bangla, Hindi, English)") })
                    OutlinedTextField(value = subLangs, onValueChange = { subLangs = it }, label = { Text("Subtitles (English, Bangla)") })
                    OutlinedTextField(value = episodesCount, onValueChange = { episodesCount = it }, label = { Text("Episode Count") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ongoing", "completed").forEach { st ->
                            FilterChip(selected = completion == st, onClick = { completion = st }, label = { Text(st) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onSaveAnime(
                            a.copy(
                                title = title.trim(),
                                animeType = type,
                                audioClassification = audioClass,
                                audioLanguages = audioLangs.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                subtitleLanguages = subLangs.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                episodeCount = episodesCount.toIntOrNull() ?: 12,
                                completionStatus = completion,
                                status = "published"
                            )
                        )
                        editing = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ContentQualityScreen(
    movies: List<Movie>,
    series: List<SeriesItem>,
    episodes: List<EpisodeItem>,
    anime: List<AnimeItem>,
    streams: List<StreamSource>,
    issues: List<ContentQualityIssue>,
    modifier: Modifier = Modifier
) {
    val totalItems = (movies.size + series.size + anime.size).coerceAtLeast(1)
    val score = (((totalItems - issues.size).coerceAtLeast(0).toFloat() / totalItems) * 100).toInt()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Content Quality Control",
                subtitle = "Automated scanner for missing posters, descriptions, streams, subtitles & duplicates"
            )
        }
        item {
            EnterpriseCard(borderColor = if (score >= 85) EmeraldSuccess else AmberWarning) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Catalog Quality Score", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${issues.size} issues detected across ${movies.size} movies, ${series.size} series, ${anime.size} anime",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("$score%", style = MaterialTheme.typography.displaySmall, color = ElectricCyan)
                }
            }
        }
        if (issues.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "100% Quality Compliance",
                    description = "All current catalog entries have posters, descriptions, audio/subtitle metadata, and stream assignments.",
                    icon = Icons.Default.Checklist
                )
            }
        } else {
            items(issues, key = { "${it.contentType}_${it.contentId}" }) { issue ->
                EnterpriseCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${issue.contentType}: ${issue.title}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = issue.missingFields.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = RoseError
                            )
                        }
                        StatusBadge(issue.severity)
                    }
                }
            }
        }
    }
}
