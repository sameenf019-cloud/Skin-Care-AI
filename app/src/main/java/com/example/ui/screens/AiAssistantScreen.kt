package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppLanguage
import com.example.model.ChatMessage
import com.example.ui.components.BotanicalCard
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.theme.BlushPinkDeep
import com.example.ui.theme.BlushPinkSoft
import com.example.ui.theme.SageGreenDeep
import com.example.ui.theme.SageGreenMist
import com.example.ui.theme.SageGreenSoft
import com.example.viewmodel.AiChatUiState
import com.example.viewmodel.SkincareDashboardData

@Composable
fun AiAssistantScreen(
    data: SkincareDashboardData,
    messages: List<ChatMessage>,
    chatState: AiChatUiState,
    pendingPhotoUri: Uri?,
    prefillPrompt: String?,
    onPrefillConsumed: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onSetPendingPhoto: (Uri?) -> Unit,
    onSendMessage: (String, Uri?) -> Unit,
    onClearChat: () -> Unit
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var selectedLang by remember(data.profile.language) {
        mutableStateOf(AppLanguage.fromRaw(data.profile.language))
    }
    var showPhotoConsentDialog by remember { mutableStateOf(false) }
    var candidatePhotoUri by remember { mutableStateOf<Uri?>(null) }

    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            candidatePhotoUri = uri
            showPhotoConsentDialog = true
        }
    }

    LaunchedEffect(prefillPrompt) {
        if (!prefillPrompt.isNullOrBlank()) {
            inputText = prefillPrompt
            onPrefillConsumed()
        }
    }

    LaunchedEffect(messages.size, chatState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val starterPrompts = if (selectedLang == AppLanguage.ROMAN_URDU) {
        listOf(
            "Meri ${data.profile.skinType} skin ke liye gentle routine batayein",
            "Niacinamide aur Hyaluronic Acid ka kya faida hai?",
            "Kaun se ingredients ek saath lagane se irritation ho sakti hai?",
            "Naya skincare product ahista ahista kaise shuru karein?"
        )
    } else {
        listOf(
            "Build a gentle routine for my ${data.profile.skinType.lowercase()} skin",
            "Explain Niacinamide, Hyaluronic Acid, Salicylic Acid & Retinoids",
            "Check my routine for irritating ingredient combinations",
            "How do I introduce a new active product gradually?"
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Header + Language Switcher
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Skincare Assistant",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Powered by Gemini • Personalized to your profile",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("clear_ai_chat_button")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Start new conversation")
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AppLanguage.entries.forEachIndexed { idx, lang ->
                        SegmentedButton(
                            selected = selectedLang == lang,
                            onClick = {
                                selectedLang = lang
                                onLanguageChange(lang)
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, AppLanguage.entries.size),
                            modifier = Modifier.testTag("ai_lang_${lang.name.lowercase()}")
                        ) {
                            Text(lang.label)
                        }
                    }
                }

                MedicalDisclaimerBanner(compact = true)
            }

            // Messages or Empty State
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty() && chatState is AiChatUiState.Idle) {
                    item {
                        BotanicalCard(containerColor = SageGreenMist) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_skincare_botanical),
                                    contentDescription = "Botanical skincare consultation illustration",
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (selectedLang == AppLanguage.ROMAN_URDU) {
                                            "Assalam-o-Alaikum, ${data.profile.displayName}!"
                                        } else {
                                            "Hi ${data.profile.displayName}, let's care for your skin gently."
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SageGreenDeep
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (selectedLang == AppLanguage.ROMAN_URDU) {
                                            "Apne skin concerns, ingredients, ya routine ke baare mein poochein. Yeh sirf general guidance hai — medical diagnosis nahi."
                                        } else {
                                            "Ask about ingredients, product labels, gentle routines, or soothing care in English or Roman Urdu."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    ChatBubble(message = msg)
                }

                if (chatState is AiChatUiState.Loading) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(
                                text = "SkinCare AI is thinking...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (chatState is AiChatUiState.Streaming) {
                    item {
                        ChatBubble(
                            message = ChatMessage(
                                id = "streaming",
                                isUser = false,
                                text = chatState.partialText,
                                timestampLabel = "Writing..."
                            )
                        )
                    }
                }

                if (chatState is AiChatUiState.Error) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = chatState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            // Starter Prompt Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(starterPrompts) { suggestion ->
                    SuggestionChip(
                        onClick = { inputText = suggestion },
                        label = {
                            Text(
                                text = suggestion,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }

            // Pending consented photo chip
            if (pendingPhotoUri != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = pendingPhotoUri,
                        contentDescription = "Selected skincare photo",
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Photo attached (consent confirmed)",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onSetPendingPhoto(null) }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Remove attached photo")
                    }
                }
            }

            // Input Row
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("ai_attach_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = "Attach photo with consent"
                        )
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                if (selectedLang == AppLanguage.ROMAN_URDU) {
                                    "Apna skincare sawal likhein..."
                                } else {
                                    "Ask about ingredients, routine, or labels..."
                                }
                            )
                        },
                        maxLines = 4,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_chat_input"),
                        shape = RoundedCornerShape(20.dp)
                    )

                    val isSending = chatState is AiChatUiState.Loading || chatState is AiChatUiState.Streaming
                    Surface(
                        onClick = {
                            if (!isSending && (inputText.isNotBlank() || pendingPhotoUri != null)) {
                                val textToSend = inputText
                                inputText = ""
                                onSendMessage(textToSend, pendingPhotoUri)
                            }
                        },
                        enabled = !isSending && (inputText.isNotBlank() || pendingPhotoUri != null),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Send,
                                contentDescription = "Send message to SkinCare AI",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPhotoConsentDialog && candidatePhotoUri != null) {
        AlertDialog(
            onDismissRequest = {
                showPhotoConsentDialog = false
                candidatePhotoUri = null
            },
            icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
            title = { Text("Photo Sharing Consent") },
            text = {
                Text(
                    "Your skin progress photos stay private on your device by default. Do you consent to sending this photo to Gemini AI via Firebase AI Logic for general skincare tips?\n\nNote: Skin photos cannot diagnose medical conditions. Consult a qualified dermatologist for persistent or severe symptoms."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetPendingPhoto(candidatePhotoUri)
                        showPhotoConsentDialog = false
                        candidatePhotoUri = null
                    },
                    modifier = Modifier.testTag("confirm_ai_photo_consent")
                ) {
                    Text("I Consent")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPhotoConsentDialog = false
                        candidatePhotoUri = null
                    }
                ) {
                    Text("Keep Private")
                }
            }
        )
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (message.isUser) 20.dp else 6.dp,
                bottomEnd = if (message.isUser) 6.dp else 20.dp
            ),
            color = if (message.isUser) SageGreenSoft else MaterialTheme.colorScheme.surface,
            border = if (message.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!message.attachedImageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = Uri.parse(message.attachedImageUri),
                        contentDescription = "Attached skincare photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.isUser) SageGreenDeep else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message.timestampLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (message.isUser) SageGreenDeep.copy(alpha = 0.7f) else BlushPinkDeep.copy(alpha = 0.7f)
                )
            }
        }
    }
}
