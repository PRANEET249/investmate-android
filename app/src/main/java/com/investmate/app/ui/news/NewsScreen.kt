package com.investmate.app.ui.news

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investmate.app.ui.ads.InvestMateNewsNativeAdCard
import com.investmate.app.ui.subscription.MonetizationViewModel

@Composable
fun NewsScreen(
    newsViewModel: NewsViewModel,
    monetizationViewModel: MonetizationViewModel,
    onArticleClick: (String) -> Unit,
    showAdminControls: Boolean = false,
    onOpenAdminCms: () -> Unit
) {
    val articles by newsViewModel.publishedArticles.collectAsState()
    val isHindi by newsViewModel.isHindi.collectAsState()
    val adConfig by monetizationViewModel.adConfig.collectAsState()
    val adConsent by monetizationViewModel.adConsent.collectAsState()

    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var showBookmarksOnly by remember { mutableStateOf(false) }

    val categories = listOf("All", "Stock Market", "Mutual Funds", "RBI Updates", "SEBI Updates", "Government Schemes", "Tax & Budget")

    val filteredArticles = articles.filter { article ->
        val matchesLang = if (isHindi) article.language == "hi" else article.language == "en"
        val matchesCat = selectedCategory == "All" || article.category.equals(selectedCategory, ignoreCase = true)
        val matchesQuery = searchQuery.isBlank() || article.headline.contains(searchQuery, ignoreCase = true) || article.summary.contains(searchQuery, ignoreCase = true)
        val matchesBookmark = !showBookmarksOnly || article.isBookmarked
        matchesLang && matchesCat && matchesQuery && matchesBookmark
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (showAdminControls) {
                ExtendedFloatingActionButton(
                    onClick = onOpenAdminCms,
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    icon = { Icon(Icons.Default.Add, contentDescription = "Admin CMS") },
                    text = { Text(if (isHindi) "एडमिन सीएमएस" else "Admin CMS") }
                )
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "guides_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isHindi) "वित्तीय गाइड और जानकारी" else "Finance Guides & Insights",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    FilterChip(
                        selected = showBookmarksOnly,
                        onClick = { showBookmarksOnly = !showBookmarksOnly },
                        label = { Text(if (isHindi) "बुकमार्क" else "Saved", fontSize = 11.sp, maxLines = 1, softWrap = false) }
                    )
                }
            }

            item(key = "guides_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text(if (isHindi) "वित्तीय गाइड खोजें..." else "Search finance guides...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            item(key = "guides_categories") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }

            if (filteredArticles.isEmpty()) {
                item(key = "guides_empty") {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isHindi) "चयनित श्रेणी के लिए कोई गाइड उपलब्ध नहीं है।" else "No finance guides found for the selected filter.",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                        )
                    }
                }
            } else {
                itemsIndexed(filteredArticles, key = { _, art -> art.articleId }) { index, article ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onArticleClick(article.articleId) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${article.category} • ${article.sourceName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                                )
                                IconButton(
                                    onClick = { newsViewModel.toggleBookmark(article.articleId, article.isBookmarked) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = if (article.isBookmarked) Icons.Filled.Star else Icons.Outlined.Star,
                                        contentDescription = "Bookmark",
                                        tint = if (article.isBookmarked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }
                            }

                            Text(
                                text = article.headline,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = article.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("By ${article.author}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                                Text("${article.viewCount} views", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                        }
                    }

                    val freq = adConfig.newsAdFrequency.coerceAtLeast(2)
                    if ((index + 1) % freq == 0 || (filteredArticles.size < freq && index == filteredArticles.lastIndex)) {
                        Spacer(Modifier.height(10.dp))
                        InvestMateNewsNativeAdCard(
                            isAdFreeVerified = false,
                            adConfig = adConfig,
                            consentState = adConsent
                        )
                    }
                }
            }
        }
    }
}