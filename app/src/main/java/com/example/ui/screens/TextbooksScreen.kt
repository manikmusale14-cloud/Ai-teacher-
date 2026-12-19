package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BookStorageHelper
import com.example.data.ClassroomSubject
import com.example.data.GuruTaiRepository
import com.example.data.SpeakLanguage
import com.example.data.UploadedBookEntity
import com.example.ui.GuruTaiViewModel
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.PraiseGreen
import com.example.ui.theme.SaffronPrimary

private sealed interface PendingUploadSource {
    data class PdfUri(val uri: Uri, val suggestedName: String) : PendingUploadSource
    data class ImageUri(val uri: Uri, val suggestedName: String) : PendingUploadSource
    data class CameraBitmap(val bitmap: Bitmap) : PendingUploadSource
}

@Composable
fun TextbooksScreen(
    viewModel: GuruTaiViewModel,
    onOpenClassroom: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val context = LocalContext.current
    val uploadedBooks by viewModel.uploadedBooks.collectAsStateWithLifecycle()
    val isUploading by viewModel.isUploadingBook.collectAsStateWithLifecycle()
    val parsingBookId by viewModel.parsingBookId.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()
    val activeViewerBook by viewModel.activeBookForViewer.collectAsStateWithLifecycle()
    val viewerPageIndex by viewModel.viewerPageIndex.collectAsStateWithLifecycle()
    val viewerPageBitmap by viewModel.viewerPageBitmap.collectAsStateWithLifecycle()
    val isLoadingViewerPage by viewModel.isLoadingViewerPage.collectAsStateWithLifecycle()

    var pendingSource by remember { mutableStateOf<PendingUploadSource?>(null) }
    var editingBook by remember { mutableStateOf<UploadedBookEntity?>(null) }
    var replacingBook by remember { mutableStateOf<UploadedBookEntity?>(null) }
    var expandedBookId by remember { mutableStateOf<Long?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSubjectFilter by remember { mutableStateOf("All") }

    // File pickers (Play Policy compliant — SAF OpenDocument + Photo Picker + Camera preview)
    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val name = BookStorageHelper.resolveDisplayName(context, uri)
                ?.substringBeforeLast('.') ?: "नवीन PDF पुस्तक"
            pendingSource = PendingUploadSource.PdfUri(uri, name)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val name = BookStorageHelper.resolveDisplayName(context, uri)
                ?.substringBeforeLast('.') ?: "नवीन फोटो पान"
            pendingSource = PendingUploadSource.ImageUri(uri, name)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp: Bitmap? ->
        if (bmp != null) {
            pendingSource = PendingUploadSource.CameraBitmap(bmp)
        }
    }

    val replacePdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val target = replacingBook
        replacingBook = null
        if (uri != null && target != null) {
            viewModel.replacePdfBookFromUri(target.id, uri)
        }
    }

    val replacePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val target = replacingBook
        replacingBook = null
        if (uri != null && target != null) {
            viewModel.replaceImageBookFromUri(target.id, uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraLauncher.launch(null)
        } else {
            viewModel.showError("कॅमेरा परवानगी नाकारली आहे. तुम्ही गॅलरीमधून फोटो निवडू शकता किंवा सेटिंग्जमधून परवानगी द्या.")
        }
    }

    // Full-screen in-app PDF / Image Page Viewer & Explainer
    activeViewerBook?.let { book ->
        BookPageViewerScreen(
            book = book,
            pageIndex = viewerPageIndex,
            pageBitmap = viewerPageBitmap,
            isLoadingPage = isLoadingViewerPage,
            onBack = { viewModel.closeBookViewer() },
            onPrevPage = { viewModel.loadViewerPage(book, viewerPageIndex - 1) },
            onNextPage = { viewModel.loadViewerPage(book, viewerPageIndex + 1) },
            onExplainPage = { lang, question ->
                viewModel.explainCurrentViewerPage(
                    preferredLang = lang,
                    customQuestion = question,
                    onOpenClassroom = onOpenClassroom
                )
            },
            contentPadding = contentPadding
        )
        return
    }

    val subjectFilterOptions = remember(uploadedBooks) {
        val core7 = ClassroomSubject.entries.map { it.nameEn }
        val custom = uploadedBooks.map { it.subjectTag.trim() }
            .filter { tag -> tag.isNotBlank() && core7.none { it.equals(tag, ignoreCase = true) } }
            .distinct()
        listOf("All") + core7 + custom
    }

    val filteredBooks = remember(uploadedBooks, searchQuery, selectedSubjectFilter) {
        val q = searchQuery.trim().lowercase()
        uploadedBooks.filter { book ->
            val matchesSubject = selectedSubjectFilter == "All" ||
                book.subjectTag.equals(selectedSubjectFilter, ignoreCase = true) ||
                ClassroomSubject.entries.firstOrNull { it.nameEn.equals(selectedSubjectFilter, ignoreCase = true) }
                    ?.nameMr?.let { book.subjectTag.contains(it, ignoreCase = true) || book.title.contains(it, ignoreCase = true) } == true
            val matchesSearch = q.isEmpty() ||
                book.title.lowercase().contains(q) ||
                book.subjectTag.lowercase().contains(q) ||
                book.originalFileName.lowercase().contains(q)
            matchesSubject && matchesSearch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "माझी अमर्यादित पुस्तके (Any Subject)",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "कोणत्याही विषयाची, इयत्तेची कितीही PDF पुस्तके किंवा फोटो जोडा — सर्व कायमचे सेव्ह राहतील व MY AI TEACHER सोप्या मराठी/हिंदी/इंग्रजीत शिकवतील!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Upload Action Panel (Unlimited PDF, Gallery Image, Camera Photo)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, SaffronPrimary.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "नवीन पुस्तक, PDF किंवा फोटो जोडा (अमर्यादित)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SaffronPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            enabled = !isUploading,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("add_unlimited_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(5.dp))
                            Text("PDF जोडा", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isUploading,
                            colors = ButtonDefaults.buttonColors(containerColor = PeacockTeal),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("add_unlimited_image_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(5.dp))
                            Text("फोटो जोडा", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) cameraLauncher.launch(null)
                            else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        enabled = !isUploading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_unlimited_camera_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("कॅमेऱ्याने पुस्तकाचे पान काढा")
                    }

                    if (isUploading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Text("फाईल कायमची सेव्ह होत आहे...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (errorMsg != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // 7-Subject Quick Filter Chips + Any Custom Subject Tags
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                subjectFilterOptions.forEach { option ->
                    FilterChip(
                        selected = selectedSubjectFilter == option,
                        onClick = { selectedSubjectFilter = option },
                        label = {
                            val labelMr = ClassroomSubject.entries
                                .firstOrNull { it.nameEn == option }?.nameMr
                            Text(if (option == "All") "सर्व (All)" else labelMr ?: option, maxLines = 1)
                        },
                        modifier = Modifier.testTag("subject_filter_${option.lowercase()}")
                    )
                }
            }
        }

        // Search bar when user has books
        if (uploadedBooks.size >= 2) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("पुस्तक किंवा विषय शोधा...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Count chip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "सेव्ह केलेली पुस्तके आणि पाने (${uploadedBooks.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Unlimited",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (filteredBooks.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("📚", fontSize = 48.sp)
                        Text(
                            text = "अजून कोणतेही पुस्तक किंवा फोटो जोडलेला नाही",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "वरच्या बटणाने कोणत्याही विषयाची (मराठी, हिंदी, English, गणित, विज्ञान, इतिहास, भूगोल, व्याकरण, गोष्टी किंवा कोणतीही PDF/इमेज) अपलोड करा!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filteredBooks, key = { it.id }) { book ->
                val chapters = GuruTaiRepository.fromJsonArray(book.chaptersJson)
                val completedSet = GuruTaiRepository.fromJsonArray(book.completedChaptersJson).toSet()
                val progress = if (book.totalChapters > 0) {
                    (book.completedCount.toFloat() / book.totalChapters.toFloat()).coerceIn(0f, 1f)
                } else 0f
                val isPdf = book.mimeType == "application/pdf"
                val isParsing = parsingBookId == book.id
                val isExpanded = expandedBookId == book.id
                val langLabel = SpeakLanguage.entries.firstOrNull { it.code == book.preferredLanguageCode }?.label ?: "मराठी"

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                        .testTag("uploaded_book_card_${book.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isPdf) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.secondaryContainer
                                    )
                            ) {
                                Icon(
                                    imageVector = if (isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.Image,
                                    contentDescription = if (isPdf) "PDF Book" else "Uploaded Image",
                                    tint = if (isPdf) SaffronPrimary else PeacockTeal,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = book.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (book.subjectTag.isNotBlank()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = book.subjectTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isPdf) "${book.pageCount} पाने • ${BookStorageHelper.formatFileSize(book.fileSizeBytes)} • $langLabel"
                                        else "इमेज • ${BookStorageHelper.formatFileSize(book.fileSizeBytes)} • $langLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(onClick = { editingBook = book }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename book", tint = PeacockTeal)
                            }
                            IconButton(onClick = { viewModel.deleteUploadedBook(book.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete book", tint = MaterialTheme.colorScheme.error)
                            }
                        }

                        if (book.totalChapters > 0) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "प्रगती: ${book.completedCount}/${book.totalChapters} प्रकरणे",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${(progress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PeacockTeal
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = if (progress >= 1f) PraiseGreen else PeacockTeal,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }

                        // Primary Actions: Open & Explain Page + AI Chapters + Replace File
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.openBookInViewer(book) },
                                colors = ButtonDefaults.buttonColors(containerColor = PeacockTeal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("open_book_${book.id}")
                            ) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(5.dp))
                                Text("पाने पहा व शिका", maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = {
                                    viewModel.parseUploadedBookChapters(book)
                                    expandedBookId = book.id
                                },
                                enabled = !isParsing,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(0.8f)
                                    .height(48.dp)
                                    .testTag("parse_book_chapters_${book.id}")
                            ) {
                                if (isParsing) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("प्रकरणे", maxLines = 1)
                                }
                            }
                        }

                        TextButton(
                            onClick = {
                                replacingBook = book
                                if (isPdf) {
                                    replacePdfPicker.launch(arrayOf("application/pdf"))
                                } else {
                                    replacePhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("replace_book_${book.id}")
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp), tint = SaffronPrimary)
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = if (isPdf) "PDF बदला (Replace)" else "फोटो बदला (Replace)",
                                color = SaffronPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        if (chapters.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { expandedBookId = if (isExpanded) null else book.id }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "AI ने शोधलेली प्रकरणे (${chapters.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PeacockTeal
                                )
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (isExpanded) "Collapse chapters" else "Expand chapters",
                                    tint = PeacockTeal
                                )
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    chapters.forEach { chapter ->
                                        val done = chapter in completedSet
                                        Surface(
                                            color = if (done) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                IconButton(onClick = { viewModel.toggleUploadedBookChapter(book.id, chapter) }) {
                                                    Icon(
                                                        imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                        contentDescription = "Mark complete",
                                                        tint = if (done) PraiseGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    text = chapter,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable {
                                                            viewModel.teachUploadedBookChapter(book, chapter, onOpenClassroom)
                                                        }
                                                )
                                                TextButton(onClick = {
                                                    viewModel.teachUploadedBookChapter(book, chapter, onOpenClassroom)
                                                }) {
                                                    Text("शिकवा")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add New Book Details Dialog (Any Title, Any Optional Subject, Any Explanation Language)
    pendingSource?.let { source ->
        val defaultName = when (source) {
            is PendingUploadSource.PdfUri -> source.suggestedName
            is PendingUploadSource.ImageUri -> source.suggestedName
            is PendingUploadSource.CameraBitmap -> "कॅमेरा पान"
        }
        var title by remember(source) { mutableStateOf(defaultName) }
        var subjectTag by remember(source) { mutableStateOf("") }
        var selectedLang by remember(source) { mutableStateOf(SpeakLanguage.MARATHI) }

        AlertDialog(
            onDismissRequest = { pendingSource = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("पुस्तक / फोटोची माहिती") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("पुस्तक किंवा धड्याचे नाव") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subjectTag,
                        onValueChange = { subjectTag = it },
                        label = { Text("कोणताही विषय / इयत्ता (ऐच्छिक)") },
                        placeholder = { Text("उदा. विज्ञान, इंग्रजी, GK, गणित...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("MY AI TEACHER ने कोणत्या सोप्या भाषेत समजावे?", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SpeakLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = selectedLang == lang,
                                onClick = { selectedLang = lang },
                                label = { Text(lang.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (source) {
                            is PendingUploadSource.PdfUri -> viewModel.addPdfBookFromUri(
                                uri = source.uri,
                                title = title.trim(),
                                subjectTag = subjectTag.trim(),
                                preferredLang = selectedLang,
                                explainImmediatelyOnClassroom = false
                            )
                            is PendingUploadSource.ImageUri -> viewModel.addImageBookFromUri(
                                uri = source.uri,
                                title = title.trim(),
                                subjectTag = subjectTag.trim(),
                                preferredLang = selectedLang,
                                explainImmediatelyOnClassroom = false
                            )
                            is PendingUploadSource.CameraBitmap -> viewModel.addImageBookFromBitmap(
                                bitmap = source.bitmap,
                                title = title.trim(),
                                subjectTag = subjectTag.trim(),
                                preferredLang = selectedLang,
                                explainImmediatelyOnClassroom = false
                            )
                        }
                        pendingSource = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary)
                ) {
                    Text("सेव्ह करा")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            when (source) {
                                is PendingUploadSource.PdfUri -> viewModel.addPdfBookFromUri(
                                    uri = source.uri,
                                    title = title.trim(),
                                    subjectTag = subjectTag.trim(),
                                    preferredLang = selectedLang,
                                    explainImmediatelyOnClassroom = true,
                                    onReadyForClassroom = onOpenClassroom
                                )
                                is PendingUploadSource.ImageUri -> viewModel.addImageBookFromUri(
                                    uri = source.uri,
                                    title = title.trim(),
                                    subjectTag = subjectTag.trim(),
                                    preferredLang = selectedLang,
                                    explainImmediatelyOnClassroom = true,
                                    onReadyForClassroom = onOpenClassroom
                                )
                                is PendingUploadSource.CameraBitmap -> viewModel.addImageBookFromBitmap(
                                    bitmap = source.bitmap,
                                    title = title.trim(),
                                    subjectTag = subjectTag.trim(),
                                    preferredLang = selectedLang,
                                    explainImmediatelyOnClassroom = true,
                                    onReadyForClassroom = onOpenClassroom
                                )
                            }
                            pendingSource = null
                        }
                    ) {
                        Text("आत्ताच शिका!")
                    }
                    TextButton(onClick = { pendingSource = null }) {
                        Text("रद्द")
                    }
                }
            }
        )
    }

    // Rename / Edit Book Dialog
    editingBook?.let { book ->
        var draftTitle by remember(book.id) { mutableStateOf(book.title) }
        var draftSubject by remember(book.id) { mutableStateOf(book.subjectTag) }
        var draftLang by remember(book.id) {
            mutableStateOf(
                SpeakLanguage.entries.firstOrNull { it.code == book.preferredLanguageCode }
                    ?: SpeakLanguage.MARATHI
            )
        }
        AlertDialog(
            onDismissRequest = { editingBook = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("पुस्तकाची माहिती बदला") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("पुस्तकाचे नाव") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftSubject,
                        onValueChange = { draftSubject = it },
                        label = { Text("विषय / टॅग (ऐच्छिक)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SpeakLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = draftLang == lang,
                                onClick = { draftLang = lang },
                                label = { Text(lang.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateUploadedBookDetails(book.id, draftTitle.trim(), draftSubject.trim(), draftLang)
                    editingBook = null
                }) {
                    Text("जतन करा")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingBook = null }) { Text("रद्द करा") }
            }
        )
    }
}

@Composable
private fun BookPageViewerScreen(
    book: UploadedBookEntity,
    pageIndex: Int,
    pageBitmap: Bitmap?,
    isLoadingPage: Boolean,
    onBack: () -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onExplainPage: (SpeakLanguage, String) -> Unit,
    contentPadding: PaddingValues
) {
    BackHandler(onBack = onBack)

    var selectedLang by remember(book.id) {
        mutableStateOf(
            SpeakLanguage.entries.firstOrNull { it.code == book.preferredLanguageCode }
                ?: SpeakLanguage.MARATHI
        )
    }
    var customQuestion by remember { mutableStateOf("") }
    val isPdf = book.mimeType == "application/pdf"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(
                top = contentPadding.calculateTopPadding() + 6.dp,
                bottom = contentPadding.calculateBottomPadding() + 12.dp,
                start = 14.dp,
                end = 14.dp
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to library")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isPdf) "पान ${pageIndex + 1} / ${book.pageCount}" else "सेव्ह केलेला फोटो",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isPdf && book.pageCount > 1) {
                IconButton(onClick = onPrevPage, enabled = pageIndex > 0) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Previous page")
                }
                IconButton(onClick = onNextPage, enabled = pageIndex < book.pageCount - 1) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Next page")
                }
            }
        }

        // Page preview canvas
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
        ) {
            when {
                isLoadingPage -> CircularProgressIndicator(color = PeacockTeal)
                pageBitmap != null -> Image(
                    bitmap = pageBitmap.asImageBitmap(),
                    contentDescription = "Book page ${pageIndex + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(6.dp)
                )
                else -> Text("हे पान लोड करता आले नाही.", color = MaterialTheme.colorScheme.error)
            }
        }

        // Language picker for super simple kid-friendly explanation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("भाषा:", style = MaterialTheme.typography.labelLarge)
            SpeakLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = selectedLang == lang,
                    onClick = { selectedLang = lang },
                    label = { Text(lang.label) }
                )
            }
        }

        OutlinedTextField(
            value = customQuestion,
            onValueChange = { customQuestion = it },
            placeholder = { Text("खास प्रश्न असेल तर लिहा (ऐच्छिक)...") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { onExplainPage(selectedLang, customQuestion.trim()) },
            enabled = pageBitmap != null && !isLoadingPage,
            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("explain_viewer_page_button")
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("MY AI TEACHER, हे पान सोप्या ${selectedLang.label} भाषेत समजावा!")
        }
    }
}
