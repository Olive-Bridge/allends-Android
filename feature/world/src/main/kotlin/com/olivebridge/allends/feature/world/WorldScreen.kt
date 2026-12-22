package com.olivebridge.allends.feature.world

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.olivebridge.allends.core.countryprofile.UnreachedDefinition
import com.olivebridge.allends.core.countryprofile.countryName
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.countryprofile.indexKeys
import com.olivebridge.allends.core.countryprofile.joshuaProjectCredit
import com.olivebridge.allends.core.countryprofile.locale
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppBottomSheet
import com.olivebridge.allends.core.designsystem.AppOfflineView
import com.olivebridge.allends.core.designsystem.AppScreenHeader
import com.olivebridge.allends.core.designsystem.AppSearchField
import com.olivebridge.allends.core.designsystem.AppSkeleton
import com.olivebridge.allends.core.designsystem.AppTextButton
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.domain.Continent
import com.olivebridge.allends.core.domain.CountrySummary
import com.olivebridge.allends.core.domain.WorldStats
import com.olivebridge.allends.feature.world.WorldUiState.Content
import kotlinx.coroutines.launch

/** 세계 현황, 검색, 대륙 탭, 고정한 나라, 색인별 나라 목록. */
@Composable
fun WorldScreen(viewModel: WorldViewModel, onOpenCountry: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.load()
        onStopOrDispose {}
    }

    val language = currentAppLanguage
    val query = rememberTextFieldState()
    var continent by rememberSaveable { mutableStateOf<Continent?>(null) }
    val countries = (state.countries as? Content.Loaded)?.value.orEmpty()
    val named = remember(countries, language) { sortedByName(countries, language) { countryName(it, language.locale) } }
    val keys = remember(language) { language.indexKeys }
    val term = query.text.toString()
    val list = remember(named, keys, continent, term, state.pinned) {
        worldList(named, keys, continent, term, state.pinned)
    }

    var isEditing by rememberSaveable { mutableStateOf(false) }
    val canReorder = list.pinned.size >= 2
    // 고정한 나라가 하나만 보이면 완료 버튼이 사라지므로 편집도 끝낸다.
    LaunchedEffect(canReorder) { if (!canReorder) isEditing = false }

    var isShowingDefinition by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isDragged) { if (isDragged) focusManager.clearFocus() }

    // 키보드가 결과를 가리지 않게 검색을 시작하면 검색창을 맨 위로 올린다.
    val isSearching = term.isNotBlank()
    LaunchedEffect(isSearching) { if (isSearching) listState.animateScrollToItem(FILTERS_INDEX) }

    val margin = Spacing.screenHorizontal
    val rowPadding = Modifier.padding(start = margin, end = CardEnd)
    val pins = rememberPinnedRows(list.pinned, listState, viewModel::reorder)

    Box(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        LazyColumn(Modifier.fillMaxSize(), listState) {
            item("header") {
                Column(
                    Modifier.padding(start = margin, top = Spacing.sm, end = margin),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg),
                ) {
                    AppScreenHeader(
                        stringResource(R.string.world_title),
                        countries.size.takeIf { it > 0 }?.let {
                            pluralStringResource(R.plurals.world_country_count, it, it)
                        },
                    )
                    Summary(state.stats, onRetry = viewModel::load, onShowDefinition = { isShowingDefinition = true })
                }
            }
            item("filters") {
                Column(
                    Modifier.padding(start = margin, top = Spacing.lg, end = margin),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg),
                ) {
                    AppSearchField(query, stringResource(R.string.world_search))
                    ContinentTabs(continent, onSelect = { continent = it })
                    ListTitle(continent, countries, resultCount = list.count.takeIf { isSearching })
                }
            }
            if (list.pinned.isNotEmpty()) {
                item("pinned") {
                    PinnedTitle(canReorder, isEditing, onToggleEditing = { isEditing = !isEditing }, rowPadding)
                }
                pinnedRows(pins, isEditing && canReorder, onOpenCountry, viewModel::togglePin, rowPadding)
            }
            list.sections.forEach { section ->
                item(section.key) { SectionTitle(section.key, rowPadding) }
                itemsIndexed(section.countries, key = { _, it -> it.iso2 }) { index, country ->
                    val isLast = index == section.countries.lastIndex
                    CountryRow(
                        country,
                        isPinned = false,
                        rowShape(isFirst = index == 0, isLast),
                        hasDivider = !isLast,
                        onOpen = { onOpenCountry(country.iso2) },
                        onTogglePin = { viewModel.togglePin(country.iso2) },
                        rowPadding,
                    )
                }
            }
            listStatus(state.countries, isEmpty = list.count == 0, onRetry = viewModel::load, rowPadding)
            item("footer") {
                Text(
                    joshuaProjectCredit(stringResource(R.string.world_continent_source)),
                    Modifier.padding(horizontal = margin, vertical = Spacing.lg),
                    color = AllEndsTheme.colors.textSecondary,
                    style = AppTypography.footnote,
                )
            }
        }
        IndexBar(
            listState,
            keys,
            remember(list) { list.sections.mapTo(mutableSetOf()) { it.key } },
            onSelect = { key -> scope.launch { listState.animateScrollToItem(list.positionOf(key)) } },
            Modifier.align(Alignment.TopEnd).padding(end = Spacing.sm),
        )
    }

    if (isShowingDefinition) {
        AppBottomSheet(onDismiss = { isShowingDefinition = false }) { close -> UnreachedDefinition(close) }
    }
}

/** 색인 키의 제목이 목록에서 몇 번째인지. */
internal fun WorldList.positionOf(key: String): Int {
    val pinnedItems = if (pinned.isEmpty()) 0 else pinned.size + 1
    return FILTERS_INDEX + 1 + pinnedItems + sections.takeWhile { it.key != key }.sumOf { it.countries.size + 1 }
}

@Composable
private fun Summary(stats: Content<WorldStats>, onRetry: () -> Unit, onShowDefinition: () -> Unit) {
    when (stats) {
        Content.Loading -> {
            val label = stringResource(R.string.world_stats_loading)
            AppSkeleton(200.dp, Modifier.semantics { contentDescription = label }, Radius.lg)
        }

        is Content.Loaded -> WorldSummaryCard(stats.value, onShowDefinition)

        Content.Failed -> Row(
            Modifier
                .fillMaxWidth()
                .background(AllEndsTheme.colors.surface, RoundedCornerShape(Radius.lg))
                .padding(Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.world_stats_failed),
                Modifier.weight(1f),
                color = AllEndsTheme.colors.textSecondary,
                style = AppTypography.bodyMedium,
            )
            AppTextButton(stringResource(R.string.world_retry), onRetry)
        }
    }
}

/** 고른 대륙과 나라 수. 검색 중이면 찾은 나라 수를 쓴다. */
@Composable
private fun ListTitle(continent: Continent?, countries: List<CountrySummary>, resultCount: Int?) {
    val color = AllEndsTheme.colors.textSecondary
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            continentTitle(continent),
            Modifier.weight(1f),
            color = color,
            fontWeight = FontWeight.Bold,
            style = AppTypography.bodySmall,
        )
        if (countries.isNotEmpty()) {
            val count = resultCount ?: countries.count { continent == null || it.continent == continent }
            val text = if (resultCount != null) R.plurals.world_result_count else R.plurals.world_count
            Text(pluralStringResource(text, count, count), color = color, style = AppTypography.bodySmall)
        }
    }
}

@Composable
private fun SectionTitle(key: String, modifier: Modifier) {
    Text(
        key,
        modifier.padding(start = Spacing.xs, top = Spacing.md, bottom = Spacing.sm).semantics { heading() },
        color = AllEndsTheme.colors.textSecondary,
        fontWeight = FontWeight.Bold,
        style = AppTypography.caption,
    )
}

/** 나라 목록을 아직 보일 수 없을 때의 안내. */
private fun LazyListScope.listStatus(
    countries: Content<List<CountrySummary>>,
    isEmpty: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    when (countries) {
        Content.Loading -> item("loading") {
            Box(modifier.fillMaxWidth().padding(vertical = Spacing.lg), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AllEndsTheme.colors.accent)
            }
        }

        Content.Failed -> item("failed") { AppOfflineView(onRetry, modifier.fillParentMaxHeight(FAILED_HEIGHT)) }

        is Content.Loaded -> if (isEmpty) {
            item("empty") {
                Text(
                    stringResource(R.string.world_no_results),
                    modifier
                        .padding(top = Spacing.md)
                        .fillMaxWidth()
                        .background(AllEndsTheme.colors.surface, RoundedCornerShape(Radius.md))
                        .padding(vertical = Spacing.lg),
                    color = AllEndsTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    style = AppTypography.bodyMedium,
                )
            }
        }
    }
}

/** 검색창과 대륙 탭이 있는 항목의 자리. 0 은 제목과 세계 현황이다. */
internal const val FILTERS_INDEX = 1

/** 카드 오른쪽에 색인과 양쪽 여백을 둘 자리. */
private val CardEnd: Dp = IndexBarWidth + Spacing.sm + Spacing.xs

/** 안내가 스크롤 없이 들어가는 높이(화면에 대한 비율). */
private const val FAILED_HEIGHT = 0.6f
