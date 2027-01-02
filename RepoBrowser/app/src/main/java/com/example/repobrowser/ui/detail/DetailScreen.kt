@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.repobrowser.ui.detail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * A second destination to show how navigation passes data. The arguments are
 * typed fields on a @Serializable route class, not stringly-typed extras -- the
 * closest thing to `NavigationStack` value-based navigation.
 */
@Composable
fun DetailScreen(
    owner: String,
    name: String,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(name) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
        ) {
            Text(
                text = "$owner/$name",
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "This screen received `owner` and `name` as typed navigation " +
                    "arguments, decoded from a @Serializable route object.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
