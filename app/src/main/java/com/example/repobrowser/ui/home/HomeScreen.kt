@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.repobrowser.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.repobrowser.data.Repo
import com.example.repobrowser.ui.UiState
import com.example.repobrowser.ui.theme.RepoBrowserTheme

/**
 * The whole screen is one function of state. Compare:
 *
 *   let state = viewModel.state          // @Observable property in SwiftUI
 *   state.map { ... }                    // switch over the enum
 *
 * There is no "set the table view's data source" step -- when the StateFlow
 * emits, this function re-runs and Compose diffs the result.
 */
@Composable
fun HomeScreen(
    onRepoClick: (Repo) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    // collectAsStateWithLifecycle() stops collecting while the app is in the
    // background. It is the closest analogue of a SwiftUI @State property that
    // is driven by an observable object.
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Popular Kotlin repos") }) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (val current = state) {
                is UiState.Loading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )

                is UiState.Error -> ErrorContent(
                    message = current.message,
                    onRetry = viewModel::load,
                )

                is UiState.Success -> RepoList(
                    repos = current.data,
                    onRepoClick = onRepoClick,
                )
            }
        }
    }
}

@Composable
private fun RepoList(
    repos: List<Repo>,
    onRepoClick: (Repo) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // `key` keeps row identity stable across data changes, like Identifiable.
        items(repos, key = { it.id }) { repo ->
            RepoRow(repo = repo, onClick = { onRepoClick(repo) })
        }
    }
}

@Composable
private fun RepoRow(
    repo: Repo,
    onClick: () -> Unit,
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = repo.fullName,
                style = MaterialTheme.typography.titleMedium,
            )
            repo.description?.let { description ->
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "★ ${repo.stars}  ·  ${repo.language ?: "unspecified"}",
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text("Retry")
        }
    }
}

/**
 * Compose previews are the counterpart of Xcode previews. They live next to the
 * composable, need no ViewModel, and render only stateless composables.
 */
@Preview(showBackground = true)
@Composable
private fun RepoListPreview() {
    RepoBrowserTheme {
        RepoList(
            repos = listOf(
                Repo(
                    id = 1,
                    name = "kotlin",
                    fullName = "JetBrains/kotlin",
                    description = "The Kotlin programming language.",
                    stars = 50_000,
                    language = "Kotlin",
                    owner = Repo.Owner("JetBrains"),
                ),
            ),
            onRepoClick = {},
        )
    }
}
