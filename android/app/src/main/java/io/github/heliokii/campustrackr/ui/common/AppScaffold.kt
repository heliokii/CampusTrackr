package io.github.heliokii.campustrackr.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.theme.AppMotion
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.Gutter
import io.github.heliokii.campustrackr.theme.LocalAppColors

/**
 * Screen frame with a large title that collapses into the 64dp bar on scroll.
 * The bar's hairline appears only while content is underneath it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    title: String,
    modifier: Modifier = Modifier,
    kicker: (@Composable () -> Unit)? = null,
    root: Boolean = false,
    canPop: Boolean = false,
    onPop: (() -> Unit)? = null,
    onHome: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    banner: (@Composable () -> Unit)? = null,
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    listItems: (LazyListScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalAppColors.current
    val keyboard = LocalSoftwareKeyboardController.current
    val showBack = onBack != null || (!root && canPop)

    val underBar by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }
    var headerHeightPx = remember { Int.MAX_VALUE }
    val collapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset >= headerHeightPx
        }
    }
    if (listState.isScrollInProgress) {
        keyboard?.hide()
    }

    val titleAlpha by animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = tween(durationMillis = AppMotion.duration(AppMotion.QuickMs), easing = AppMotion.HouseEasing),
        label = "barTitleAlpha",
    )

    Scaffold(
        modifier = modifier,
        containerColor = c.page,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            AppHeader(
                onHome = onHome,
                onBack = if (showBack) { { (onBack ?: onPop)?.invoke() } } else null,
                title = if (root || !showBack) null else {
                    {
                        Text(
                            text = title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = AppType.barTitle.copy(color = c.ink),
                            modifier = Modifier
                                .alpha(titleAlpha)
                                .clearAndSetSemantics { },
                        )
                    }
                },
                underBar = underBar,
                actions = actions,
            )
        },
    ) { innerPadding ->
        val scrollBody: @Composable () -> Unit = {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 48.dp),
            ) {
                item(key = "header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                if (coords.size.height > 0) headerHeightPx = coords.size.height
                            },
                    ) {
                        banner?.invoke()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = Gutter, top = 24.dp, end = Gutter),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            kicker?.invoke()
                            Text(
                                text = title,
                                style = AppType.pageTitle.copy(color = c.ink),
                                modifier = Modifier.semantics { heading() },
                            )
                        }
                    }
                }
                item(key = "body") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = Gutter, top = 16.dp, end = Gutter),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        content = content,
                    )
                }
                if (listItems != null) {
                    item(key = "list_gap") { Spacer(modifier = Modifier.height(20.dp)) }
                    listItems()
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (onRefresh != null) {
                val ptrState = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    state = ptrState,
                    indicator = {
                        PullToRefreshDefaults.Indicator(
                            state = ptrState,
                            isRefreshing = isRefreshing,
                            containerColor = c.page,
                            color = c.ink,
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    },
                ) {
                    scrollBody()
                }
            } else {
                scrollBody()
            }
        }
    }
}

/** The 64dp bar: back when given, the wordmark (or a collapsed title) and the actions. */
@Composable
fun AppHeader(
    onHome: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    underBar: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = LocalAppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(c.page)
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(64.dp)
            .drawBehind {
                if (underBar) {
                    drawLine(
                        color = c.line,
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
            .padding(start = if (onBack != null) 4.dp else Gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    painter = painterResource(LucideR.drawable.lucide_ic_arrow_left),
                    contentDescription = "Back",
                    tint = c.ink,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (title != null) {
                title()
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(AppRadius.md))
                        .clickable(enabled = onHome != null, role = Role.Button) { onHome?.invoke() }
                        .semantics { contentDescription = "CampusTrackr home" }
                        .padding(vertical = 12.dp),
                ) {
                    Box(modifier = Modifier.clearAndSetSemantics { }) {
                        Wordmark()
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}
