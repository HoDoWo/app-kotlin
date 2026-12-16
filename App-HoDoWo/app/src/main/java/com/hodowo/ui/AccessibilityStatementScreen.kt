package com.hodowo.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hodowo.R

/**
 * Where people with a barrier can write (#225). It also appears in the statement in
 * docs/accessibility-statement.md: change both together.
 */
internal const val ACCESSIBILITY_CONTACT_EMAIL = "accessibility@hodowo.app"

/**
 * The accessibility statement (#225), in the app so it can be read without leaving it:
 * what HoDoWo supports, what it does not yet, how to report a barrier, and when it was
 * reviewed. The same text, in English, is in docs/accessibility-statement.md.
 * One scrolling column with headings, so it reads well at 200 % text and with TalkBack.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessibilityStatementScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.a11y_statement_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Paragraph(R.string.a11y_statement_intro)

            Heading(R.string.a11y_statement_status_title)
            Paragraph(R.string.a11y_statement_status_body)

            Heading(R.string.a11y_statement_features_title)
            Bullets(R.array.a11y_statement_features)

            Heading(R.string.a11y_statement_limits_title)
            Bullets(R.array.a11y_statement_limits)

            Heading(R.string.a11y_statement_aid_title)
            Paragraph(R.string.colour_preview_aid_body)

            Heading(R.string.a11y_statement_contact_title)
            Paragraph(R.string.a11y_statement_contact_body)
            // Selectable, to copy it when there is no email app.
            SelectionContainer { Text(ACCESSIBILITY_CONTACT_EMAIL, style = MaterialTheme.typography.bodyLarge) }
            OutlinedButton(onClick = { context.emailAccessibilityTeam() }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.a11y_statement_contact_button))
            }

            Heading(R.string.a11y_statement_review_title)
            Paragraph(R.string.a11y_statement_review_body)
        }
    }
}

@Composable
private fun Heading(@StringRes text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(top = 8.dp)
            .semantics { heading() }
    )
}

@Composable
private fun Paragraph(@StringRes text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun Bullets(@ArrayRes items: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        stringArrayResource(items).forEach { item ->
            Row(Modifier.fillMaxWidth()) {
                // The bullet is decorative: TalkBack reads only the item.
                Text("•  ", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.clearAndSetSemantics {})
                Text(item, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
}

private fun Context.emailAccessibilityTeam() {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$ACCESSIBILITY_CONTACT_EMAIL"))
        .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.a11y_statement_contact_subject))
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No email app: the address is shown on the screen to copy.
    }
}
