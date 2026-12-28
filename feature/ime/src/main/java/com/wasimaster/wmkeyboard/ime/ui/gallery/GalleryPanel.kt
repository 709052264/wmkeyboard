package com.wasimaster.wmkeyboard.ime.ui.gallery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.ui.frostGlass
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.Sort
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ExpandMore
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FileOpen
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.MoreVert
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PhotoLibrary
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Search
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Settings
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.UnfoldLess
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.UnfoldMore
import com.wasimaster.wmkeyboard.core.media.gallery.AlbumKind
import com.wasimaster.wmkeyboard.core.media.gallery.AlbumSort
import com.wasimaster.wmkeyboard.core.media.gallery.GalleryAlbum
import com.wasimaster.wmkeyboard.core.media.gallery.GalleryFilter
import com.wasimaster.wmkeyboard.core.media.gallery.GalleryStore
import com.wasimaster.wmkeyboard.core.settings.GalleryCaption
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.PermissionBars
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.gallery.GalleryAction
import com.wasimaster.wmkeyboard.ime.gallery.GalleryCallbacks
import com.wasimaster.wmkeyboard.ime.gallery.GalleryNotice
import com.wasimaster.wmkeyboard.ime.gallery.GalleryTextField
import com.wasimaster.wmkeyboard.ime.gallery.GalleryUi
import com.wasimaster.wmkeyboard.ime.gallery.immich.ImmichLibrary
import com.wasimaster.wmkeyboard.ime.ui.FullBleedTool
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.PanelFocusTarget
import com.wasimaster.wmkeyboard.ime.ui.ToolPanelChip
import com.wasimaster.wmkeyboard.ime.ui.cardShape
import com.wasimaster.wmkeyboard.ime.ui.chipBorder
import com.wasimaster.wmkeyboard.ime.ui.clock.EmptyState
import com.wasimaster.wmkeyboard.ime.ui.clock.PillButton
import com.wasimaster.wmkeyboard.ime.ui.clock.clockChip
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelField
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderButton
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderChips
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderGap
import com.wasimaster.wmkeyboard.ime.ui.kit.panelHeaderField
import com.wasimaster.wmkeyboard.ime.ui.kit.panelTabHeight

private fun motion(state: KeyboardUiState, ms: Int): Int = if (state.settings.reduceMotion) 0 else ms

/** The header: the album picker, the kind filter, and the sheet's own buttons. */
@Composable
private fun RowScope.Header(
    state: KeyboardUiState,
    ui: GalleryUi,
    act: (GalleryAction) -> Unit,
    onSort: () -> Unit,
    onMore: () -> Unit,
) {
    PanelHeaderChips {
        val query = ui.headerQuery
        // Beside the album list's own search it still closes the list.
        if (query == null || ui.albumsOpen) AlbumChip(ui.album, ui.albumsOpen) { act(GalleryAction.ToggleAlbums) }
        if (query != null) {
            // The query stays up top while its results are shown: a tap
            // types into it again, the cross gives back what was there.
            SearchChip(query, onClick = { act(GalleryAction.SearchFocus) }) { act(GalleryAction.ClearSearch) }
        }
        if (ui.showsFilters) FilterChips(ui, act)
    }
    if (ui.canSearch && ui.headerQuery == null) {
        PanelHeaderButton(
            Icons.Outlined.Search,
            stringResource(if (ui.albumsOpen) R.string.ime_gallery_search_albums_desc else R.string.ime_gallery_search_desc),
            focused = state.focusedIndex(FocusRegion.SEARCH) != null,
        ) { act(GalleryAction.SearchFocus) }
        PanelHeaderGap()
    }
    if (ui.canSortAlbums) {
        PanelHeaderButton(
            Icons.AutoMirrored.Outlined.Sort,
            stringResource(R.string.ime_gallery_sort_desc),
            focused = state.focusedIndex(FocusRegion.ACTIONS) != null,
            onClick = onSort,
        )
        PanelHeaderGap()
    }
    PanelHeaderButton(
        if (ui.expanded) Icons.Outlined.UnfoldLess else Icons.Outlined.UnfoldMore,
        stringResource(if (ui.expanded) R.string.ime_gallery_collapse_desc else R.string.ime_gallery_expand_desc),
    ) { act(GalleryAction.ToggleExpanded) }
    PanelHeaderGap()
    PanelHeaderButton(Icons.Outlined.MoreVert, stringResource(R.string.ime_gallery_more_desc)) { onMore() }
}

@Composable
private fun FilterChips(ui: GalleryUi, act: (GalleryAction) -> Unit) {
    GalleryFilter.entries.forEach { f ->
        if (f == GalleryFilter.VIDEOS && !ui.albums.any { it.kind == AlbumKind.VIDEOS }) return@forEach
        ToolPanelChip(stringResource(filterLabel(f)), selected = ui.filter == f) { act(GalleryAction.SetFilter(f)) }
    }
}

/**
 * While the caption or the search has the keys, the header is the box and a
 * Done. [pending]: a search is still being answered.
 */
@Composable
private fun RowScope.TypingHeader(text: String, placeholder: String, act: (GalleryAction) -> Unit, pending: Boolean = false) {
    val kb = LocalKbTheme.current
    PanelField(
        query = text,
        placeholder = placeholder,
        active = true,
        textColor = kb.suggestionText,
        placeholderColor = kb.secondaryText,
        modifier = panelHeaderField(),
    ) {
        if (pending) {
            CircularProgressIndicator(
                Modifier.padding(start = 6.dp).size(14.dp),
                color = kb.secondaryText,
                strokeWidth = 1.5.dp,
            )
        }
    }
    ToolPanelChip(stringResource(R.string.ime_gallery_done), selected = true) { act(GalleryAction.TextDone) }
    PanelHeaderGap()
}

/** A search's query, in place of the album and the filters, with a cross to end it. */
@Composable
private fun SearchChip(query: String, onClick: () -> Unit, onClear: () -> Unit) {
    val kb = LocalKbTheme.current
    Row(
        Modifier
            .clockChip(selected = true)
            .clickable(onClick = onClick)
            .heightIn(min = panelTabHeight())
            .padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = kb.chipActiveText, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            query,
            color = kb.chipActiveText,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 180.dp),
        )
        Spacer(Modifier.width(2.dp))
        Icon(
            Icons.Outlined.Close,
            contentDescription = stringResource(R.string.ime_gallery_search_clear_desc),
            tint = kb.chipActiveText,
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onClear)
                .padding(5.dp),
        )
    }
}

@Composable
private fun AlbumChip(album: GalleryAlbum, open: Boolean, onClick: () -> Unit) {
    val kb = LocalKbTheme.current
    Row(
        Modifier
            .clockChip(selected = open)
            .clickable(onClick = onClick)
            .heightIn(min = panelTabHeight())
            .padding(start = 6.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val cover = album.cover
        if (cover != null) {
            AsyncImage(
                model = MediaThumb(cover, album.coverIsVideo, COVER_PX),
                contentDescription = null,
                imageLoader = rememberGalleryImageLoader(),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)),
            )
            Spacer(Modifier.width(6.dp))
        }
        val fg = if (open) kb.chipActiveText else kb.chipText
        Text(albumName(album), color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Icon(Icons.Outlined.ExpandMore, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
    }
}

@Composable
internal fun albumName(album: GalleryAlbum): String = when (album.kind) {
    AlbumKind.RECENTS -> stringResource(R.string.ime_gallery_album_recents)
    AlbumKind.FAVORITES -> stringResource(R.string.ime_gallery_album_favorites)
    AlbumKind.VIDEOS -> stringResource(R.string.ime_gallery_album_videos)
    AlbumKind.GIFS -> stringResource(R.string.ime_gallery_album_gifs)
    AlbumKind.SCREENSHOTS -> stringResource(R.string.ime_gallery_album_screenshots)
    AlbumKind.CAMERA -> stringResource(R.string.ime_gallery_album_camera)
    AlbumKind.SENT -> stringResource(R.string.ime_gallery_album_sent)
    AlbumKind.BUCKET -> album.name?.ifBlank { null } ?: stringResource(R.string.ime_gallery_album_unnamed)
    AlbumKind.IMMICH -> stringResource(R.string.ime_gallery_album_immich)
    AlbumKind.IMMICH_ALBUM -> album.name?.ifBlank { null } ?: stringResource(R.string.ime_gallery_album_unnamed)
}

private fun filterLabel(f: GalleryFilter): Int = when (f) {
    GalleryFilter.ALL -> R.string.ime_gallery_filter_all
    GalleryFilter.PHOTOS -> R.string.ime_gallery_filter_photos
    GalleryFilter.VIDEOS -> R.string.ime_gallery_filter_videos
    GalleryFilter.GIFS -> R.string.ime_gallery_filter_gifs
}

/** The picture under a held finger, big, until it lifts. */
@Composable
private fun Peek(item: com.wasimaster.wmkeyboard.core.media.gallery.GalleryItem) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = if (item.isVideo) MediaThumb(item.uri, true, PEEK_PX) else item.uri,
            contentDescription = null,
            imageLoader = rememberGalleryImageLoader(),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().padding(16.dp).clip(RoundedCornerShape(14.dp)),
        )
        if (item.isVideo) PhotoPill(durationText(item.durationMs), Modifier.align(Alignment.BottomCenter).padding(24.dp))
    }
}

private const val COVER_PX = 96
private const val PEEK_PX = 720
