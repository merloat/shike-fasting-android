package com.shike.fasting.ui.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shike.fasting.core.di.AppContainer
import com.shike.fasting.data.local.QuickPrefsSnapshot
import com.shike.fasting.data.local.entity.HealthArticleEntity
import com.shike.fasting.data.seed.KnowledgeContentSeed
import com.shike.fasting.designSystem.components.ArticleEditorialArtwork
import com.shike.fasting.designSystem.components.ConnectedSegmentedGroup
import com.shike.fasting.designSystem.theme.ShikeThemeDefaults
import com.shike.fasting.ui.shared.MainTabsUiState
import kotlinx.coroutines.launch

private enum class LearnTab(val label: String) {
    ALL("全部文章"),
    BOOKMARKS("我的收藏"),
    HISTORY("阅读历史")
}

@Composable
fun LearnScreen(
    sharedState: MainTabsUiState,
    onOpenArticle: (String) -> Unit
) {
    val articles = sharedState.articles
    val bookmarkMap = sharedState.bookmarkByArticleId
    val ext = ShikeThemeDefaults.extendedColors

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("全部") }
    var activeTab by remember { mutableStateOf(LearnTab.ALL) }

    val filtered = remember(articles, bookmarkMap, searchQuery, selectedCategory, activeTab) {
        articles.filter { a ->
            val bm = bookmarkMap[a.id]
            val tabMatch = when (activeTab) {
                LearnTab.ALL -> true
                LearnTab.BOOKMARKS -> bm?.isBookmarked == true
                LearnTab.HISTORY -> bm?.lastReadAtMillis != null
            }
            val catMatch = selectedCategory == "全部" || a.category == selectedCategory
            val q = searchQuery.trim()
            val queryMatch = q.isEmpty() ||
                a.title.contains(q, ignoreCase = true) ||
                a.summary.contains(q, ignoreCase = true) ||
                a.category.contains(q, ignoreCase = true) ||
                a.bodyText.contains(q, ignoreCase = true)
            tabMatch && catMatch && queryMatch
        }.let { list ->
            if (activeTab == LearnTab.HISTORY) {
                list.sortedByDescending { bookmarkMap[it.id]?.lastReadAtMillis ?: 0L }
            } else list
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("健康知识中心", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "内置 20 篇离线科学科普，参考 Johns Hopkins、Mayo Clinic、NHS 与 NIH 权威资料。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("搜索：黑咖啡、糖原、头晕、聚餐…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "清除搜索")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            ConnectedSegmentedGroup(
                items = LearnTab.entries,
                selectedItem = activeTab,
                itemLabel = { it.label },
                onSelect = { activeTab = it }
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(KnowledgeContentSeed.categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (activeTab) {
                            LearnTab.BOOKMARKS -> "你还没有收藏文章，阅读时点击右上角书签即可收藏。"
                            LearnTab.HISTORY -> "还没有阅读记录，挑选一篇感兴趣的科普开始阅读吧。"
                            LearnTab.ALL -> "没有找到匹配的文章，试试更换关键词或分类。"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { article ->
                val isBookmarked = bookmarkMap[article.id]?.isBookmarked == true
                ArticleEditorialCard(
                    article = article,
                    isBookmarked = isBookmarked,
                    tintContainer = if (article.category == "安全与注意事项") ext.calmCautionContainer
                    else if (article.category == "饮水知识") ext.waterContainer.copy(alpha = 0.72f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    onClick = { onOpenArticle(article.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun ArticleEditorialCard(
    article: HealthArticleEntity,
    isBookmarked: Boolean,
    tintContainer: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = tintContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArticleEditorialArtwork(
                artworkKey = article.artworkKey,
                size = 66.dp,
                primaryTint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "${article.category} · ${article.readTimeMinutes} 分钟",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (isBookmarked) {
                        Icon(
                            Icons.Rounded.Bookmark,
                            contentDescription = "已收藏",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    article.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    article.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ArticleDetailScreen(
    articleId: String,
    container: AppContainer,
    onBack: () -> Unit,
    onOpenRelated: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val allArticles by container.knowledgeRepository.articlesFlow.collectAsState(initial = emptyList())
    val bookmarks by container.knowledgeRepository.bookmarksFlow.collectAsState(initial = emptyList())
    val prefs by container.preferencesStore.prefsFlow.collectAsState(initial = QuickPrefsSnapshot())

    val article = remember(allArticles, articleId) { allArticles.firstOrNull { it.id == articleId } }
    val isBookmarked = remember(bookmarks, articleId) { bookmarks.firstOrNull { it.articleId == articleId }?.isBookmarked == true }

    LaunchedEffect(articleId) {
        container.knowledgeRepository.markArticleRead(articleId)
    }

    val darkReader = prefs.articleDarkReader
    val readerBg = if (darkReader) Color(0xFF101512) else MaterialTheme.colorScheme.background
    val readerText = if (darkReader) Color(0xFFE4ECE6) else MaterialTheme.colorScheme.onBackground
    val readerMuted = if (darkReader) Color(0xFFA7B8AE) else MaterialTheme.colorScheme.onSurfaceVariant
    val readerCard = if (darkReader) Color(0xFF1A221E) else MaterialTheme.colorScheme.surfaceContainerLow
    val scale = prefs.articleFontScale

    Scaffold(
        containerColor = readerBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = readerBg,
                    titleContentColor = readerText,
                    navigationIconContentColor = readerText,
                    actionIconContentColor = readerText
                ),
                title = { Text(article?.category ?: "科普阅读", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            val nextScale = when {
                                scale < 1.05f -> 1.15f
                                scale < 1.25f -> 1.3f
                                else -> 0.95f
                            }
                            container.preferencesStore.update { it.copy(articleFontScale = nextScale) }
                        }
                    }) {
                        Icon(Icons.Outlined.TextIncrease, contentDescription = "调整阅读字号")
                    }
                    IconButton(onClick = {
                        scope.launch {
                            container.preferencesStore.update { it.copy(articleDarkReader = !it.articleDarkReader) }
                        }
                    }) {
                        Icon(Icons.Outlined.DarkMode, contentDescription = "切换深色阅读模式")
                    }
                    IconButton(onClick = {
                        scope.launch { container.knowledgeRepository.toggleBookmark(articleId) }
                    }) {
                        Icon(
                            if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isBookmarked) "取消收藏" else "收藏文章"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (article == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("未找到该文章。", color = readerText)
            }
            return@Scaffold
        }

        val relatedArticles = remember(article, allArticles) {
            val ids = article.relatedIdsCsv.split(",").map { it.trim() }.toSet()
            allArticles.filter { it.id in ids }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ArticleEditorialArtwork(
                        artworkKey = article.artworkKey,
                        size = 84.dp,
                        primaryTint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${article.category} · 约 ${article.readTimeMinutes} 分钟 · 支持离线阅读",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            article.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = readerText
                        )
                    }
                }
            }

            // Key takeaways card
            item {
                Surface(shape = RoundedCornerShape(24.dp), color = readerCard, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("核心观点", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                        article.keyPointsJoined.lines().filter { it.isNotBlank() }.forEach { pt ->
                            Text(
                                "• $pt",
                                fontSize = (15f * scale).sp,
                                lineHeight = (23f * scale).sp,
                                color = readerText
                            )
                        }
                    }
                }
            }

            // Main editorial body
            item {
                Text(
                    text = article.bodyText,
                    fontSize = (16f * scale).sp,
                    lineHeight = (27f * scale).sp,
                    color = readerText
                )
            }

            // Practical suggestions
            item {
                Surface(shape = RoundedCornerShape(24.dp), color = readerCard, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("实用建议", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                        article.practicalTipsJoined.lines().filter { it.isNotBlank() }.forEach { tip ->
                            Text(
                                "✓ $tip",
                                fontSize = (15f * scale).sp,
                                lineHeight = (23f * scale).sp,
                                color = readerText
                            )
                        }
                    }
                }
            }

            // Precautions
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = if (darkReader) 0.3f else 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("注意事项", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = readerText)
                        Text(
                            article.precautionsText,
                            fontSize = (14f * scale).sp,
                            lineHeight = (22f * scale).sp,
                            color = readerText
                        )
                    }
                }
            }

            // Real authoritative sources
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("参考资料来源", style = MaterialTheme.typography.labelLarge, color = readerMuted)
                    article.sourcesJoined.lines().filter { it.isNotBlank() }.forEach { src ->
                        Text("• $src", style = MaterialTheme.typography.bodySmall, color = readerMuted)
                    }
                }
            }

            // Related articles
            if (relatedArticles.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("相关阅读", style = MaterialTheme.typography.titleMedium, color = readerText)
                        relatedArticles.forEach { rel ->
                            Surface(
                                onClick = { onOpenRelated(rel.id) },
                                shape = RoundedCornerShape(18.dp),
                                color = readerCard,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(rel.title, style = MaterialTheme.typography.titleSmall, color = readerText)
                                    Text(rel.summary, style = MaterialTheme.typography.bodySmall, color = readerMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
