
package com.kaamigox.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BG = Color(0xFF070D1B)
private val CardDark = Color(0xFF141F35)
private val CardLight = Color(0xFF1D2B46)
private val White = Color(0xFFF5F7FF)
private val Muted = Color(0xFF9CAAC5)
private val Orange = Color(0xFFFF8A24)
private val Pink = Color(0xFFFF3D9A)
private val Purple = Color(0xFF873CFF)
private val Blue = Color(0xFF268DFF)
private val Green = Color(0xFF20D995)

data class ToolItem(
    val name: String,
    val icon: ImageVector
)

private data class AIOSModule(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AppCheckInitializer.initialize(this)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Orange,
                    secondary = Pink,
                    background = BG,
                    surface = CardDark,
                    onBackground = White,
                    onSurface = White
                )
            ) {
                KaamigoApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaamigoApp() {

    var selectedTool by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }

    val categories = listOf(
        "Text Tools" to listOf(
            ToolItem("Word Counter", Icons.Filled.TextFields),
            ToolItem("Text Case Converter", Icons.Filled.SwapHoriz),
            ToolItem("Text Encoder / Decoder", Icons.Filled.Code),
            ToolItem("Text to PDF", Icons.Filled.Description),
            ToolItem("PDF to Text", Icons.Filled.Description)
        ),
        "PDF Tools" to listOf(
            ToolItem("Image to PDF Converter", Icons.Filled.PictureAsPdf),
            ToolItem("PDF to Image Converter", Icons.Filled.Image),
            ToolItem("PDF Merger", Icons.Filled.Description),
            ToolItem("PDF Splitter", Icons.Filled.CallSplit),
            ToolItem("PDF Lock / Unlock", Icons.Filled.Lock)
        ),
        "Document Tools" to listOf(
            ToolItem("Magic Document Studio", Icons.Filled.DocumentScanner)
        ),
        "Image Tools" to listOf(
            ToolItem("Image Compressor", Icons.Filled.Compress),
            ToolItem("Image Resizer", Icons.Filled.AspectRatio),
            ToolItem("Image to Text (OCR)", Icons.Filled.Image),
            ToolItem("Image Translator", Icons.Filled.Translate)
        ),
        "Other Tools" to listOf(
            ToolItem("Calculator", Icons.Filled.Calculate),
            ToolItem("Password Generator", Icons.Filled.Lock),
            ToolItem("QR Code Generator", Icons.Filled.QrCode),
            ToolItem("Speech to Text", Icons.Filled.Mic),
            ToolItem("Text to Speech", Icons.Filled.VolumeUp)
        ),
        "AI Tools" to listOf(
            ToolItem("AI Voice Assistant", Icons.Filled.Mic)
        )
    )

    val filteredGroups = categories.mapNotNull { group ->
        val filtered = group.second.filter {
            it.name.contains(searchText, ignoreCase = true)
        }
        if (filtered.isNotEmpty()) group.first to filtered else null
    }

    Scaffold(
        containerColor = BG,
        topBar = {
            if (selectedTool.isNotEmpty()) {
                TopAppBar(
                    title = {
                        Text(
                            selectedTool,
                            color = White,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { selectedTool = "" }) {
                            Icon(
                                Icons.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = White
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = BG
                    )
                )
            }
        }
    ) { padding ->

        if (selectedTool.isNotEmpty()) {

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BG)
                    .padding(padding)
            ) {
                when (selectedTool) {
                    "Calculator" -> CalculatorTool()
                    "Word Counter" -> WordCounterTool()
                    "Password Generator" -> PasswordGeneratorTool()
                    "Text Case Converter" -> TextCaseConverterTool()
                    "Text Encoder / Decoder" -> TextEncoderDecoderTool()
                    "QR Code Generator" -> QRCodeGeneratorTool()
                    "Image to PDF Converter" -> ImageToPdfTool()
                    "PDF to Image Converter" -> PdfToImageTool()
                    "Image Compressor" -> ImageCompressorTool()
                    "Image Resizer" -> ImageResizerTool()
                    "PDF Merger" -> PdfMergerTool()
                    "PDF Splitter" -> PdfSplitterTool()
                    "PDF Lock / Unlock" -> PdfLockUnlockTool()
                    "Image to Text (OCR)" -> ImageToTextTool()
                    "Speech to Text" -> SpeechToTextTool()
                    "Text to Speech" -> TextToSpeechTool()
                    "Image Translator" -> ImageTranslatorTool()
                    "Text to PDF" -> TextToPdfTool()
                    "PDF to Text" -> PdfToTextTool()

                    "Magic Document Studio" -> MagicDocumentStudio(
                        onBack = { selectedTool = "" }
                    )

                    "AI Voice Assistant" -> GeminiAssistantScreen()

                    "Personal AI Operating System" -> PersonalAIOSScreen(
                        onBack = { selectedTool = "" }
                    )
                }
            }

        } else {

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .background(BG)
                    .padding(padding),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = 28.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(53.dp)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Orange, Pink, Purple)
                                        ),
                                        RoundedCornerShape(16.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "K",
                                    color = Color.White,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Spacer(Modifier.width(11.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Kaamigo",
                                        color = White,
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        "X",
                                        color = Orange,
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(
                                    "All-in-One Powerful Tools",
                                    color = Muted,
                                    fontSize = 11.sp
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .background(
                                        Color(0xFF30200F),
                                        RoundedCornerShape(30.dp)
                                    )
                                    .border(
                                        1.dp,
                                        Orange,
                                        RoundedCornerShape(30.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    "👑 Premium",
                                    color = Orange,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(Modifier.height(25.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(55.dp)
                                    .background(
                                        Brush.linearGradient(listOf(Purple, Blue)),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(33.dp)
                                )
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Hello, User 👋",
                                    color = White,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Work Smart, Do More!",
                                    color = Muted,
                                    fontSize = 13.sp
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .background(
                                        Color(0xFF102A32),
                                        RoundedCornerShape(30.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .background(Green, CircleShape)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Online",
                                    color = White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(Modifier.height(23.dp))

                        AIAssistantBanner(
                            onClick = { selectedTool = "AI Voice Assistant" }
                        )

                        Spacer(Modifier.height(12.dp))

                        // Personal AI OS Banner
                        PersonalAIOSBanner(
                            onClick = {
                                selectedTool = "Personal AI Operating System"
                            }
                        )

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                Modifier
                                    .width(25.dp)
                                    .height(6.dp)
                                    .background(Orange, CircleShape)
                            )
                            Spacer(Modifier.width(7.dp))
                            repeat(2) {
                                Box(
                                    Modifier
                                        .size(7.dp)
                                        .background(
                                            Color(0xFF43506A),
                                            CircleShape
                                        )
                                )
                                Spacer(Modifier.width(7.dp))
                            }
                        }

                        Spacer(Modifier.height(25.dp))

                        OutlinedTextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    "Search your tools...",
                                    color = Muted
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Search,
                                    contentDescription = "Search",
                                    tint = Orange
                                )
                            },
                            trailingIcon = {
                                if (searchText.isNotEmpty()) {
                                    IconButton(onClick = { searchText = "" }) {
                                        Icon(
                                            Icons.Filled.Clear,
                                            contentDescription = "Clear",
                                            tint = Muted
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(15.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = White,
                                unfocusedTextColor = White,
                                focusedBorderColor = Orange,
                                unfocusedBorderColor = Color(0xFF34425E),
                                cursorColor = Orange,
                                focusedContainerColor = CardDark,
                                unfocusedContainerColor = CardDark
                            )
                        )

                        Spacer(Modifier.height(22.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🔥", fontSize = 23.sp)
                            Spacer(Modifier.width(9.dp))
                            Text(
                                "Our Powerful Tools",
                                color = White,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "20+ Tools  →",
                                color = Orange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(5.dp))
                    }
                }

                filteredGroups.forEach { group ->

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            group.first,
                            color = Orange,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 12.dp, bottom = 1.dp)
                        )
                    }

                    items(group.second) { tool ->
                        ToolCard(
                            tool = tool,
                            onClick = { selectedTool = tool.name }
                        )
                    }
                }

                if (filteredGroups.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            "No tools found",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(30.dp),
                            color = Muted,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF193D83),
                                        Color(0xFF282052),
                                        Color(0xFF3C174A)
                                    )
                                ),
                                RoundedCornerShape(20.dp)
                            )
                            .padding(17.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🚀", fontSize = 32.sp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Explore 20+ Amazing Tools",
                                    color = White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    "Boost your productivity",
                                    color = Muted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Existing AI Assistant Banner
@Composable
private fun AIAssistantBanner(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(225.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFFFFB16B),
                        Color(0xFFFFD4D9),
                        Color(0xFFFF83BE)
                    )
                )
            )
            .clickable { onClick() }
            .padding(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("🤖", fontSize = 76.sp)
                Text(
                    "YOUR AI",
                    color = Color(0xFF51234C),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )
                Text(
                    "Assistant",
                    color = Color(0xFF51234C),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(8.dp))

            Column(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(listOf(Orange, Pink)),
                            RoundedCornerShape(30.dp)
                        )
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        "✨ NEW EXPERIENCE",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(9.dp))

                Text(
                    "AI Voice\nAssistant",
                    color = Color(0xFF1A1831),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 25.sp
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    "Your Personal AI\nAssistant for Every Need!",
                    color = Color(0xFF49364C),
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )

                Spacer(Modifier.height(11.dp))

                Text(
                    "✓ Talk with AI",
                    color = Color(0xFF32233A),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "✓ Get Instant Answers",
                    color = Color(0xFF32233A),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(listOf(Orange, Pink, Purple)),
                            RoundedCornerShape(30.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "▶  Open Now  ›",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// New Personal AI OS Dashboard Banner
@Composable
private fun PersonalAIOSBanner(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(205.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF17113B),
                        Color(0xFF102B50),
                        Color(0xFF25143E)
                    )
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(Purple, Blue, Orange)),
                RoundedCornerShape(25.dp)
            )
            .clickable { onClick() }
            .padding(17.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(43.dp)
                        .background(
                            Brush.linearGradient(listOf(Orange, Pink, Purple)),
                            RoundedCornerShape(13.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(27.dp)
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "KAAMIGO X INTELLIGENCE",
                        color = Color(0xFFB9B5FF),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        "Personal AI OS",
                        color = White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Box(
                    modifier = Modifier
                        .background(
                            Color(0xFF30204F),
                            RoundedCornerShape(20.dp)
                        )
                        .border(
                            1.dp,
                            Purple.copy(alpha = 0.7f),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        "NEW",
                        color = Color(0xFFD6B8FF),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(Modifier.height(15.dp))

            Text(
                "Your Digital Life.\nOne Intelligent Space.",
                color = White,
                fontSize = 22.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(Modifier.height(7.dp))

            Text(
                "Manage tasks, knowledge, files and workflows.",
                color = Color(0xFFB6C5E7),
                fontSize = 11.sp
            )

            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf(Orange, Pink, Purple, Blue).forEach { color ->
                        Box(
                            Modifier
                                .size(7.dp)
                                .background(color, CircleShape)
                        )
                    }
                    Text(
                        "AI POWERED WORKSPACE",
                        color = Color(0xFFB9B5FF),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(listOf(Orange, Pink, Purple)),
                            RoundedCornerShape(30.dp)
                        )
                        .padding(horizontal = 15.dp, vertical = 10.dp)
                ) {
                    Text(
                        "Explore AI OS  ›",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// Personal AI Operating System Screen
@Composable
private fun PersonalAIOSScreen(onBack: () -> Unit) {

    val modules = listOf(
        AIOSModule(
            "AI Command Center",
            "Your central intelligent workspace",
            Icons.Filled.Star,
            Orange
        ),
        AIOSModule(
            "Smart Task Manager",
            "Organize tasks and daily priorities",
            Icons.Filled.CheckCircle,
            Green
        ),
        AIOSModule(
            "Personal Knowledge Hub",
            "Keep your important knowledge together",
            Icons.Filled.Lightbulb,
            Purple
        ),
        AIOSModule(
            "Smart File Intelligence",
            "A smarter way to manage your files",
            Icons.Filled.Folder,
            Blue
        ),
        AIOSModule(
            "Workflow Automation",
            "Connect steps into useful workflows",
            Icons.Filled.AccountTree,
            Pink
        ),
        AIOSModule(
            "Privacy Control",
            "Your privacy and control center",
            Icons.Filled.Lock,
            Green
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BG)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(25.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF21134A),
                            Color(0xFF102E50),
                            Color(0xFF35163F)
                        )
                    )
                )
                .border(
                    1.dp,
                    Purple.copy(alpha = 0.65f),
                    RoundedCornerShape(25.dp)
                )
                .padding(20.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                Brush.linearGradient(listOf(Orange, Pink, Purple)),
                                RoundedCornerShape(15.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column {
                        Text(
                            "KAAMIGO X",
                            color = Color(0xFFBDB5FF),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        Text(
                            "PERSONAL AI OS",
                            color = White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    "Welcome to Your\nDigital Intelligence",
                    color = White,
                    fontSize = 25.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "One space to organize your digital life, " +
                            "ideas, tasks and productivity.",
                    color = Color(0xFFBCC9E6),
                    fontSize = 12.sp,
                    lineHeight = 19.sp
                )

                Spacer(Modifier.height(17.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Color.White.copy(alpha = 0.07f),
                            RoundedCornerShape(13.dp)
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = Orange
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        "Your intelligent workspace starts here",
                        color = White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(23.dp))

        Text(
            "YOUR INTELLIGENCE MODULES",
            color = Color(0xFFB8A5FF),
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.5.sp
        )

        Spacer(Modifier.height(6.dp))

        Text(
            "Everything in One Place",
            color = White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            modules.forEachIndexed { index, module ->
                AIOSModuleCard(
                    module = module,
                    onClick = {
                        // Module screens will be implemented individually.
                    }
                )

                if (index != modules.lastIndex) {
                    Spacer(Modifier.height(11.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        CardDark,
                        RoundedCornerShape(17.dp)
                    )
                    .border(
                        1.dp,
                        Color(0xFF34425E),
                        RoundedCornerShape(17.dp)
                    )
                    .padding(15.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = null,
                        tint = Green,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            "Privacy Comes First",
                            color = White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Your data stays under your control.",
                            color = Muted,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(53.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Orange
                )
            ) {
                Icon(
                    Icons.Filled.ArrowBack,
                    contentDescription = null,
                    tint = Color.Black
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Back to Kaamigo X",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(15.dp))
        }
    }
}

@Composable
private fun AIOSModuleCard(
    module: AIOSModule,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(CardDark, Color(0xFF192640))
                )
            )
            .border(
                1.dp,
                module.color.copy(alpha = 0.35f),
                RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(49.dp)
                .background(
                    module.color.copy(alpha = 0.15f),
                    RoundedCornerShape(14.dp)
                )
                .border(
                    1.dp,
                    module.color.copy(alpha = 0.4f),
                    RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                module.icon,
                contentDescription = module.title,
                tint = module.color,
                modifier = Modifier.size(27.dp)
            )
        }

        Spacer(Modifier.width(13.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                module.title,
                color = White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                module.subtitle,
                color = Muted,
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
        }

        Icon(
            Icons.Filled.ArrowForward,
            contentDescription = null,
            tint = module.color,
            modifier = Modifier.size(20.dp)
        )
    }
}

// Tool Card
@Composable
fun ToolCard(
    tool: ToolItem,
    onClick: () -> Unit
) {
    val iconColor = when (tool.name) {
        "Word Counter" -> Blue
        "Text Case Converter" -> Purple
        "Text Encoder / Decoder" -> Green
        "Text to PDF" -> Pink
        "PDF to Text" -> Blue
        "Image to PDF Converter" -> Color(0xFFFF5252)
        "PDF to Image Converter" -> Blue
        "PDF Merger" -> Purple
        "PDF Splitter" -> Orange
        "PDF Lock / Unlock" -> Green
        "Magic Document Studio" -> Orange
        "Image Compressor" -> Green
        "Image Resizer" -> Blue
        "Image to Text (OCR)" -> Green
        "Image Translator" -> Purple
        "Calculator" -> Orange
        "Password Generator" -> Pink
        "QR Code Generator" -> Green
        "Speech to Text" -> Blue
        "Text to Speech" -> Purple
        "AI Voice Assistant" -> Pink
        else -> Orange
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(125.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(13.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        iconColor.copy(alpha = 0.17f),
                        RoundedCornerShape(13.dp)
                    )
                    .border(
                        1.dp,
                        iconColor.copy(alpha = 0.35f),
                        RoundedCornerShape(13.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = tool.name,
                    tint = iconColor,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tool.name,
                    color = White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Muted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// Old placeholder screen kept unchanged.
@Composable
private fun AIVoiceAssistantScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BG)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .background(
                    Brush.linearGradient(listOf(Purple, Blue, Pink)),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text("🤖", fontSize = 85.sp)
        }

        Spacer(Modifier.height(28.dp))

        Text(
            "Your AI Assistant",
            color = White,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(Modifier.height(10.dp))

        Text(
            "Meet your personal AI voice assistant.\n" +
                    "A smarter way to get things done.",
            color = Muted,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(Modifier.height(25.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardDark, RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Column {
                Text(
                    "✨ Coming Soon",
                    color = Orange,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "AI Chat, Voice Conversation, Smart Answers " +
                            "और अन्य AI सुविधाएँ जल्द यहाँ उपलब्ध होंगी।",
                    color = Muted,
                    fontSize = 13.sp,
                    lineHeight = 21.sp
                )
            }
        }

        Spacer(Modifier.height(25.dp))

        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Orange)
        ) {
            Text(
                "Back to Dashboard",
                color = Color.Black,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
