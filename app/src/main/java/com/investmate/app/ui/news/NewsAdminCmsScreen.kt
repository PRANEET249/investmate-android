@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.investmate.app.ui.news

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NewsAdminCmsScreen(
    newsViewModel: NewsViewModel,
    onBackClick: () -> Unit
) {
    val adminArticles by newsViewModel.adminArticles.collectAsState()
    var showEditor by remember { mutableStateOf(false) }

    var headline by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var fullBody by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Stock Market") }
    var language by remember { mutableStateOf("en") }
    var author by remember { mutableStateOf("Madan Soren / Editorial Team") }
    var sourceName by remember { mutableStateOf("InvestMate Research") }
    var sourceUrl by remember { mutableStateOf("https://investmate.in") }
    var isFeatured by remember { mutableStateOf(false) }

    val categories = listOf("Stock Market", "Mutual Funds", "RBI Updates", "SEBI Updates", "Government Schemes", "Tax & Budget", "Economy")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin News CMS Dashboard") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showEditor = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Default.Add, contentDescription = "Create Article") },
                text = { Text("Create Article") }
            )
        }
    ) { paddingValues ->
        if (showEditor) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Publish New Financial Article", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)

                OutlinedTextField(
                    value = headline,
                    onValueChange = { headline = it },
                    label = { Text("Headline") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Short Summary") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = fullBody,
                    onValueChange = { fullBody = it },
                    label = { Text("Full Article Body") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )

                Text("Category:", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.sp) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Language:")
                    FilterChip(selected = language == "en", onClick = { language = "en" }, label = { Text("English") })
                    FilterChip(selected = language == "hi", onClick = { language = "hi" }, label = { Text("Hindi (à¤¹à¤¿à¤‚à¤¦à¥€)") })
                }

                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text("Author / Editorial Team") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = sourceName,
                    onValueChange = { sourceName = it },
                    label = { Text("Original Source Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = sourceUrl,
                    onValueChange = { sourceUrl = it },
                    label = { Text("Source URL") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isFeatured, onCheckedChange = { isFeatured = it })
                    Text("Mark as Featured Article")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = {
                            if (headline.isNotBlank() && fullBody.isNotBlank()) {
                                newsViewModel.publishArticle(
                                    null, headline, summary, fullBody, category, language, author, sourceName, sourceUrl, isFeatured, true
                                )
                                headline = ""
                                summary = ""
                                fullBody = ""
                                showEditor = false
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Publish Now")
                    }
                    OutlinedButton(
                        onClick = { showEditor = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Manage Published & Draft Articles (${adminArticles.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(adminArticles, key = { it.articleId }) { art ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(art.headline, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                    Text("${art.category} â€¢ ${art.language.uppercase()} â€¢ Views: ${art.viewCount}", fontSize = 11.sp, color = MaterialTheme.colorScheme.tertiary)
                                }
                                IconButton(onClick = { newsViewModel.deleteArticle(art) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

