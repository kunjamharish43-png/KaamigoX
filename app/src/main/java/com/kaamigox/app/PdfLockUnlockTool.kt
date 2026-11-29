
package com.kaamigox.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.security.SecureRandom

private val PLUBackground = Color(0xFF0B1020)
private val PLUCard = Color(0xFF151E32)
private val PLUOrange = Color(0xFFFF8A32)
private val PLUText = Color(0xFFF5F7FF)
private val PLUMuted = Color(0xFF9AA8BD)
private val PLUGreen = Color(0xFF35C98A)
private val PLURed = Color(0xFFFF626D)

private fun pluGetPdfName(context: Context, uri: Uri): String {
    var name = "PDF File"

    context.contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null
    )?.use { cursor ->
        if (cursor.moveToFirst()) {
            name = cursor.getString(0) ?: name
        }
    }

    return name
}

private fun pluProcessPdfSecurity(
    context: Context,
    uri: Uri,
    password: String,
    lockPdf: Boolean
): ByteArray {
    PDFBoxResourceLoader.init(context)

    val output = ByteArrayOutputStream()

    context.contentResolver.openInputStream(uri)?.use { input ->

        PDDocument.load(
            input,
            if (lockPdf) "" else password
        ).use { document ->

            if (lockPdf) {
                val randomOwnerPassword = ByteArray(32)
                SecureRandom().nextBytes(randomOwnerPassword)

                val ownerPassword = randomOwnerPassword.joinToString("") {
                    "%02x".format(it.toInt() and 0xFF)
                }

                val permission = AccessPermission()

                val policy = StandardProtectionPolicy(
                    ownerPassword,
                    password,
                    permission
                )

                policy.setEncryptionKeyLength(128)
                document.protect(policy)

            } else {
                document.setAllSecurityToBeRemoved(true)
            }

            document.save(output)
        }

    } ?: throw Exception("PDF फाइल नहीं खुल सकी")

    return output.toByteArray()
}

@Composable
fun PdfLockUnlockTool() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPdf by remember { mutableStateOf<Uri?>(null) }
    var pdfName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    var lockPdf by remember { mutableStateOf(true) }
    var showPassword by remember { mutableStateOf(false) }

    var status by remember {
        mutableStateOf("पहले PDF फाइल चुनें")
    }

    var isProcessing by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedPdf = uri
            pdfName = pluGetPdfName(context, uri)
            password = ""
            showPassword = false
            status = "PDF चुन ली गई है"
        }
    }

    val savePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { saveUri ->

        val sourceUri = selectedPdf
        val enteredPassword = password
        val shouldLock = lockPdf

        if (saveUri != null && sourceUri != null) {

            scope.launch {
                isProcessing = true

                status = if (shouldLock) {
                    "PDF पर पासवर्ड लगाया जा रहा है..."
                } else {
                    "PDF का पासवर्ड हटाया जा रहा है..."
                }

                try {
                    val bytes = withContext(Dispatchers.IO) {
                        pluProcessPdfSecurity(
                            context,
                            sourceUri,
                            enteredPassword,
                            shouldLock
                        )
                    }

                    withContext(Dispatchers.IO) {
                        context.contentResolver
                            .openOutputStream(saveUri)
                            ?.use { it.write(bytes) }
                            ?: throw Exception("PDF सेव नहीं हुई")
                    }

                    status = if (shouldLock) {
                        "PDF पासवर्ड से सुरक्षित सेव हो गई!"
                    } else {
                        "PDF बिना पासवर्ड के सेव हो गई!"
                    }

                    password = ""

                } catch (e: Exception) {
                    status = "त्रुटि: ${e.message ?: "PDF प्रोसेस नहीं हुई"}"
                } finally {
                    isProcessing = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PLUBackground)
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {

        // HEADER
        Text(
            text = "PDF SECURITY",
            color = PLUOrange,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "PDF Security Studio",
            color = PLUText,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "अपने PDF डॉक्यूमेंट को पासवर्ड से सुरक्षित करें।",
            color = PLUMuted,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        // SECURITY BANNER
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = PLUCard
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .background(
                            PLUOrange.copy(alpha = 0.15f),
                            RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🔐",
                        fontSize = 28.sp
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Document Protection",
                        color = PLUText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = "Lock या Unlock चुनकर आगे बढ़ें।",
                        color = PLUMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // SELECT PDF
        Text(
            text = "01  •  Select Document",
            color = PLUText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = PLUCard
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                if (selectedPdf == null) {
                    Text(
                        text = "अभी कोई PDF नहीं चुनी गई",
                        color = PLUMuted,
                        fontSize = 13.sp
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PDF",
                            color = PLUOrange,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = pdfName,
                            color = PLUText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = {
                            selectedPdf = null
                            pdfName = ""
                            password = ""
                            showPassword = false
                            status = "PDF हटा दी गई। दूसरी PDF चुनें।"
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "🗑  चुनी हुई PDF हटाएँ",
                            color = PLURed
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        picker.launch(arrayOf("application/pdf"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PLUOrange,
                        contentColor = Color.Black
                    )
                ) {
                    Text(
                        text = "＋  PDF फाइल चुनें",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (selectedPdf != null) {

            Spacer(modifier = Modifier.height(20.dp))

            // OPERATION MODE
            Text(
                text = "02  •  Choose Security Mode",
                color = PLUText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (lockPdf) {
                            PLUOrange.copy(alpha = 0.18f)
                        } else {
                            PLUCard
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (lockPdf) {
                                    PLUOrange.copy(alpha = 0.08f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .padding(13.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "🔒",
                            fontSize = 25.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "LOCK PDF",
                            color = PLUText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                lockPdf = true
                                password = ""
                                showPassword = false
                                status = "नया पासवर्ड डालें"
                            },
                            enabled = !isProcessing,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(5.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (lockPdf) {
                                    PLUOrange
                                } else {
                                    PLUBackground
                                },
                                contentColor = if (lockPdf) {
                                    Color.Black
                                } else {
                                    PLUText
                                }
                            )
                        ) {
                            Text("Select")
                        }
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (!lockPdf) {
                            PLUOrange.copy(alpha = 0.18f)
                        } else {
                            PLUCard
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (!lockPdf) {
                                    PLUOrange.copy(alpha = 0.08f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .padding(13.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "🔓",
                            fontSize = 25.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "UNLOCK PDF",
                            color = PLUText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                lockPdf = false
                                password = ""
                                showPassword = false
                                status = "PDF का मौजूदा पासवर्ड डालें"
                            },
                            enabled = !isProcessing,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(5.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!lockPdf) {
                                    PLUOrange
                                } else {
                                    PLUBackground
                                },
                                contentColor = if (!lockPdf) {
                                    Color.Black
                                } else {
                                    PLUText
                                }
                            )
                        ) {
                            Text("Select")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // PASSWORD SECTION
            Text(
                text = "03  •  Password",
                color = PLUText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = PLUCard
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = if (lockPdf) {
                            "नया पासवर्ड बनाएँ"
                        } else {
                            "मौजूदा PDF पासवर्ड डालें"
                        },
                        color = PLUText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                        },
                        label = {
                            Text(
                                if (lockPdf) {
                                    "नया PDF पासवर्ड"
                                } else {
                                    "मौजूदा पासवर्ड"
                                }
                            )
                        },
                        visualTransformation = if (showPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = PLUText,
                            unfocusedTextColor = PLUText,
                            focusedBorderColor = PLUOrange,
                            unfocusedBorderColor = PLUMuted,
                            focusedLabelColor = PLUOrange,
                            unfocusedLabelColor = PLUMuted,
                            cursorColor = PLUOrange
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = showPassword,
                            onCheckedChange = {
                                showPassword = it
                            },
                            enabled = !isProcessing,
                            colors = CheckboxDefaults.colors(
                                checkedColor = PLUOrange,
                                uncheckedColor = PLUMuted
                            )
                        )

                        Text(
                            text = "पासवर्ड दिखाएँ",
                            color = PLUMuted,
                            fontSize = 12.sp
                        )
                    }

                    if (lockPdf) {
                        Spacer(modifier = Modifier.height(5.dp))

                        Text(
                            text = "सुझाव: कम से कम 4 अक्षरों का मजबूत पासवर्ड रखें।",
                            color = PLUMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ACTION BUTTON
            Button(
                onClick = {
                    if (password.isBlank()) {
                        status = "कृपया पासवर्ड डालें"
                    } else if (lockPdf && password.length < 4) {
                        status = "कम से कम 4 अक्षरों का पासवर्ड डालें"
                    } else {
                        val outputName = if (lockPdf) {
                            "Locked_PDF.pdf"
                        } else {
                            "Unlocked_PDF.pdf"
                        }

                        savePicker.launch(outputName)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isProcessing,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PLUOrange,
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = if (lockPdf) {
                        "🔒  LOCK PDF & SAVE"
                    } else {
                        "🔓  UNLOCK PDF & SAVE"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (lockPdf) {
                    "आपकी PDF नए पासवर्ड से सुरक्षित की जाएगी।"
                } else {
                    "सही पासवर्ड आवश्यक है। केवल अपनी या अधिकृत PDF अनलॉक करें।"
                },
                color = PLUMuted,
                fontSize = 11.sp
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // STATUS
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = PLUCard
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = PLUOrange,
                        strokeWidth = 2.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(
                                if (status.contains("त्रुटि")) {
                                    PLURed
                                } else {
                                    PLUGreen
                                },
                                RoundedCornerShape(50)
                            )
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = status,
                    color = PLUMuted,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "PDF प्रोसेसिंग आपके डिवाइस पर होती है।",
            color = PLUMuted,
            fontSize = 10.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}
