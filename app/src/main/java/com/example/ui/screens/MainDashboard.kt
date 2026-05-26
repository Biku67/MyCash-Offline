package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.MonthlyDues
import com.example.data.Student
import com.example.data.TransactionRecord
import com.example.ui.MyCashViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ----------------------------------------------------
// TABS FOR FLOATING BOTTOM NAVBAR
// ----------------------------------------------------
enum class MainScreenTab {
    BERANDA,
    CATAT_KAS,
    BUKU_KAS,
    SISWA_IURAN
}

data class NavigationItem(
    val tab: MainScreenTab,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String
)

@Composable
fun MainDashboardApp(
    viewModel: MyCashViewModel,
    innerPadding: PaddingValues
) {
    var activeTab by remember { mutableStateOf(MainScreenTab.BERANDA) }
    val toastNotification by viewModel.toastNotification.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            BentoBg,
                            Color(0xFFEFF3FD),
                            Color(0xFFE4ECFA)
                        )
                    )
                )
                // Ambient decorative elements matching premium Bento theme
                drawCircle(
                    color = Color(0x35BCB5FF),
                    radius = 450f,
                    center = Offset(size.width * 0.9f, size.height * 0.15f)
                )
                drawCircle(
                    color = Color(0x25D3E3FD),
                    radius = 550f,
                    center = Offset(size.width * 0.1f, size.height * 0.8f)
                )
            }
            .padding(
                start = 0.dp,
                top = innerPadding.calculateTopPadding(),
                end = 0.dp,
                bottom = innerPadding.calculateBottomPadding()
            )
    ) {
        // App top identity header
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "MyCash XI-RPL 1",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = BentoNavyText
                    )
                    Text(
                        text = "Buku Catatan Kas Kelas Offline",
                        fontSize = 11.sp,
                        color = BentoNavyText.copy(alpha = 0.6f)
                    )
                }

                // Static Premium Offline Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFFECEB))
                        .border(1.dp, BentoCoralText, RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(BentoCoralText)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Offline",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = BentoCoralText
                        )
                    }
                }
            }

            // Central tab router displaying selected page
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Crossfade(targetState = activeTab, label = "TabNavigation") { tab ->
                    when (tab) {
                        MainScreenTab.BERANDA -> BerandaTabScreen(viewModel = viewModel, onNavigateToTab = { activeTab = it })
                        MainScreenTab.CATAT_KAS -> CatatKasTabScreen(viewModel = viewModel)
                        MainScreenTab.BUKU_KAS -> BukuKasTabScreen(viewModel = viewModel)
                        MainScreenTab.SISWA_IURAN -> SiswaIuranTabScreen(viewModel = viewModel)
                    }
                }
            }
        }

        // FLOATING BOTTOM NAVIGATION BAR
        FloatingBottomNavbar(
            currentTab = activeTab,
            onTabSelected = { activeTab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        )

        // Notification Toast Manager overlay
        toastNotification?.let { message ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 90.dp)
                    .align(Alignment.BottomCenter)
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = BentoDarkCard),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(12.dp, RoundedCornerShape(16.dp))
                        .testTag("app_notification")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Checked Notification",
                                tint = SuccessGreen,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = message,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { viewModel.dismissNotification() },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close overlay",
                                tint = Color.LightGray,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            LaunchedEffect(message) {
                delay(3000)
                viewModel.dismissNotification()
            }
        }
    }
}

// ----------------------------------------------------
// BEAUTIFUL FLOATING NAVBAR COMPONENT
// ----------------------------------------------------
@Composable
fun FloatingBottomNavbar(
    currentTab: MainScreenTab,
    onTabSelected: (MainScreenTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.95f),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, Color(0xFFD3E3FD)),
        tonalElevation = 10.dp,
        modifier = modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .height(68.dp)
            .shadow(16.dp, shape = RoundedCornerShape(26.dp))
            .testTag("floating_navbar")
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                NavigationItem(MainScreenTab.BERANDA, Icons.Default.Home, "Beranda"),
                NavigationItem(MainScreenTab.CATAT_KAS, Icons.Default.AddCircle, "Pencatatan"),
                NavigationItem(MainScreenTab.BUKU_KAS, Icons.Default.List, "Arus Kas"),
                NavigationItem(MainScreenTab.SISWA_IURAN, Icons.Default.Person, "Siswa")
            )

            tabs.forEach { item ->
                val isSelected = currentTab == item.tab
                val tintColor = if (isSelected) BentoPurpleText else Color(0xFF64748B)
                val bgFactor = if (isSelected) BentoPrimaryPurple.copy(alpha = 0.8f) else Color.Transparent

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bgFactor)
                        .clickable { onTabSelected(item.tab) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = tintColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        color = tintColor,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// TAB 1: BERANDA SCREEN (DASHBOARD)
// ----------------------------------------------------
@Composable
fun BerandaTabScreen(
    viewModel: MyCashViewModel,
    onNavigateToTab: (MainScreenTab) -> Unit
) {
    val studentList by viewModel.students.collectAsState()
    val transactionsList by viewModel.transactions.collectAsState()

    // Calculate core financial values in-memory
    val totalIncome = transactionsList.filter { it.type == "MASUK" }.sumOf { it.amount }
    val totalExpense = transactionsList.filter { it.type == "KELUAR" }.sumOf { it.amount }
    val balance = maxOf(0.0, totalIncome - totalExpense)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Primary Balance Card (Bento Feature Display)
        item {
            BentoCard(
                backgroundColor = BentoPrimaryPurple,
                borderColor = BentoLilacHighlight,
                cornerRadius = 24.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .testTag("balance_display_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SALDO AKTIF KAS SEMENTARA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BentoPurpleText.copy(alpha = 0.7f),
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Rp ${String.format("%,.0f2", balance).replace("2", "")}",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = BentoPurpleText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Arus keuangan lunas aman terkendali",
                            fontSize = 11.sp,
                            color = BentoPurpleText.copy(alpha = 0.8f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Wallet Icon",
                            tint = BentoPurpleText,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        // Sub-grid: Pemasukan & Pengeluaran cards side by side
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Income Card
                BentoCard(
                    modifier = Modifier.weight(1f),
                    backgroundColor = Color(0xFFE8F5E9),
                    borderColor = Color(0xFFC8E6C9),
                    cornerRadius = 20.dp
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Income Icon",
                        tint = Color(0xFF2E7D32),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Total Pemasukan",
                        fontSize = 11.sp,
                        color = Color(0xFF2E7D32).copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Rp ${String.format("%,.0f2", totalIncome).replace("2", "")}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B5E20)
                    )
                }

                // Expense Card
                BentoCard(
                    modifier = Modifier.weight(1f),
                    backgroundColor = Color(0xFFFBE9E7),
                    borderColor = Color(0xFFFFCCBC),
                    cornerRadius = 20.dp
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Expense Icon",
                        tint = Color(0xFFC62828),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Total Pengeluaran",
                        fontSize = 11.sp,
                        color = Color(0xFFC62828).copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Rp ${String.format("%,.0f2", totalExpense).replace("2", "")}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB71C1C)
                    )
                }
            }
        }

        // visual income vs expense ratio wheel drawn on Canvas
        item {
            BentoCard(
                backgroundColor = BentoWhiteCard,
                borderColor = Color(0xFFD9E2F3),
                cornerRadius = 24.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1.2f)) {
                        Text(
                            text = "Rasio Cash Flow",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = BentoNavyText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Perbandingan dana masuk dibanding pengeluaran total kas saat ini.",
                            fontSize = 11.sp,
                            color = BentoNavyText.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        val pctIn = if (totalIncome > 0) (balance / totalIncome) * 100 else 100.0
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(BentoPrimaryPurple))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tersisa: ${String.format("%.1f", pctIn)}% Saldo",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BentoNavyText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Draw circular donut on Canvas
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .weight(0.8f),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(72.dp)) {
                            val strokeWidth = 10.dp.toPx()
                            // Background gray circle
                            drawCircle(
                                color = Color(0xFFECEFF1),
                                radius = size.minDimension / 2 - strokeWidth / 2,
                                style = Stroke(width = strokeWidth)
                            )

                            val sweep = if (totalIncome > 0) {
                                (balance / totalIncome * 360f).toFloat()
                            } else {
                                360f
                            }

                            // Dynamic arc representing ratio remaining
                            drawArc(
                                color = BentoLilacHighlight,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = strokeWidth),
                                size = Size(size.width, size.height)
                            )
                        }
                        Text(
                            text = if (totalIncome > 0) {
                                "${((balance / totalIncome) * 100).toInt()}%"
                            } else {
                                "100%"
                            },
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = BentoPurpleText
                        )
                    }
                }
            }
        }

        // Beautiful Supporting Bento Tools Card for local offline assistant actions
        item {
            OfflineToolsCard(viewModel = viewModel)
        }

        // Section: Recent Activity with Shortcuts
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aktivitas Catatan Terakhir",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = BentoNavyText
                )

                Text(
                    text = "Lihat Semua",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BentoPurpleText,
                    modifier = Modifier
                        .clickable { onNavigateToTab(MainScreenTab.BUKU_KAS) }
                        .padding(4.dp)
                )
            }
        }

        val subset = transactionsList.take(3)
        if (subset.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada transaksi terekam.",
                        color = Color.LightGray,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(subset) { tx ->
                TransactionCardRow(transaction = tx)
            }
        }
    }
}

// ----------------------------------------------------
// TAB 2: CATAT KAS SCREEN (FORM INPUT)
// ----------------------------------------------------
@Composable
fun CatatKasTabScreen(
    viewModel: MyCashViewModel
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var typeSelection by remember { mutableStateOf("PEMASUKAN") } // PEMASUKAN or PENGELUARAN
    var selectedCategory by remember { mutableStateOf("Iuran") }
    var notes by remember { mutableStateOf("") }

    val categories = listOf("Iuran", "Alat Tulis", "Sosial", "Konsumsi", "Kegiatan", "Lainnya")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Pencatatan Buku Kas Baru",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = BentoNavyText
            )
            Text(
                text = "Catat pengeluaran atau pemasukan langsung secara instan.",
                fontSize = 11.sp,
                color = BentoNavyText.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        item {
            BentoCard(
                backgroundColor = BentoWhiteCard,
                borderColor = Color(0xFFD9E2F3),
                cornerRadius = 24.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catat_kas_form")
            ) {
                // Section: Input Type MASUK / KELUAR toggle selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFEFF3FD))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = { typeSelection = "PEMASUKAN" },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (typeSelection == "PEMASUKAN") BentoPrimaryPurple else Color.Transparent,
                            contentColor = if (typeSelection == "PEMASUKAN") BentoPurpleText else Color.Gray
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Pemasukan", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PEMASUKAN", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }

                    Button(
                        onClick = { typeSelection = "PENGELUARAN" },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (typeSelection == "PENGELUARAN") Color(0xFFFCE8E6) else Color.Transparent,
                            contentColor = if (typeSelection == "PENGELUARAN") BentoCoralText else Color.Gray
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = "Pengeluaran", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PENGELUARAN", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Input: Title/Keterangan
                Text("Nama / Deskripsi Transaksi", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BentoNavyText)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Contoh: Fotocopy Soal Ujian, Iuran Ahmad", fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BentoLilacHighlight,
                        unfocusedBorderColor = Color(0xFFD9E2F3)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("input_title")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Input: Amount
                Text("Jumlah Nominal (Rp)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BentoNavyText)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    placeholder = { Text("Contoh: 25000", fontSize = 13.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BentoLilacHighlight,
                        unfocusedBorderColor = Color(0xFFD9E2F3)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("input_amount")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Input: Category selector
                Text("Kategori", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BentoNavyText)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val isSel = selectedCategory == cat
                        val bg = if (isSel) BentoPrimaryPurple else Color(0xFFEFF3FD)
                        val textCol = if (isSel) BentoPurpleText else Color.Gray

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(bg)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(text = cat, color = textCol, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Input: Notes / Penanggung Jawab
                Text("Keterangan Tambahan", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BentoNavyText)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = { Text("Contoh: Penanggung jawab Bendahara Utama, beli di warung depan", fontSize = 13.sp) },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BentoLilacHighlight,
                        unfocusedBorderColor = Color(0xFFD9E2F3)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("input_notes")
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Submit Action Button
                val fillValid = title.isNotEmpty() && amountText.toDoubleOrNull() != null
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (typeSelection == "PEMASUKAN") {
                            // Since we have simplified dues we can simulate it as standard item direct, or map to pay dues if it starts as "Iuran"
                            // To record we just use recordExpense/custom add in viewModel
                            // In this simplified state, we can add directly as MASUK list or use paying dues
                            // Let's call VM expense entry but we customize the parameters or let VM execute beautiful direct logs
                            viewModel.addExpenditure(
                                title = title,
                                amount = amt,
                                collectorName = "Bendahara",
                                description = "Kategori: $selectedCategory. Keterangan: $notes",
                                imageSeed = "MASUK" // Indicator flag for type
                            )
                        } else {
                            viewModel.addExpenditure(
                                title = title,
                                amount = amt,
                                collectorName = "Bendahara",
                                description = "Kategori: $selectedCategory. Keterangan: $notes",
                                imageSeed = "KELUAR" // Indicator flag
                            )
                        }
                        // Clear fields
                        title = ""
                        amountText = ""
                        notes = ""
                    },
                    enabled = fillValid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_submit_transaction"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BentoPrimaryPurple,
                        contentColor = BentoPurpleText,
                        disabledContainerColor = Color.LightGray,
                        disabledContentColor = Color.DarkGray
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Catat Transaksi Sekarang", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

// ----------------------------------------------------
// TAB 3: BUKU KAS SCREEN (TRANSACTION LIST)
// ----------------------------------------------------
@Composable
fun BukuKasTabScreen(
    viewModel: MyCashViewModel
) {
    val transactionsList by viewModel.transactions.collectAsState()
    val searchQuery by viewModel.searchText.collectAsState()
    val activeFilter by viewModel.filterCategory.collectAsState()

    // Filter local list according to state bounds
    val filteredList = transactionsList.filter {
        val matchesSearch = it.title.contains(searchQuery, ignoreCase = true) || 
                            it.description.contains(searchQuery, ignoreCase = true)
        val matchesFilter = when (activeFilter) {
            "MASUK" -> it.type == "MASUK" || it.imagePath == "MASUK"
            "KELUAR" -> it.type == "KELUAR" || it.imagePath == "KELUAR"
            else -> true
        }
        matchesSearch && matchesFilter
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Buku Sejarah Arus Kas",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = BentoNavyText
            )
            Text(
                text = "Pantau & cari seluruh riwayat mutasi dana masuk kelompok.",
                fontSize = 11.sp,
                color = BentoNavyText.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Inline Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Cari kas (contoh: spidol, iuran)...", fontSize = 12.sp) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(18.dp)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BentoLilacHighlight,
                    unfocusedBorderColor = Color(0xFFD9E2F3)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("log_search_field")
            )
        }

        // Horizontal filter chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val chips = listOf(
                    "SEMUA" to "Semua",
                    "MASUK" to "Pemasukan",
                    "KELUAR" to "Pengeluaran"
                )

                chips.forEach { (key, label) ->
                    val isSel = activeFilter == key
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) BentoPrimaryPurple else Color.White)
                            .border(1.dp, if (isSel) BentoLilacHighlight else Color(0xFFD9E2F3), RoundedCornerShape(12.dp))
                            .clickable { viewModel.setFilterCategory(key) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (isSel) BentoPurpleText else Color.Gray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (filteredList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Data kosong.\nCoba cari kata kunci lain.",
                        color = Color.Gray,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(filteredList) { tx ->
                TransactionCardRow(transaction = tx)
            }
        }
    }
}

// ----------------------------------------------------
// TAB 4: SISWA & DATA IURAN SCREEN
// ----------------------------------------------------
@Composable
fun SiswaIuranTabScreen(
    viewModel: MyCashViewModel
) {
    val studentList by viewModel.students.collectAsState()
    var isRegistering by remember { mutableStateOf(false) }

    // Dues Payment Drilldown states
    val selectedStudent by viewModel.selectedStudentForDues.collectAsState()
    val duesList by viewModel.selectedStudentDues.collectAsState()

    var newNis by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Daftar Siswa & Iuran Kelas",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = BentoNavyText
                    )
                    Text(
                        text = "Kelola data iuran per siswa XI-RPL 1 mandiri.",
                        fontSize = 11.sp,
                        color = BentoNavyText.copy(alpha = 0.6f)
                    )
                }

                // Add Student Button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(BentoPrimaryPurple)
                        .clickable { isRegistering = !isRegistering }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isRegistering) "Batal" else "+ Siswa",
                        color = BentoPurpleText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Animated Input Form for Registering New Student
        if (isRegistering) {
            item {
                BentoCard(
                    backgroundColor = Color(0xFFF7F9FF),
                    borderColor = Color(0xFFD9E2F3),
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .testTag("student_registration_form")
                ) {
                    Text("Daftarkan Anggota Baru", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BentoNavyText)
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = newNis,
                        onValueChange = { newNis = it },
                        placeholder = { Text("Masukkan NIS Siswa (misal: 20241008)", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("input_student_nis")
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = { Text("Nama Lengkap Siswa", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_student_name")
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = { newPhone = it },
                        placeholder = { Text("No Telepon / WhatsApp", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("input_student_phone")
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val ready = newNis.isNotEmpty() && newName.isNotEmpty() && newPhone.isNotEmpty()
                    Button(
                        onClick = {
                            viewModel.addManualStudent(newNis, newName, newPhone)
                            newNis = ""
                            newName = ""
                            newPhone = ""
                            isRegistering = false
                        },
                        enabled = ready,
                        colors = ButtonDefaults.buttonColors(containerColor = BentoPrimaryPurple, contentColor = BentoPurpleText),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Text("Daftarkan", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        // Master lists of student records
        if (studentList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 30.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Siswa kelas kosong. Tambahkan satu siswa.", color = Color.Gray)
                }
            }
        } else {
            items(studentList) { student ->
                BentoCard(
                    backgroundColor = BentoWhiteCard,
                    borderColor = Color(0xFFD9E2F3),
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clickable { viewModel.selectStudentForDues(student) }
                        .testTag("student_item_card_${student.nis}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = student.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BentoNavyText)
                            Text(text = "NIS: ${student.nis}", fontSize = 11.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.height(4.dp))

                            Row {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFEFF3FD))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(text = student.className, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = BentoPurpleText)
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            val paidStr = String.format("%,.0f", student.totalPaid)
                            Text(text = "Lunas: Rp $paidStr", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = Color(0xFF2E7D32))
                            val debtVal = student.outstandingDebt
                            if (debtVal > 0) {
                                Text(
                                    text = "Sisa: Rp ${String.format("%,.0f", debtVal)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BentoCoralText
                                )
                            } else {
                                Text(text = "Lunas Bebas", fontSize = 11.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }
    }

    // SLIDE-UP DETAIL DUES DIALOG
    selectedStudent?.let { student ->
        Dialog(onDismissRequest = { viewModel.selectStudentForDues(null) }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = BentoWhiteCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .testTag("dues_detail_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = student.name, fontWeight = FontWeight.Black, fontSize = 16.sp, color = BentoNavyText)
                            Text(text = "Kelas: ${student.className} (NIS: ${student.nis})", fontSize = 11.sp, color = Color.Gray)
                        }
                        IconButton(onClick = { viewModel.selectStudentForDues(null) }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(text = "Lembar Catatan Pembayaran Bulanan", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BentoNavyText)
                    Spacer(modifier = Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            duesList.forEach { due ->
                                val isPaid = due.status == "Lunas"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isPaid) Color(0xFFE8F5E9) else Color(0xFFFEF2F2))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(text = due.monthName, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BentoNavyText)
                                        Text(text = "Lunas: Rp ${String.format("%,.0f", due.amountPaid)}", fontSize = 10.sp, color = Color.Gray)
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isPaid) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFF2E7D32))
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(text = "Lunas", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    viewModel.payStudentDues(
                                                        studentNis = student.nis,
                                                        monthName = due.monthName,
                                                        amount = due.amountDue - due.amountPaid
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = BentoPrimaryPurple, contentColor = BentoPurpleText),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.height(28.dp)
                                            ) {
                                                Text(text = "Bayar Rp20rb", fontSize = 9.sp, fontWeight = FontWeight.Bold)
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

// ----------------------------------------------------
// SHARED DESIGN COMPONENT: RECENT CARD ROW
// ----------------------------------------------------
@Composable
fun TransactionCardRow(transaction: TransactionRecord) {
    val isIncome = transaction.type == "MASUK" || transaction.imagePath == "MASUK"
    val colorAccent = if (isIncome) Color(0xFF2E7D32) else BentoCoralText
    val bgCircle = if (isIncome) Color(0xFFE8F5E9) else Color(0xFFFCE8E6)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(BentoWhiteCard)
            .border(1.dp, Color(0xFFD9E2F3), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(bgCircle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Default.AddCircle else Icons.Default.Warning,
                    contentDescription = transaction.type,
                    tint = colorAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = transaction.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = BentoNavyText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = transaction.description.ifEmpty { "Transaksional buku kas kelas" },
                    fontSize = 11.sp,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            val prefix = if (isIncome) "+" else "-"
            Text(
                text = "$prefix Rp ${String.format("%,.0f2", transaction.amount).replace("2", "")}",
                fontSize = 13.sp,
                color = colorAccent,
                fontWeight = FontWeight.Bold
            )
            val dateStr = android.text.format.DateFormat.format("dd MMM", transaction.timestamp).toString()
            Text(
                text = dateStr,
                fontSize = 10.sp,
                color = Color.Gray
            )
        }
    }
}

// ----------------------------------------------------
// BEAUTIFUL SUPPORTING OFFLINE ASSISTANT COMPONENT
// ----------------------------------------------------
@Composable
fun OfflineToolsCard(
    viewModel: MyCashViewModel,
    modifier: Modifier = Modifier
) {
    BentoCard(
        backgroundColor = BentoLightBlue,
        borderColor = Color(0xFFD9E2F3),
        cornerRadius = 20.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(BentoPrimaryPurple),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Fitur Pendukung",
                        tint = BentoPurpleText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Asisten Kas Kelas Offline",
                        color = BentoNavyText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Gunakan asisten untuk mendapatkan saran & kirim pengingat siswa.",
                        color = BentoNavyText.copy(alpha = 0.6f),
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFFEFF3FD), thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.triggerRecommendation() },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE8F0FE),
                        contentColor = BentoActionBlue
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.weight(1f).height(32.dp)
                ) {
                    Text("💡 Rekomendasi Kas", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.sendDuesReminder() },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFEF2F2),
                        contentColor = BentoCoralText
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.weight(1f).height(32.dp)
                ) {
                    Text("🚨 Pengingat Iuran", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
