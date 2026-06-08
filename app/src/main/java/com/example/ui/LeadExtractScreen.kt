package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.example.api.RetrofitClient
import com.squareup.moshi.Types
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LeadEntity
import com.example.data.SearchQueryEntity
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadExtractScreen(
    viewModel: LeadViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val locationInput by viewModel.locationInput.collectAsStateWithLifecycle()
    val industryInput by viewModel.industryInput.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val allSearchQueries by viewModel.allSearchQueries.collectAsStateWithLifecycle()
    val selectedQueryId by viewModel.selectedQueryId.collectAsStateWithLifecycle()
    val selectedQuery by viewModel.selectedQuery.collectAsStateWithLifecycle()
    val leads by viewModel.selectedLeads.collectAsStateWithLifecycle()

    var activeTabRawJson by remember { mutableStateOf(false) }
    var leadToEdit by remember { mutableStateOf<LeadEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = null,
                            tint = CobaltAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LeadExtract Engine",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = TextPrimaryDark
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = SlateDarkBg,
                    titleContentColor = TextPrimaryDark
                )
            )
        },
        containerColor = SlateDarkBg
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideScreen = maxWidth > 720.dp

            if (isWideScreen) {
                // Dual Column split layout for tablets and ChromeOS
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left Column - Inputs and History
                    Column(
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ExtractionInputPanel(
                            location = locationInput,
                            industry = industryInput,
                            generationState = generationState,
                            onLocationChanged = { viewModel.updateLocation(it) },
                            onIndustryChanged = { viewModel.updateIndustry(it) },
                            onPresetClicked = { viewModel.applySearchPreset(it) },
                            onTriggerExtract = { viewModel.triggerLeadGeneration() }
                        )

                        HistoryPanel(
                            queries = allSearchQueries,
                            selectedId = selectedQueryId,
                            onQuerySelected = { viewModel.selectQuery(it) },
                            onQueryDeleted = { viewModel.deleteQuery(it) }
                        )
                    }

                    // Right Column - Interactive results
                    Column(
                        modifier = Modifier
                            .weight(1.8f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ResultsViewerPanel(
                            generationState = generationState,
                            selectedQuery = selectedQuery,
                            leads = leads,
                            activeTabRawJson = activeTabRawJson,
                            onToggleRawJson = { activeTabRawJson = !activeTabRawJson },
                            onAddLeadClicked = { viewModel.addNewLeadManually() },
                            onEditLeadClicked = { leadToEdit = it },
                            onDeleteLeadClicked = { viewModel.deleteLead(it) },
                            onCopyAllJson = {
                                val minifiedJson = viewModel.formatActiveLeadsAsJsonString(leads)
                                copyToClipboard(context, minifiedJson)
                            }
                        )
                    }
                }
            } else {
                // Compact Screen Layout (Mobile Portrait)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ExtractionInputPanel(
                        location = locationInput,
                        industry = industryInput,
                        generationState = generationState,
                        onLocationChanged = { viewModel.updateLocation(it) },
                        onIndustryChanged = { viewModel.updateIndustry(it) },
                        onPresetClicked = { viewModel.applySearchPreset(it) },
                        onTriggerExtract = { viewModel.triggerLeadGeneration() }
                    )

                    // Results view in mobile
                    ResultsViewerPanelHeightLimit(
                        generationState = generationState,
                        selectedQuery = selectedQuery,
                        leads = leads,
                        activeTabRawJson = activeTabRawJson,
                        onToggleRawJson = { activeTabRawJson = !activeTabRawJson },
                        onAddLeadClicked = { viewModel.addNewLeadManually() },
                        onEditLeadClicked = { leadToEdit = it },
                        onDeleteLeadClicked = { viewModel.deleteLead(it) },
                        onCopyAllJson = {
                            val minifiedJson = viewModel.formatActiveLeadsAsJsonString(leads)
                            copyToClipboard(context, minifiedJson)
                        }
                    )

                    HistoryPanel(
                        queries = allSearchQueries,
                        selectedId = selectedQueryId,
                        onQuerySelected = { viewModel.selectQuery(it) },
                        onQueryDeleted = { viewModel.deleteQuery(it) }
                    )
                }
            }
        }
    }

    // Modal Edit dialog for editing an extracted lead
    if (leadToEdit != null) {
        EditLeadDialog(
            lead = leadToEdit!!,
            onDismiss = { leadToEdit = null },
            onSave = { updatedLead ->
                viewModel.updateLeadField(updatedLead)
                leadToEdit = null
            }
        )
    }
}

@Composable
fun BentoInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BentoBorder, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = BentoCardBg),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = BentoPrimaryAccent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label.uppercase(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = BentoMutedText,
                    letterSpacing = 0.5.sp
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            TextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(placeholder, fontSize = 12.sp, color = BentoMutedText) },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BentoContrastDark
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = BentoPrimaryAccent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                )
            )
        }
    }
}

@Composable
fun ExtractionInputPanel(
    location: String,
    industry: String,
    generationState: GenerationState = GenerationState.Idle,
    onLocationChanged: (String) -> Unit,
    onIndustryChanged: (String) -> Unit,
    onPresetClicked: (String) -> Unit,
    onTriggerExtract: () -> Unit
) {
    val presets = listOf("Hospitals in Mumbai", "Textile Factories in Surat", "Schools in Delhi")

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Bento Box 1: Ingestion Header / Control Panel
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BentoBorder, RoundedCornerShape(26.dp)),
            colors = CardDefaults.cardColors(containerColor = BentoCardBg),
            shape = RoundedCornerShape(26.dp)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BentoSecondary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = BentoPrimaryAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "LEAD RADAR INGESTION",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = BentoPrimaryAccent,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "Configure & Run Search",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = BentoContrastDark
                    )
                }
            }
        }

        // Bento Box 2: Split Row Inputs (Industry & Territory)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.weight(1f)
            ) {
                BentoInputField(
                    value = industry,
                    onValueChange = onIndustryChanged,
                    label = "Target Industry",
                    placeholder = "e.g. Hospitals",
                    icon = Icons.Default.Build,
                    testTag = "industry_input"
                )
            }
            Box(
                modifier = Modifier.weight(1f)
            ) {
                BentoInputField(
                    value = location,
                    onValueChange = onLocationChanged,
                    label = "Target Territory",
                    placeholder = "e.g. Mumbai",
                    icon = Icons.Default.LocationOn,
                    testTag = "location_input"
                )
            }
        }

        // Bento Box 3: Quick presets chips
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BentoBorder, RoundedCornerShape(26.dp)),
            colors = CardDefaults.cardColors(containerColor = BentoCardBg),
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = BentoPrimaryAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "SUGGESTED DISCOVERY SEEDS",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = BentoMutedText,
                        letterSpacing = 1.sp
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        AssistChip(
                            onClick = { onPresetClicked(preset) },
                            label = { 
                                Text(
                                    text = preset,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = BentoBg,
                                labelColor = BentoPrimaryAccent
                            ),
                            border = BorderStroke(1.dp, BentoBorder)
                        )
                    }
                }
            }
        }

        // Bento Box 4: Scan CTA Block
        val isLoading = generationState is GenerationState.Loading
        val ctaStatus = if (isLoading) "Scanner Processing..." else "RADAR STATUS: ACTIVE"
        val ctaSubtitle = if (isLoading) "Ingesting live results..." else "schema: parse_extract_json"

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.2.dp, BentoBorder, RoundedCornerShape(26.dp)),
            colors = CardDefaults.cardColors(containerColor = BentoContrastDark),
            shape = RoundedCornerShape(26.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = ctaStatus.uppercase(),
                        color = BentoVerifyBg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = ctaSubtitle,
                        color = BentoBorder,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Button(
                    onClick = onTriggerExtract,
                    enabled = !isLoading && industry.isNotBlank() && location.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BentoPrimaryAccent,
                        contentColor = Color.White,
                        disabledContainerColor = BentoPrimaryAccent.copy(alpha = 0.4f),
                        disabledContentColor = Color.White.copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("extract_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SCAN",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResultsViewerPanel(
    generationState: GenerationState,
    selectedQuery: SearchQueryEntity?,
    leads: List<LeadEntity>,
    activeTabRawJson: Boolean,
    onToggleRawJson: () -> Unit,
    onAddLeadClicked: () -> Unit,
    onEditLeadClicked: (LeadEntity) -> Unit,
    onDeleteLeadClicked: (Int) -> Unit,
    onCopyAllJson: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .border(1.2.dp, BorderColorDark, RoundedCornerShape(26.dp)),
        colors = CardDefaults.cardColors(containerColor = SlateCardBg),
        shape = RoundedCornerShape(26.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize()
        ) {
            when (generationState) {
                is GenerationState.Loading -> {
                    ExtractiveProgressSimulator()
                }
                is GenerationState.Error -> {
                    DiscoveryErrorState(message = generationState.message)
                }
                else -> {
                    if (selectedQuery == null) {
                        EmptyQueryState()
                    } else {
                        ActiveQueryLeadsRenderer(
                            query = selectedQuery,
                            leads = leads,
                            activeTabRawJson = activeTabRawJson,
                            onToggleRawJson = onToggleRawJson,
                            onAddLeadClicked = onAddLeadClicked,
                            onEditLeadClicked = onEditLeadClicked,
                            onDeleteLeadClicked = onDeleteLeadClicked,
                            onCopyAllJson = onCopyAllJson
                        )
                    }
                }
            }
        }
    }
}

// Compact screen vertical scrollable results viewer with a distinct bounded size limit
@Composable
fun ResultsViewerPanelHeightLimit(
    generationState: GenerationState,
    selectedQuery: SearchQueryEntity?,
    leads: List<LeadEntity>,
    activeTabRawJson: Boolean,
    onToggleRawJson: () -> Unit,
    onAddLeadClicked: () -> Unit,
    onEditLeadClicked: (LeadEntity) -> Unit,
    onDeleteLeadClicked: (Int) -> Unit,
    onCopyAllJson: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 280.dp, max = 550.dp)
            .border(1.2.dp, BorderColorDark, RoundedCornerShape(26.dp)),
        colors = CardDefaults.cardColors(containerColor = SlateCardBg),
        shape = RoundedCornerShape(26.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize()
        ) {
            when (generationState) {
                is GenerationState.Loading -> {
                    ExtractiveProgressSimulator()
                }
                is GenerationState.Error -> {
                    DiscoveryErrorState(message = generationState.message)
                }
                else -> {
                    if (selectedQuery == null) {
                        EmptyQueryState()
                    } else {
                        ActiveQueryLeadsRenderer(
                            query = selectedQuery,
                            leads = leads,
                            activeTabRawJson = activeTabRawJson,
                            onToggleRawJson = onToggleRawJson,
                            onAddLeadClicked = onAddLeadClicked,
                            onEditLeadClicked = onEditLeadClicked,
                            onDeleteLeadClicked = onDeleteLeadClicked,
                            onCopyAllJson = onCopyAllJson
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExtractiveProgressSimulator() {
    val statusSequence = listOf(
        "Initiating digital simulated network query...",
        "Querying institutional web registries...",
        "Scanning social directories index (LinkedIn/Facebook listings)...",
        "Extracting target company names and industries...",
        "Resolving decision-maker designations & physical addresses...",
        "Checking contacts, emails, and employee ranges...",
        "Formulating secure, minified JSON array dataset..."
    )

    var currentStatusIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (currentStatusIndex < statusSequence.size - 1) {
            delay(1700)
            currentStatusIndex++
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = CobaltAccent,
            strokeWidth = 3.dp,
            modifier = Modifier.size(50.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "DIGITAL DISCOVERY ACTIVE",
            fontWeight = FontWeight.Bold,
            color = TextPrimaryDark,
            fontSize = 15.sp,
            letterSpacing = 2.sp
        )
        Spacer(modifier = Modifier.height(12.dp))
        
        AnimatedContent(
            targetState = statusSequence[currentStatusIndex],
            transitionSpec = {
                fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
            },
            label = "statusAnimation"
        ) { statusText ->
            Text(
                text = statusText,
                color = CobaltAccent,
                textAlign = TextAlign.Center,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.fillMaxWidth(0.85f)
            )
        }
    }
}

@Composable
fun DiscoveryErrorState(message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = Color(0xFFFF5252),
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Extraction Error",
            fontWeight = FontWeight.Bold,
            color = TextPrimaryDark,
            fontSize = 16.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            color = TextSecondaryDark,
            textAlign = TextAlign.Center,
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth(0.9f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Tip: Make sure you entered a valid API Key in AI Studio Secrets panel.",
            color = CobaltAccent,
            textAlign = TextAlign.Center,
            fontSize = 11.sp,
            modifier = Modifier.fillMaxWidth(0.9f)
        )
    }
}

@Composable
fun EmptyQueryState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = null,
            tint = BorderColorDark,
            modifier = Modifier.size(60.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Ready for Discovery",
            fontWeight = FontWeight.Bold,
            color = TextPrimaryDark,
            fontSize = 16.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Fill in a location and target industry above, or click one of the quick presets to execute phase-driven data extraction.",
            textAlign = TextAlign.Center,
            color = TextSecondaryDark,
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth(0.85f)
        )
    }
}

@Composable
fun ActiveQueryLeadsRenderer(
    query: SearchQueryEntity,
    leads: List<LeadEntity>,
    activeTabRawJson: Boolean,
    onToggleRawJson: () -> Unit,
    onAddLeadClicked: () -> Unit,
    onEditLeadClicked: (LeadEntity) -> Unit,
    onDeleteLeadClicked: (Int) -> Unit,
    onCopyAllJson: () -> Unit
) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {
        // Query title and metadata row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = query.queryText,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryDark,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "DISCOVERED: ${leads.size} matches in database",
                    color = CobaltAccent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onCopyAllJson,
                    modifier = Modifier.testTag("copy_json_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Copy raw JSON output",
                        tint = CobaltAccent
                    )
                }
                
                IconButton(onClick = onAddLeadClicked) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add manual lead",
                        tint = CobaltAccent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // TAB BAR: Switch between Interactive Cards & Raw Minified JSON as requested.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SlateDarkBg, RoundedCornerShape(8.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val interactiveBtnColor = if (!activeTabRawJson) CobaltSecondary else Color.Transparent
            val rawJsonBtnColor = if (activeTabRawJson) CobaltSecondary else Color.Transparent

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(interactiveBtnColor)
                    .clickable { if (activeTabRawJson) onToggleRawJson() }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Interventions Profile",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TextPrimaryDark
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(rawJsonBtnColor)
                    .clickable { if (!activeTabRawJson) onToggleRawJson() }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Strict Minified JSON",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TextPrimaryDark
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (activeTabRawJson) {
            // Raw JSON View
            val rawJsonText = remember(leads) {
                // Return formatted leads
                if (leads.isEmpty()) "[]"
                else {
                    val moshi = RetrofitClient.moshiInstance
                    val listData: List<Map<String, String?>> = leads.map { entity ->
                        mapOf(
                            "company_name" to entity.companyName,
                            "type_of_industry" to entity.typeOfIndustry,
                            "full_address" to entity.fullAddress,
                            "phone_number" to entity.phoneNumber,
                            "email_address" to entity.emailAddress,
                            "contact_person" to entity.contactPerson,
                            "number_of_employees" to entity.numberOfEmployees
                        )
                    }
                    val mapType = Types.newParameterizedType(
                        List::class.java,
                        Types.newParameterizedType(Map::class.java, String::class.java, String::class.java)
                    )
                    moshi.adapter<List<Map<String, String?>>>(mapType).toJson(listData)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SlateDarkBg)
                        .border(1.dp, BorderColorDark, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    SelectionContainer {
                        Text(
                            text = rawJsonText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = CobaltAccent,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        copyToClipboard(context, rawJsonText)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share, 
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy Minified Array Output", fontSize = 12.sp)
                }
            }
        } else {
            // Interactive cards list
            if (leads.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No leads in profile. Add manually above.",
                        color = TextSecondaryDark,
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(leads, key = { it.id }) { lead ->
                        LeadCardItem(
                            lead = lead,
                            onEdit = { onEditLeadClicked(lead) },
                            onDelete = { onDeleteLeadClicked(lead.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LeadCardItem(
    lead: LeadEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, BentoBorder, RoundedCornerShape(26.dp)),
        colors = CardDefaults.cardColors(containerColor = BentoBg),
        shape = RoundedCornerShape(26.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Bento Box 1: Primary Entity Card Header (Banner matched to BentoVerifyBg / #ffdad9)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(BentoVerifyBg)
                    .padding(14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "VERIFIED LEAD #0${lead.id}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = BentoVerifyText,
                            letterSpacing = 1.2.sp
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit entry",
                                    tint = BentoVerifyText,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete entry",
                                    tint = Color(0xFFBA1A1A),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = lead.companyName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = BentoVerifyText,
                        lineHeight = 22.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = lead.typeOfIndustry,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BentoPrimaryAccent
                    )
                }
            }

            // Bento Box 2: Physical Address Card (Wide border card matching bg-white inline template)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(BentoCardBg)
                    .border(1.dp, BentoBorder, RoundedCornerShape(20.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BentoSecondary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = BentoPrimaryAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = lead.fullAddress,
                    fontSize = 11.sp,
                    color = BentoSecondaryText,
                    lineHeight = 15.sp,
                    modifier = Modifier.weight(1f)
                )
            }

            // Bento Box 3: Phone & Email Card Grid (Side-by-side columns matching the design HTML specs)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val hasPhone = !lead.phoneNumber.isNullOrBlank()
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(enabled = hasPhone) {
                            dialIntent(context, lead.phoneNumber!!)
                        }
                        .border(1.dp, BentoBorder, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = BentoCardBg),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(BentoBg)
                                .border(1.dp, BentoBorder, RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = BentoPrimaryAccent,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "PRIMARY LINE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = BentoMutedText
                            )
                            Text(
                                text = lead.phoneNumber ?: "N/A contact",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BentoContrastDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                val hasEmail = !lead.emailAddress.isNullOrBlank()
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(enabled = hasEmail) {
                            emailIntent(context, lead.emailAddress!!)
                        }
                        .border(1.dp, BentoBorder, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = BentoCardBg),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(BentoBg)
                                .border(1.dp, BentoBorder, RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = BentoPrimaryAccent,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "OFFICIAL EMAIL",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = BentoMutedText
                            )
                            Text(
                                text = lead.emailAddress ?: "N/A email",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BentoContrastDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Bento Box 4: Workforce & Decision Maker Card Grid (Side-by-side columns matching HTML design)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, BentoBorder, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = BentoCardBg),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0xFF16A34A))
                            )
                            Text(
                                text = "WORKFORCE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = BentoMutedText
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = lead.numberOfEmployees ?: "Unknown",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = BentoContrastDark
                        )
                        Text(
                            text = "Staff & Specialists",
                            fontSize = 9.sp,
                            color = BentoMutedText
                        )
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, BentoBorder, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = BentoCardBg),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "POINT OF CONTACT",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = BentoMutedText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = lead.contactPerson ?: "Not identified",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BentoContrastDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Medical Director / PoC",
                            fontSize = 9.sp,
                            color = BentoPrimaryAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LeadSpecLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Medium,
            color = TextSecondaryDark,
            fontSize = 11.sp,
            modifier = Modifier.width(115.dp)
        )
        Text(
            text = value,
            color = TextPrimaryDark,
            fontSize = 11.sp,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Start,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HistoryPanel(
    queries: List<SearchQueryEntity>,
    selectedId: Int?,
    onQuerySelected: (SearchQueryEntity) -> Unit,
    onQueryDeleted: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, BorderColorDark, RoundedCornerShape(26.dp)),
        colors = CardDefaults.cardColors(containerColor = SlateCardBg),
        shape = RoundedCornerShape(26.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Extraction Logs History",
                fontWeight = FontWeight.Bold,
                color = TextPrimaryDark,
                fontSize = 15.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (queries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "History Logs is empty.",
                        color = TextSecondaryDark,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            } else {
                val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    queries.take(6).forEach { query ->
                        val isSelected = query.id == selectedId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) CobaltSecondary.copy(alpha = 0.5f) else SlateDarkBg)
                                .clickable { onQuerySelected(query) }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = query.queryText,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimaryDark,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = dateFormat.format(Date(query.timestamp)),
                                    color = TextSecondaryDark,
                                    fontSize = 10.sp
                                )
                            }

                            IconButton(
                                onClick = { onQueryDeleted(query.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete query",
                                    tint = Color(0xFFFF5252).copy(alpha = 0.8f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditLeadDialog(
    lead: LeadEntity,
    onDismiss: () -> Unit,
    onSave: (LeadEntity) -> Unit
) {
    var companyName by remember { mutableStateOf(lead.companyName) }
    var typeOfIndustry by remember { mutableStateOf(lead.typeOfIndustry) }
    var fullAddress by remember { mutableStateOf(lead.fullAddress) }
    var phoneNumber by remember { mutableStateOf(lead.phoneNumber ?: "") }
    var emailAddress by remember { mutableStateOf(lead.emailAddress ?: "") }
    var contactPerson by remember { mutableStateOf(lead.contactPerson ?: "") }
    var numberOfEmployees by remember { mutableStateOf(lead.numberOfEmployees ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .border(1.2.dp, BorderColorDark, RoundedCornerShape(26.dp)),
            colors = CardDefaults.cardColors(containerColor = SlateCardBg),
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Refine Extraction Entry",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark,
                        fontSize = 16.sp
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close dialog",
                            tint = TextSecondaryDark
                        )
                    }
                }

                Divider(color = BorderColorDark)

                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = { Text("Business Name", color = TextSecondaryDark) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimaryDark,
                        unfocusedTextColor = TextPrimaryDark,
                        focusedBorderColor = CobaltAccent,
                        unfocusedBorderColor = BorderColorDark
                    )
                )

                OutlinedTextField(
                    value = typeOfIndustry,
                    onValueChange = { typeOfIndustry = it },
                    label = { Text("Industry Category", color = TextSecondaryDark) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimaryDark,
                        unfocusedTextColor = TextPrimaryDark,
                        focusedBorderColor = CobaltAccent,
                        unfocusedBorderColor = BorderColorDark
                    )
                )

                OutlinedTextField(
                    value = fullAddress,
                    onValueChange = { fullAddress = it },
                    label = { Text("Physical Address", color = TextSecondaryDark) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimaryDark,
                        unfocusedTextColor = TextPrimaryDark,
                        focusedBorderColor = CobaltAccent,
                        unfocusedBorderColor = BorderColorDark
                    )
                )

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("Phone Contacts / WhatsApp No", color = TextSecondaryDark) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimaryDark,
                        unfocusedTextColor = TextPrimaryDark,
                        focusedBorderColor = CobaltAccent,
                        unfocusedBorderColor = BorderColorDark
                    )
                )

                OutlinedTextField(
                    value = emailAddress,
                    onValueChange = { emailAddress = it },
                    label = { Text("Email Contact", color = TextSecondaryDark) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimaryDark,
                        unfocusedTextColor = TextPrimaryDark,
                        focusedBorderColor = CobaltAccent,
                        unfocusedBorderColor = BorderColorDark
                    )
                )

                OutlinedTextField(
                    value = contactPerson,
                    onValueChange = { contactPerson = it },
                    label = { Text("Key Decision Maker / Department", color = TextSecondaryDark) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimaryDark,
                        unfocusedTextColor = TextPrimaryDark,
                        focusedBorderColor = CobaltAccent,
                        unfocusedBorderColor = BorderColorDark
                    )
                )

                OutlinedTextField(
                    value = numberOfEmployees,
                    onValueChange = { numberOfEmployees = it },
                    label = { Text("Workforce Size (e.g. 50-100)", color = TextSecondaryDark) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimaryDark,
                        unfocusedTextColor = TextPrimaryDark,
                        focusedBorderColor = CobaltAccent,
                        unfocusedBorderColor = BorderColorDark
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        val edited = lead.copy(
                            companyName = companyName,
                            typeOfIndustry = typeOfIndustry,
                            fullAddress = fullAddress,
                            phoneNumber = phoneNumber.ifBlank { null },
                            emailAddress = emailAddress.ifBlank { null },
                            contactPerson = contactPerson.ifBlank { null },
                            numberOfEmployees = numberOfEmployees.ifBlank { null }
                        )
                        onSave(edited)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary)
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Simulated Extracted Leads JSON", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "Leads exported to Clipboard (Minified JSON).", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Failed to copy: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun dialIntent(context: Context, number: String) {
    try {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$number")
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Launcher dialer failed.", Toast.LENGTH_SHORT).show()
    }
}

private fun emailIntent(context: Context, email: String) {
    try {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$email")
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Launcher email composer failed.", Toast.LENGTH_SHORT).show()
    }
}
