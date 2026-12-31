package com.shike.fasting.data.repository

import com.shike.fasting.data.local.ShikeDatabase
import com.shike.fasting.data.local.entity.ArticleBookmarkEntity
import com.shike.fasting.data.local.entity.HealthArticleEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class KnowledgeRepository(private val db: ShikeDatabase) {
    private val articleDao = db.healthArticleDao()
    private val bookmarkDao = db.articleBookmarkDao()

    val articlesFlow: Flow<List<HealthArticleEntity>> = articleDao.observeAll()
    val bookmarksFlow: Flow<List<ArticleBookmarkEntity>> = bookmarkDao.observeAll()

    suspend fun getArticle(articleId: String): HealthArticleEntity? = articleDao.getById(articleId)

    suspend fun toggleBookmark(articleId: String) {
        val now = System.currentTimeMillis()
        val existing = bookmarkDao.getByArticleId(articleId)
        if (existing != null) {
            bookmarkDao.upsert(existing.copy(isBookmarked = !existing.isBookmarked, updatedAt = now))
        } else {
            bookmarkDao.upsert(
                ArticleBookmarkEntity(
                    id = articleId,
                    articleId = articleId,
                    isBookmarked = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun markArticleRead(articleId: String) {
        val now = System.currentTimeMillis()
        val existing = bookmarkDao.getByArticleId(articleId)
        if (existing != null) {
            bookmarkDao.upsert(
                existing.copy(
                    lastReadAtMillis = now,
                    readCount = existing.readCount + 1,
                    updatedAt = now
                )
            )
        } else {
            bookmarkDao.upsert(
                ArticleBookmarkEntity(
                    id = articleId,
                    articleId = articleId,
                    isBookmarked = false,
                    lastReadAtMillis = now,
                    readCount = 1,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    /**
     * Picks a daily rotating article matching the current stage if available.
     */
    fun pickDailyArticle(
        articles: List<HealthArticleEntity>,
        stageId: String?,
        today: LocalDate = LocalDate.now()
    ): HealthArticleEntity? {
        if (articles.isEmpty()) return null
        val stageMatches = if (stageId != null) {
            articles.filter { it.stageTag == stageId }
        } else emptyList()
        val pool = if (stageMatches.isNotEmpty()) stageMatches else articles
        val idx = (today.dayOfYear % pool.size).coerceAtLeast(0)
        return pool[idx]
    }
}
