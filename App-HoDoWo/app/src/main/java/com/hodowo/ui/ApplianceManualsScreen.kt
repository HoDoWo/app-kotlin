package com.hodowo.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hodowo.ui.accessibility.windowColourVisionFilter
import com.hodowo.ui.adaptive.AdaptiveContent
import com.hodowo.ui.components.AppTopBar
import com.hodowo.viewmodel.Appliance
import com.hodowo.viewmodel.ChatViewModel
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * Shows one appliance and every manual / AI guide related to it.
 * Reads state from ChatViewModel.applianceManuals (set by openApplianceManuals()).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplianceManualsScreen(
    viewModel: ChatViewModel,
    onBack: () -> Unit,
    onNavigateAiChat: () -> Unit
) {
    val context = LocalContext.current
    // Read here: the click handlers below cannot call stringResource.
    val savedText = stringResource(R.string.appliance_saved)
    val signInText = stringResource(R.string.appliance_sign_in_to_keep)
    val updatedText = stringResource(R.string.appliance_updated)
    val deletedText = stringResource(R.string.appliance_deleted)
    val state by viewModel.applianceManuals.collectAsState()

    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editBrand by remember { mutableStateOf("") }
    var editModel by remember { mutableStateOf("") }

    val ap = state
    if (ap == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    fun troubleshoot() {
        viewModel.selectApplianceForChat(
            Appliance(name = ap.name, brand = ap.brand, model = ap.model, confidence = 1.0f)
        )
        onNavigateAiChat()
    }

    Scaffold(
        topBar = {
            AppTopBar(
                subtitle = stringResource(R.string.appliance_section),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                }
            )
        }
    ) { padding ->
        AdaptiveContent(modifier = Modifier.padding(padding), maxWidth = 980.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Kitchen, null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                ap.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.semantics { heading() }
                            )
                            val details = listOfNotNull(ap.brand, ap.model).joinToString(" • ")
                            if (details.isNotBlank()) {
                                Text(
                                    details,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                stringResource(if (ap.isRegistered) R.string.appliance_registered else R.string.appliance_not_saved),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Actions
                Button(onClick = { troubleshoot() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.ChatBubble, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.appliance_troubleshoot))
                }

                if (ap.isRegistered) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                editName = ap.name
                                editBrand = ap.brand.orEmpty()
                                editModel = ap.model.orEmpty()
                                showEdit = true
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Edit, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.common_edit))
                        }
                        OutlinedButton(
                            onClick = { showDelete = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.common_delete))
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            val saved = viewModel.addAppliance(
                                name = ap.name,
                                brand = ap.brand.orEmpty(),
                                room = ""
                            )
                            Toast.makeText(
                                context,
                                if (saved) savedText else signInText,
                                Toast.LENGTH_SHORT
                            ).show()
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.appliance_save))
                    }
                }

                // Manuals: one heading for TalkBack, so the count is read with its title.
                Row(
                    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(stringResource(R.string.appliance_manuals_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.appliance_manuals_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!ap.loading) {
                        Text(
                            "${ap.manuals.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                when {
                    ap.loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    ap.manuals.isEmpty() -> Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(R.string.appliance_manuals_empty_title), fontWeight = FontWeight.SemiBold)
                            Text(
                                stringResource(R.string.appliance_manuals_empty_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { troubleshoot() }) { Text(stringResource(R.string.appliance_start_troubleshooting)) }
                        }
                    }
                    else -> ap.manuals.forEach { guide ->
                        // Like "Recent Manuals" on Home: the manual opens the chat it was written in.
                        BookmarkedGuideCard(guide = guide, onClick = {
                            viewModel.openChatForGuide(
                                guide,
                                Appliance(name = ap.name, brand = ap.brand, model = ap.model, confidence = 1.0f)
                            )
                            onNavigateAiChat()
                        })
                    }
                }
            }
        }
    }

    if (showEdit) {
        AlertDialog(
            onDismissRequest = { showEdit = false },
            title = { Text(stringResource(R.string.appliance_edit_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(editName, { editName = it }, label = { Text(stringResource(R.string.appliance_name_required)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(editBrand, { editBrand = it }, label = { Text(stringResource(R.string.appliance_brand)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(editModel, { editModel = it }, label = { Text(stringResource(R.string.appliance_model)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (editName.isNotBlank()) {
                        viewModel.updateAppliance(ap.id, editName.trim(), editBrand.trim(), editModel.trim())
                        Toast.makeText(context, updatedText, Toast.LENGTH_SHORT).show()
                    }
                    showEdit = false
                }) { Text(stringResource(R.string.common_save)) }
            },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text(stringResource(R.string.common_cancel)) } },
            modifier = Modifier.windowColourVisionFilter()
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.appliance_delete_title)) },
            text = { Text(stringResource(R.string.appliance_delete_body, ap.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAppliance(ap.id)
                        Toast.makeText(context, deletedText, Toast.LENGTH_SHORT).show()
                        showDelete = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text(stringResource(R.string.common_cancel)) } },
            modifier = Modifier.windowColourVisionFilter()
        )
    }
}