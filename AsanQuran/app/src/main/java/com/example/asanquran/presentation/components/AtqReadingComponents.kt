package com.example.asanquran.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.asanquran.R
import com.example.asanquran.presentation.theme.AtqTheme
import com.example.asanquran.presentation.theme.Gold
import com.example.asanquran.presentation.theme.Green
import com.example.asanquran.presentation.theme.Paper

/** The four reading-surface components from the design system's `components/reading` folder. */

// ---------------------------------------------------------------- SurahListItem

@Composable
fun AtqSurahListItem(
    number: Int,
    name: String,
    nameArabic: String,
    meaning: String,
    ayahCount: Int,
    revelationLabel: String,
    ayahsSuffix: String,
    progress: Int? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AtqTheme.colors
    val type = AtqTheme.typography
    val spacing = AtqTheme.spacing

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = spacing.s7, vertical = spacing.s6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s6),
    ) {
        // number plate — 38dp is a component-intrinsic size, not a spacing step
        Box(
            Modifier
                .size(38.dp)
                .clip(AtqTheme.shapes.sm)
                .background(colors.surfaceAccentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Text(number.toString(), style = type.ref, color = colors.actionPrimary)
        }

        Column(Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.s4),
            ) {
                Text(
                    text = name,
                    style = type.heading.copy(fontSize = type.body.fontSize),
                    color = colors.textStrong,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // The kit's name span shrinks and the badge holds its size. Without
                    // `fill = false` the name would claim the row and squeeze the badge out.
                    modifier = Modifier.weight(1f, fill = false),
                )
                AtqBadge(
                    text = revelationLabel,
                    tone = if (revelationLabel.equals("Madani", true)) {
                        AtqBadgeTone.Gold
                    } else {
                        AtqBadgeTone.Neutral
                    },
                )
            }
            Text(
                text = "$meaning · $ayahCount $ayahsSuffix",
                style = type.bodySm,
                color = colors.textMuted,
                modifier = Modifier.padding(top = spacing.s1),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (progress != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = spacing.s4)
                        .height(spacing.borderRule)
                        .clip(AtqTheme.shapes.pill)
                        .background(Paper.p3),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress.coerceIn(0, 100) / 100f)
                            .height(spacing.borderRule)
                            .clip(AtqTheme.shapes.pill)
                            .background(colors.actionGold),
                    )
                }
            }
        }

        Text(
            text = nameArabic,
            style = type.arabic.copy(fontSize = type.title.fontSize.times(0.83f)),
            color = colors.textStrong,
        )
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(spacing.borderHair)
            .background(colors.ayahDivider),
    )
}

// ---------------------------------------------------------------- SurahHeader

/**
 * Ornamental surah opening. The only ornament the design system allows is the Bismillah
 * ligature U+FDFD set in Amiri Quran — no drawn artwork (`assets/README.md`).
 */
@Composable
fun AtqSurahHeader(
    name: String,
    nameArabic: String,
    caption: String,
    modifier: Modifier = Modifier,
    showBismillah: Boolean = true,
) {
    val colors = AtqTheme.colors
    val type = AtqTheme.typography
    val spacing = AtqTheme.spacing

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceGoldSoft)
            .padding(
                start = spacing.s7,
                end = spacing.s7,
                top = spacing.s9,
                bottom = spacing.s8,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = nameArabic,
            style = type.arabic.copy(
                fontSize = type.display.fontSize.times(0.83f),
                lineHeight = type.display.fontSize.times(1.25f),
            ),
            color = Green.g700,
            textAlign = TextAlign.Center,
        )
        Text(
            text = name,
            style = type.heading,
            color = colors.textStrong,
            modifier = Modifier.padding(top = spacing.s3),
        )
        Text(
            text = caption.uppercase(),
            style = type.ref,
            color = colors.textMuted,
            modifier = Modifier.padding(top = spacing.s3),
        )
        if (showBismillah) {
            Text(
                text = "﷽",
                style = type.quran.copy(fontSize = type.title.fontSize),
                color = colors.textArabic,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = spacing.s7),
            )
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(spacing.borderHair)
            .background(colors.borderGold),
    )
}

// ---------------------------------------------------------------- AyahBlock

@Composable
fun AtqAyahBlock(
    number: Int,
    arabic: String,
    urdu: String?,
    note: String? = null,
    bookmarked: Boolean = false,
    highlighted: Boolean = false,
    playing: Boolean = false,
    fontScale: Float = 1f,
    onPlay: () -> Unit,
    onBookmark: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AtqTheme.colors
    val type = AtqTheme.typography
    val spacing = AtqTheme.spacing
    val motion = AtqTheme.motion

    val background by animateColorAsState(
        targetValue = if (highlighted) colors.ayahHighlight else Color.Transparent,
        animationSpec = tween(motion.base, easing = motion.standard),
        label = "ayahHighlight",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(background)
            .padding(horizontal = spacing.s7, vertical = spacing.s8),
    ) {
        // row-reverse: the gold roundel sits to the right of the Arabic (RTL reading order)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.s6),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = arabic,
                style = type.quran.copy(
                    fontSize = type.quran.fontSize * fontScale,
                    lineHeight = type.quran.lineHeight * fontScale,
                ),
                color = colors.textArabic,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    .padding(top = spacing.s3)
                    .size(30.dp)
                    .clip(AtqTheme.shapes.pill)
                    .background(colors.ayahMarkerBg)
                    .border(spacing.borderHair, colors.borderGold, AtqTheme.shapes.pill),
                contentAlignment = Alignment.Center,
            ) {
                Text(number.toString(), style = type.ref, color = colors.ayahMarkerFg)
            }
        }

        if (!urdu.isNullOrBlank()) {
            Text(
                text = urdu,
                style = type.urdu.copy(
                    fontSize = type.urdu.fontSize * fontScale,
                    lineHeight = type.urdu.lineHeight * fontScale,
                ),
                color = colors.textUrdu,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.s6),
            )
        }

        if (!note.isNullOrBlank()) {
            // tafsir note: a gold rule on the right edge, because the text is RTL
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.s6),
            ) {
                Text(
                    text = note,
                    style = type.urduSm,
                    color = colors.textMuted,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = spacing.s6),
                )
                Box(
                    Modifier
                        .width(spacing.borderRule)
                        .heightIn(min = spacing.s8)
                        .background(colors.tafsirRule),
                )
            }
        }

        // Play / bookmark / share, in the kit's order. Play starts the recitation at this
        // ayah and the queue carries on through the rest of the surah from there.
        Row(
            modifier = Modifier.padding(top = spacing.s5),
            horizontalArrangement = Arrangement.spacedBy(spacing.s2),
        ) {
            AtqIconButton(
                icon = if (playing) R.drawable.ic_pause else R.drawable.ic_play_arrow,
                contentDescription = stringRes(
                    if (playing) R.string.atq_pause else R.string.atq_play,
                ),
                onClick = onPlay,
                tint = if (playing) colors.actionPrimary else colors.textMuted,
                small = true,
            )
            AtqIconButton(
                icon = R.drawable.ic_bookmark,
                contentDescription = stringRes(R.string.atq_bookmark_ayah),
                onClick = onBookmark,
                tint = if (bookmarked) colors.actionGold else colors.textMuted,
                small = true,
            )
            AtqIconButton(
                icon = R.drawable.ic_share,
                contentDescription = stringRes(R.string.atq_share_ayah),
                onClick = onShare,
                small = true,
            )
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(spacing.borderHair)
            .background(colors.ayahDivider),
    )
}

@Composable
private fun stringRes(id: Int): String = androidx.compose.ui.res.stringResource(id)

// ---------------------------------------------------------------- BookmarkCard

/**
 * A saved ayah. Same reading hierarchy as [AtqAyahBlock] — Arabic first, then the Urdu —
 * but on a card, with the reference and the row of actions the bookmarks list needs.
 */
@Composable
fun AtqBookmarkCard(
    reference: String,
    surahName: String,
    arabic: String,
    translation: String,
    note: String?,
    onOpen: () -> Unit,
    onNote: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AtqTheme.colors
    val type = AtqTheme.typography
    val spacing = AtqTheme.spacing

    AtqCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = reference,
                style = type.ref,
                color = colors.ayahMarkerFg,
                modifier = Modifier
                    .clip(AtqTheme.shapes.pill)
                    .background(colors.ayahMarkerBg)
                    .border(spacing.borderHair, colors.borderGold, AtqTheme.shapes.pill)
                    .padding(horizontal = spacing.s4, vertical = spacing.s2),
            )
            Spacer(Modifier.width(spacing.s4))
            Text(
                text = surahName,
                style = type.bodySm,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        Text(
            text = arabic,
            style = type.quranSm,
            color = colors.textArabic,
            textAlign = TextAlign.End,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = spacing.s5),
        )

        if (translation.isNotBlank()) {
            Text(
                text = translation,
                style = type.urduSm,
                color = colors.textUrdu,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.s4),
            )
        }

        if (!note.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.s5),
            ) {
                Text(
                    text = note,
                    style = type.urduSm,
                    color = colors.textMuted,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = spacing.s6),
                )
                Box(
                    Modifier
                        .width(spacing.borderRule)
                        .heightIn(min = spacing.s8)
                        .background(colors.tafsirRule),
                )
            }
        }

        Row(
            modifier = Modifier.padding(top = spacing.s5),
            horizontalArrangement = Arrangement.spacedBy(spacing.s2),
        ) {
            AtqIconButton(
                icon = R.drawable.ic_book_open,
                contentDescription = stringRes(R.string.atq_open),
                onClick = onOpen,
                small = true,
            )
            AtqIconButton(
                icon = R.drawable.ic_sticky_note,
                contentDescription = stringRes(R.string.atq_note),
                onClick = onNote,
                small = true,
            )
            AtqIconButton(
                icon = R.drawable.ic_share,
                contentDescription = stringRes(R.string.atq_share_ayah),
                onClick = onShare,
                small = true,
            )
            Spacer(Modifier.weight(1f))
            AtqIconButton(
                icon = R.drawable.ic_delete,
                contentDescription = stringRes(R.string.atq_delete),
                onClick = onDelete,
                tint = colors.dangerFg,
                small = true,
            )
        }
    }
}

// ---------------------------------------------------------------- AudioBar

@Composable
fun AtqAudioBar(
    title: String,
    qari: String,
    playing: Boolean,
    progress: Int,
    onToggle: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AtqTheme.colors
    val type = AtqTheme.typography
    val spacing = AtqTheme.spacing

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceInverse)
            .padding(horizontal = spacing.s6, vertical = spacing.s5),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.s5),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = type.bodySm.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                    color = colors.textOnDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = qari,
                    style = type.label,
                    color = colors.textOnDark.copy(alpha = 0.66f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AtqIconButton(
                icon = R.drawable.ic_skip_back,
                contentDescription = stringRes(R.string.atq_previous_ayah),
                onClick = onPrev,
                tint = colors.textOnDark.copy(alpha = 0.66f),
                small = true,
            )
            // the one gold control on the bar
            Box(
                Modifier
                    .size(spacing.controlHMd)
                    .clip(AtqTheme.shapes.pill)
                    .background(colors.actionGold)
                    .clickable(role = Role.Button, onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        if (playing) R.drawable.ic_pause else R.drawable.ic_play_arrow,
                    ),
                    contentDescription = stringRes(
                        if (playing) R.string.atq_pause else R.string.atq_play,
                    ),
                    tint = Green.g800,
                    modifier = Modifier.size(spacing.s6),
                )
            }
            AtqIconButton(
                icon = R.drawable.ic_skip_forward,
                contentDescription = stringRes(R.string.atq_next_ayah),
                onClick = onNext,
                tint = colors.textOnDark.copy(alpha = 0.66f),
                small = true,
            )
            AtqIconButton(
                icon = R.drawable.ic_close,
                contentDescription = stringRes(R.string.atq_stop_recitation),
                onClick = onClose,
                tint = colors.textOnDark.copy(alpha = 0.66f),
                small = true,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = spacing.s5)
                .height(spacing.borderRule)
                .clip(AtqTheme.shapes.pill)
                .background(colors.textOnDark.copy(alpha = 0.18f)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(progress.coerceIn(0, 100) / 100f)
                    .height(spacing.borderRule)
                    .clip(AtqTheme.shapes.pill)
                    .background(Gold.d200),
            )
        }
    }
    Spacer(Modifier.height(0.dp))
}
