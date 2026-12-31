package ir.mizkar.hooshmand

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.TextSnippet
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalLayoutDirection provides LayoutDirection.Rtl
                    ) {
                        MizkarApp()
                    }
                }
            }
        }
    }
}

private data class ToolItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val available: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MizkarApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showPdfTool by remember { mutableStateOf(false) }
    var showOcrTool by remember { mutableStateOf(false) }
    var showPdfManager by remember { mutableStateOf(false) }
    var showTableTool by remember { mutableStateOf(false) }
    var showAnalysisTool by remember { mutableStateOf(false) }

    val tools = listOf(
        ToolItem("اسکن و ساخت PDF", "اسکن خودکار برگه یا تبدیل عکس به PDF", Icons.Outlined.DocumentScanner, true),
        ToolItem("تبدیل عکس و PDF به متن", "تشخیص متن فارسی و انگلیسی و خروجی فایل", Icons.Outlined.TextSnippet, true),
        ToolItem("ویرایش و ادغام PDF", "ادغام فایل‌ها، جابه‌جایی و حذف صفحات", Icons.Outlined.PictureAsPdf, true),
        ToolItem("تبدیل متن به جدول Excel", "چیدن داده‌های جداشده در ستون‌ها و ردیف‌ها", Icons.Outlined.TableChart, true),
        ToolItem("آرشیو اسناد", "مدیریت فایل‌های ذخیره‌شده", Icons.Outlined.FolderOpen, true),
        ToolItem("تحلیل متن", "خلاصه استخراجی، کلیدواژه‌ها و آمار متن", Icons.Outlined.Description, true)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            when { showPdfTool -> "ساخت PDF"; showOcrTool -> "استخراج متن"; showPdfManager -> "مدیریت PDF"; showTableTool -> "جدول‌ساز"; showAnalysisTool -> "تحلیل متن"; else -> "میزکار هوشمند" },
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            when { showPdfTool -> "تبدیل چند تصویر به یک سند"; showOcrTool -> "تشخیص متن فارسی و انگلیسی"; showPdfManager -> "ادغام فایل‌های PDF"; showTableTool -> "ساخت جدول و خروجی Excel"; showAnalysisTool -> "خلاصه استخراجی، کلیدواژه و آمار متن"; else -> "ابزارهای حرفه‌ای اسناد" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    if (showPdfTool || showOcrTool || showPdfManager || showTableTool || showAnalysisTool) {
                        Text(
                            "بازگشت",
                            modifier = Modifier
                                .clickable { showPdfTool = false; showOcrTool = false; showPdfManager = false; showTableTool = false; showAnalysisTool = false }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (!showPdfTool && !showOcrTool && !showPdfManager && !showTableTool && !showAnalysisTool) {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                        label = { Text("خانه") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                        label = { Text("فایل‌ها") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                        label = { Text("تنظیمات") }
                    )
                }
            }
        }
    ) { innerPadding ->
        when {
            showTableTool -> TableMakerScreen(modifier = Modifier.padding(innerPadding))
            showAnalysisTool -> SmartAnalysisScreen(modifier = Modifier.padding(innerPadding))
            showOcrTool -> OcrScreen(modifier = Modifier.padding(innerPadding))
            showPdfManager -> PdfManagerScreen(modifier = Modifier.padding(innerPadding))
            showPdfTool -> ImageToPdfScreen(
                modifier = Modifier.padding(innerPadding),
                onBack = { showPdfTool = false }
            )
            selectedTab == 0 -> Dashboard(
                tools = tools,
                onToolClick = { index ->
                    if (index == 0) showPdfTool = true else if (index == 1) showOcrTool = true else if (index == 2) showPdfManager = true else if (index == 3) showTableTool = true else if (index == 4) selectedTab = 1 else if (index == 5) showAnalysisTool = true
                },
                modifier = Modifier.padding(innerPadding)
            )
            selectedTab == 1 -> ArchiveScreen(modifier = Modifier.padding(innerPadding))
            else -> SimpleStatePage(
                title = "تنظیمات",
                message = "تنظیمات زبان، ظاهر، حریم خصوصی و حساب حرفه‌ای در مراحل بعدی اضافه می‌شوند.",
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
private fun Dashboard(
    tools: List<ToolItem>,
    onToolClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF142B46)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    "از عکس و سند تا فایل آماده",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    "اسکن، استخراج متن، ویرایش PDF و ساخت فایل‌های قابل استفاده",
                    color = Color(0xFFD4E3F3),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        Text("چه کاری می‌خواهی انجام بدهی؟", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(tools.size) { index ->
                ToolCard(tools[index], onClick = if (tools[index].available) ({ onToolClick(index) }) else null)
            }
        }
    }
}

@Composable
private fun ToolCard(item: ToolItem, onClick: (() -> Unit)?) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(13.dp))
                    .padding(10.dp)
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Column {
                Text(item.title, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(3.dp))
                Text(
                    if (item.available) item.subtitle else "در حال توسعه",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ImageToPdfScreen(modifier: Modifier = Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedUris = remember { mutableStateListOf<Uri>() }
    var status by remember { mutableStateOf("برای شروع، یک یا چند تصویر انتخاب کن.") }
    var isWorking by remember { mutableStateOf(false) }
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        selectedUris.clear()
        selectedUris.addAll(uris)
        status = if (uris.isEmpty()) {
            "تصویری انتخاب نشد."
        } else {
            "${uris.size} تصویر انتخاب شد. ترتیب انتخاب تصاویر، ترتیب صفحات PDF خواهد بود."
        }
    }

    val documentScanner = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val pages = scanResult?.pages?.map { it.imageUri }.orEmpty()
            if (pages.isNotEmpty()) {
                selectedUris.addAll(pages)
                status = "${pages.size} صفحه اسکن و به فهرست PDF اضافه شد."
            } else {
                status = "اسکن پایان یافت اما تصویری دریافت نشد."
            }
        } else if (result.resultCode != Activity.RESULT_CANCELED) {
            status = "اسکن سند ناموفق بود. دوباره تلاش کن."
        }
    }

    fun startDocumentScan() {
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(20)
            .setResultFormats(
                GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                GmsDocumentScannerOptions.RESULT_FORMAT_PDF
            )
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(context as Activity)
            .addOnSuccessListener { intentSender ->
                documentScanner.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener { error ->
                status = "راه‌اندازی اسکنر ناموفق بود: ${error.localizedMessage ?: "خطای نامشخص"}"
            }
    }
    val pdfCreator = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destination ->
        if (destination != null && selectedUris.isNotEmpty()) {
            isWorking = true
            status = "در حال ساخت PDF..."
            val images = selectedUris.toList()
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        PdfExporter.createPdf(context.contentResolver, images, destination)
                    }
                }
                isWorking = false
                status = result.fold(
                    onSuccess = {
                        runCatching {
                            context.contentResolver.takePersistableUriPermission(
                                destination,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            )
                        }
                        ArchiveStore.add(context, destination)
                        "PDF با موفقیت ذخیره و به آرشیو اسناد اضافه شد."
                    },
                    onFailure = { error -> "ساخت PDF ناموفق بود: ${error.localizedMessage ?: "خطای ناشناخته"}" }
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
                Text("ساخت PDF چندصفحه‌ای", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "چند تصویر را از گوشی انتخاب کن تا هر تصویر به یک صفحه A4 تبدیل شود.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Button(
            onClick = { startDocumentScan() },
            enabled = !isWorking,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Outlined.DocumentScanner, contentDescription = null)
            Text("  اسکن حرفه‌ای: تشخیص گوشه‌ها، برش و صاف‌سازی خودکار")
        }
        OutlinedButton(
            onClick = { imagePicker.launch(arrayOf("image/*")) },
            enabled = !isWorking,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Outlined.DocumentScanner, contentDescription = null)
            Text("  انتخاب تصاویر از گوشی")
        }

        Text(
            "تعداد تصاویر انتخاب‌شده: ${selectedUris.size}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        if (selectedUris.isNotEmpty()) {
            Text("ترتیب صفحات PDF", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 190.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                selectedUris.forEachIndexed { index, uri ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("صفحه ${index + 1}", fontWeight = FontWeight.Medium)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val item = selectedUris.removeAt(index)
                                        selectedUris.add(index - 1, item)
                                    },
                                    enabled = index > 0 && !isWorking,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) { Text("↑") }
                                OutlinedButton(
                                    onClick = {
                                        val item = selectedUris.removeAt(index)
                                        selectedUris.add(index + 1, item)
                                    },
                                    enabled = index < selectedUris.lastIndex && !isWorking,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) { Text("↓") }
                                OutlinedButton(
                                    onClick = {
                                        selectedUris.removeAt(index)
                                        status = "صفحه از فهرست حذف شد."
                                    },
                                    enabled = !isWorking,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) { Text("حذف") }
                            }
                        }
                    }
                }
            }
        }

        if (selectedUris.isNotEmpty()) {
            OutlinedButton(
                onClick = {
                    selectedUris.clear()
                    status = "انتخاب تصاویر پاک شد."
                },
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("پاک کردن انتخاب")
            }
        }

        Button(
            onClick = { pdfCreator.launch("Mizkar-Document.pdf") },
            enabled = selectedUris.isNotEmpty() && !isWorking,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isWorking) {
                CircularProgressIndicator()
            } else {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                Text("  ساخت و ذخیره PDF")
            }
        }

        Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Text(
            "اسکن هوشمند با تشخیص لبه و اصلاح خودکار پرسپکتیو از سرویس اسکنر دستگاه استفاده می‌کند؛ برای اجرای آن اتصال اینترنت و Google Play services ممکن است لازم باشد.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PdfManagerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selected = remember { mutableStateListOf<Uri>() }
    var status by remember { mutableStateOf("چند فایل PDF را به‌ترتیب دلخواه انتخاب کن.") }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        selected.clear()
        selected.addAll(uris)
        status = if (uris.isEmpty()) "فایلی انتخاب نشد." else "${uris.size} فایل انتخاب شد؛ ترتیب فهرست، ترتیب صفحات خروجی است."
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { destination ->
        if (destination != null && selected.isNotEmpty()) {
            busy = true
            status = "در حال ادغام PDFها؛ لطفاً برنامه را نبند..."
            val inputs = selected.toList()
            scope.launch {
                val result = runCatching { withContext(Dispatchers.IO) { PdfManager.merge(context.contentResolver, inputs, destination) } }
                busy = false
                result.onSuccess {
                    runCatching { ArchiveStore.add(context, destination) }
                    status = "ادغام با موفقیت انجام شد و فایل به آرشیو اضافه شد."
                }.onFailure { status = "ادغام ناموفق بود: ${it.localizedMessage ?: "خطای نامشخص"}" }
            }
        }
    }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("ادغام چند فایل PDF", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("فایل‌ها به‌ترتیب فهرست به یک PDF تبدیل می‌شوند. هر بار فقط یک صفحه پردازش می‌شود تا فشار حافظه کمتر بماند.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = { picker.launch(arrayOf("application/pdf")) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("انتخاب چند فایل PDF") }
        Text("فایل‌های انتخاب‌شده: ${selected.size}", fontWeight = FontWeight.SemiBold)
        if (selected.isNotEmpty()) {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(selected.toList(), key = { it.toString() }) { uri ->
                    val index = selected.indexOf(uri)
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("فایل ${index + 1}", fontWeight = FontWeight.Medium)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(onClick = { if (index > 0) { val item = selected.removeAt(index); selected.add(index - 1, item) } }, enabled = index > 0 && !busy, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("↑") }
                                OutlinedButton(onClick = { if (index < selected.lastIndex) { val item = selected.removeAt(index); selected.add(index + 1, item) } }, enabled = index < selected.lastIndex && !busy, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("↓") }
                                OutlinedButton(onClick = { selected.removeAt(index) }, enabled = !busy, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("حذف") }
                            }
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }
        Button(onClick = { save.launch("Merged-Document.pdf") }, enabled = selected.isNotEmpty() && !busy, modifier = Modifier.fillMaxWidth()) {
            if (busy) CircularProgressIndicator() else Text("ادغام و ذخیره PDF")
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable
private fun OcrScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedIsPdf by remember { mutableStateOf(false) }
    var recognizedText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("یک تصویر یا فایل PDF انتخاب کن.") }
    var busy by remember { mutableStateOf(false) }
    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedIsPdf = false
            recognizedText = ""
            status = "تصویر انتخاب شد. برای شروع استخراج متن بزن."
        }
    }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedIsPdf = true
            recognizedText = ""
            status = "فایل PDF انتخاب شد. متن تمام صفحات به‌ترتیب استخراج می‌شود."
        }
    }
    val wordSavePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    ) { destination ->
        if (destination != null && recognizedText.isNotBlank()) {
            busy = true
            status = "در حال ساخت فایل Word..."
            val content = recognizedText
            scope.launch {
                val result = runCatching { withContext(Dispatchers.IO) { DocxExporter.write(context.contentResolver, destination, content) } }
                busy = false
                status = result.fold(onSuccess = { "فایل Word با موفقیت ذخیره شد." }, onFailure = { "ساخت Word ناموفق بود: ${it.localizedMessage ?: "خطای نامشخص"}" })
            }
        }
    }

    val excelSavePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { destination ->
        if (destination != null && recognizedText.isNotBlank()) {
            busy = true
            status = "در حال ساخت فایل Excel..."
            val content = recognizedText
            scope.launch {
                val result = runCatching { withContext(Dispatchers.IO) { XlsxExporter.write(context.contentResolver, destination, content) } }
                busy = false
                status = result.fold(onSuccess = { "فایل Excel با موفقیت ذخیره شد." }, onFailure = { "ساخت Excel ناموفق بود: ${it.localizedMessage ?: "خطای نامشخص"}" })
            }
        }
    }
    val textSavePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { destination ->
        if (destination != null && recognizedText.isNotBlank()) {
            busy = true
            status = "در حال ذخیره فایل متنی..."
            val content = recognizedText
            scope.launch {
                val result = runCatching { withContext(Dispatchers.IO) { TxtExporter.write(context.contentResolver, destination, content) } }
                busy = false
                status = result.fold(onSuccess = { "فایل متنی با کدگذاری UTF-8 ذخیره شد." }, onFailure = { "ذخیره فایل متنی ناموفق بود: ${it.localizedMessage ?: "خطای نامشخص"}" })
            }
        }
    }
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("استخراج متن از تصویر و PDF", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("تشخیص متن فارسی و انگلیسی روی گوشی انجام می‌شود. دریافت اولیه مدل‌ها به اینترنت نیاز دارد؛ پس از آن پردازش آفلاین است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = { imagePicker.launch(arrayOf("image/*")) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (selectedUri != null && !selectedIsPdf) "تغییر تصویر" else "انتخاب تصویر")
        }
        OutlinedButton(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (selectedUri != null && selectedIsPdf) "تغییر PDF" else "انتخاب فایل PDF چندصفحه‌ای")
        }
        Button(
            onClick = {
                val uri = selectedUri ?: return@Button
                busy = true
                status = if (selectedIsPdf) "در حال استخراج متن صفحه‌به‌صفحه از PDF..." else "در حال آماده‌سازی مدل و تشخیص متن..."
                val isPdf = selectedIsPdf
                scope.launch {
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            if (isPdf) OcrEngine.recognizePdf(context, uri) else OcrEngine.recognize(context, uri)
                        }
                    }
                    busy = false
                    result.onSuccess {
                        recognizedText = it
                        status = "استخراج متن انجام شد. می‌توانی متن را ویرایش یا کپی کنی."
                    }.onFailure { error ->
                        status = "استخراج متن ناموفق بود: ${error.localizedMessage ?: "خطای نامشخص"}"
                    }
                }
            },
            enabled = selectedUri != null && !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (busy) CircularProgressIndicator() else Text("استخراج متن")
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (recognizedText.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(onClick = {
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("متن استخراج‌شده", recognizedText))
                    android.widget.Toast.makeText(context, "متن کپی شد.", android.widget.Toast.LENGTH_SHORT).show()
                }) { Text("کپی متن") }
                OutlinedButton(onClick = { wordSavePicker.launch("Extracted-Text.docx") }, enabled = !busy) { Text("ذخیره Word") }
                OutlinedButton(onClick = { excelSavePicker.launch("Extracted-Text.xlsx") }, enabled = !busy) { Text("ذخیره Excel") }
                OutlinedButton(onClick = { textSavePicker.launch("Extracted-Text.txt") }, enabled = !busy) { Text("ذخیره TXT") }
            }
            OutlinedTextField(
                value = recognizedText,
                onValueChange = { recognizedText = it },
                modifier = Modifier.fillMaxWidth().weight(1f),
                label = { Text("متن استخراج‌شده (قابل ویرایش)") },
                minLines = 8
            )
        }
    }
}
@Composable
private fun PdfPageEditorScreen(uri: Uri, onBack: () -> Unit, onSaved: (Uri) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val order = remember(uri) { mutableStateListOf<Int>() }
    var busy by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("در حال خواندن صفحات PDF...") }
    val savePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { destination ->
        if (destination != null && order.isNotEmpty()) {
            busy = true
            status = "در حال ساخت نسخه جدید PDF..."
            val requestedOrder = order.toList()
            scope.launch {
                val result = runCatching { withContext(Dispatchers.IO) { PdfManager.rewritePages(context.contentResolver, uri, destination, requestedOrder) } }
                busy = false
                result.onSuccess {
                    runCatching { context.contentResolver.takePersistableUriPermission(destination, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    onSaved(destination)
                    status = "نسخه ویرایش‌شده ذخیره شد و به آرشیو اضافه شد."
                }.onFailure { status = "ذخیره ناموفق بود: ${it.localizedMessage ?: "خطای نامشخص"}" }
            }
        }
    }
    androidx.compose.runtime.LaunchedEffect(uri) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val descriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: error("فایل PDF قابل خواندن نیست.")
                descriptor.use { fd -> android.graphics.pdf.PdfRenderer(fd).use { it.pageCount } }
            }
        }
        result.onSuccess { count ->
            order.clear()
            order.addAll((0 until count).toList())
            status = if (count > 0) "برای تغییر ترتیب از فلش‌ها استفاده کن؛ با حذف، صفحه از نسخه جدید کنار گذاشته می‌شود." else "این PDF صفحه‌ای ندارد."
        }.onFailure { status = it.localizedMessage ?: "خواندن PDF ناموفق بود." }
        busy = false
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("مدیریت صفحات PDF", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = onBack, enabled = !busy) { Text("بازگشت") }
        }
        Text("صفحه‌های فهرست‌شده: ${order.size}", fontWeight = FontWeight.SemiBold)
        if (order.isNotEmpty()) {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(order.toList(), key = { it }) { originalPage ->
                    val index = order.indexOf(originalPage)
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("صفحه خروجی ${index + 1}", fontWeight = FontWeight.SemiBold)
                                Text("صفحه اصلی ${originalPage + 1}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(onClick = { val item = order.removeAt(index); order.add(index - 1, item) }, enabled = index > 0 && !busy, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("↑") }
                                OutlinedButton(onClick = { val item = order.removeAt(index); order.add(index + 1, item) }, enabled = index < order.lastIndex && !busy, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("↓") }
                                OutlinedButton(onClick = { order.removeAt(index); status = "صفحه از نسخه خروجی حذف شد؛ فایل اصلی دست‌نخورده می‌ماند." }, enabled = !busy && order.size > 1, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("حذف") }
                            }
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }
        Button(onClick = { savePicker.launch("Edited-Document.pdf") }, enabled = order.isNotEmpty() && !busy, modifier = Modifier.fillMaxWidth()) {
            if (busy) CircularProgressIndicator() else Text("ذخیره نسخه جدید PDF")
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("فایل اصلی تغییر نمی‌کند؛ نسخه جدید با ترتیب انتخابی ذخیره می‌شود.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable
private fun ArchiveScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val documents = remember { mutableStateListOf<ArchivedDocument>() }
    var search by remember { mutableStateOf("") }
    var previewUri by remember { mutableStateOf<Uri?>(null) }
    var editorUri by remember { mutableStateOf<Uri?>(null) }
    var archiveStatus by remember { mutableStateOf("سندهای آرشیو در حافظه اختصاصی برنامه کپی می‌شوند تا با جابه‌جایی یا حذف فایل اصلی از دسترس خارج نشوند.") }

    suspend fun refreshArchive() {
        documents.clear()
        documents.addAll(ArchiveStore.list(context))
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { refreshArchive() }

    val importPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            scope.launch {
                runCatching { ArchiveStore.add(context, uri) }
                    .onSuccess {
                        refreshArchive()
                        archiveStatus = "سند به‌صورت نسخه مستقل در آرشیو ذخیره شد."
                    }
                    .onFailure {
                        archiveStatus = "افزودن سند ناموفق بود: ${it.localizedMessage ?: "خطای خواندن فایل"}"
                    }
            }
        }
    }

    if (editorUri != null) {
        PdfPageEditorScreen(uri = editorUri!!, onBack = { editorUri = null }, onSaved = { saved ->
            scope.launch { ArchiveStore.add(context, saved); refreshArchive() }
        })
        return
    }

    if (previewUri != null) {
        PdfPreviewScreen(uri = previewUri!!, onBack = { previewUri = null })
        return
    }

    val filtered = documents.filter { it.name.contains(search, ignoreCase = true) }
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text("آرشیو محلی اسناد", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("PDF را از حافظه داخلی، کارت SD یا فضای ابری انتخاب کن. برنامه یک نسخه مستقل در فضای اختصاصی خود نگه می‌دارد؛ بنابراین جابه‌جایی یا حذف فایل اصلی، نسخه آرشیو را خراب نمی‌کند. برای خروجی قابل مشاهده در پوشه دلخواه، از پنجره ذخیره‌سازی اندروید استفاده کن.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(archiveStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        Button(onClick = { importPdf.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Text("انتخاب PDF از حافظه، کارت SD یا فضای ابری") }
        OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(), label = { Text("جست‌وجوی نام سند") }, singleLine = true)
        Spacer(Modifier.height(12.dp))
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (documents.isEmpty()) "هنوز سندی در آرشیو ثبت نشده است." else "سندی با این نام پیدا نشد.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.uri.toString() }) { document ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(document.name, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { previewUri = document.uri }) { Text("پیش‌نمایش") }
                                OutlinedButton(onClick = { editorUri = document.uri }) { Text("مدیریت صفحات") }
                                OutlinedButton(onClick = {
                                    scope.launch {
                                        ArchiveStore.remove(context, document.uri)
                                        documents.remove(document)
                                    }
                                }) { Text("حذف از فهرست") }
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun SimpleStatePage(
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


@Composable
private fun TableMakerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var rawData by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("هر ردیف را در یک خط وارد کن؛ ستون‌ها را با Tab یا ویرگول جدا کن.") }
    val lines = rawData.replace("\r", "").lines().filter { it.isNotBlank() }
    val detectedDelimiter = when {
        lines.firstOrNull()?.contains('\t') == true -> '\t'
        lines.firstOrNull()?.contains(';') == true -> ';'
        else -> ','
    }
    val rows = lines.map { it.split(detectedDelimiter).map(String::trim) }
    val columnCount = rows.maxOfOrNull { it.size } ?: 0
    val savePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { destination ->
        if (destination != null && rows.isNotEmpty()) {
            val tsv = rows.joinToString("\n") { row -> row.joinToString("\t") }
            runCatching { XlsxExporter.write(context.contentResolver, destination, tsv) }
                .onSuccess { status = "فایل Excel با ${rows.size} ردیف و $columnCount ستون ذخیره شد." }
                .onFailure { status = "ذخیره جدول ناموفق بود: ${it.localizedMessage ?: "خطای نامشخص"}" }
        }
    }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("جدول‌ساز آفلاین", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("داده‌ها را سطر به سطر وارد کن. جداکننده ستون‌ها می‌تواند Tab، ویرگول یا نقطه‌ویرگول باشد. پیش‌نمایش و خروجی Excel روی گوشی ساخته می‌شود.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = rawData,
            onValueChange = { rawData = it },
            modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
            label = { Text("داده‌های جدول") },
            placeholder = { Text("مثال:\nعنوان، تعداد، قیمت\nدفتر، ۲، ۵۰۰۰۰\nخودکار، ۵، ۱۰۰۰۰") },
            minLines = 7
        )
        Text("پیش‌نمایش: ${rows.size} ردیف، $columnCount ستون", fontWeight = FontWeight.SemiBold)
        if (rows.isNotEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    rows.take(8).forEachIndexed { index, row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            (0 until columnCount).forEach { col ->
                                Box(Modifier.weight(1f).background(if (index == 0) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp)).padding(5.dp)) {
                                    Text(row.getOrNull(col).orEmpty(), style = MaterialTheme.typography.labelSmall, maxLines = 3)
                                }
                            }
                        }
                    }
                    if (rows.size > 8) Text("برای نمایش، ۸ ردیف اول نشان داده شده است.", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Button(onClick = { savePicker.launch("Mizkar-Table.xlsx") }, enabled = rows.isNotEmpty() && columnCount > 0, modifier = Modifier.fillMaxWidth()) {
            Text("ساخت و ذخیره فایل Excel")
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SmartAnalysisScreen(modifier: Modifier = Modifier) {
    var sourceText by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var keywords by remember { mutableStateOf("") }
    var stats by remember { mutableStateOf("") }
    val stopWords = remember {
        setOf("و", "در", "به", "از", "که", "این", "آن", "را", "با", "برای", "است", "هست", "شود", "می", "بر", "یک", "تا", "اما", "یا", "اگر", "هم", "نیز", "بود", "شده", "the", "and", "for", "that", "with", "this", "from", "are", "was", "were", "you", "your")
    }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("تحلیل متن: خلاصه، کلیدواژه و آمار", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("متن را اینجا وارد یا از ابزار استخراج متن کپی کن. تحلیل روی گوشی انجام می‌شود و به اینترنت یا ارسال سند نیاز ندارد. این نسخه خلاصه‌سازی استخراجی و کلیدواژه‌یابی دارد؛ مدل هوش مصنوعی مولد آنلاین نیست.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = sourceText,
            onValueChange = { sourceText = it },
            modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp),
            label = { Text("متن برای تحلیل") },
            minLines = 7
        )
        Button(
            onClick = {
                val clean = sourceText.trim()
                val sentences = clean.split(Regex("(?<=[.!؟?؛])\\s+|\\n+")).map { it.trim() }.filter { it.length > 12 }
                val chosen = if (sentences.size <= 3) sentences else {
                    val scored = sentences.mapIndexed { index, sentence ->
                        val words = Regex("[\\p{L}]{3,}").findAll(sentence.lowercase()).map { it.value }.toList()
                        index to words.count { it !in stopWords }
                    }
                    val top = scored.sortedByDescending { it.second }.take(3).map { it.first }.sorted()
                    top.map { sentences[it] }
                }
                summary = chosen.joinToString("\n\n").ifBlank { "متن کافی برای استخراج خلاصه وجود ندارد." }
                val frequencies = Regex("[\\p{L}]{3,}").findAll(clean.lowercase()).map { it.value }
                    .filter { it !in stopWords }
                    .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(10)
                keywords = frequencies.joinToString("، ") { "${it.key} (${it.value})" }.ifBlank { "کلیدواژه‌ای پیدا نشد." }
                val wordCount = Regex("[\\p{L}\\p{N}]+").findAll(clean).count()
                stats = "تعداد واژه: $wordCount | تعداد جمله: ${sentences.size} | تعداد نویسه: ${clean.length}"
            },
            enabled = sourceText.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("تحلیل متن") }
        if (summary.isNotEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("خلاصه استخراجی", fontWeight = FontWeight.Bold)
                    Text(summary)
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("کلیدواژه‌های پرتکرار", fontWeight = FontWeight.Bold)
                    Text(keywords)
                    Text(stats, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
