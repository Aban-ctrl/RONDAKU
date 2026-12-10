package id.rondaku.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.Room
import id.rondaku.app.data.Attendance
import id.rondaku.app.data.RondakuDatabase
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val Navy = Color(0xFF101C33)
private val Gold = Color(0xFFD6B45A)
private val Paper = Color(0xFFF4F6FA)

class MainActivity : ComponentActivity() {
    private lateinit var db: RondakuDatabase
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = Room.databaseBuilder(applicationContext, RondakuDatabase::class.java, "rondaku.db").build()
        setContent { RondakuApp(db) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RondakuApp(db: RondakuDatabase) {
    var tab by remember { mutableStateOf("Beranda") }
    var records by remember { mutableStateOf<List<Attendance>>(emptyList()) }
    var showInfo by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun refresh() { scope.launch { records = db.attendanceDao().all() } }
    LaunchedEffect(Unit) { refresh() }

    MaterialTheme(colorScheme = lightColorScheme(primary = Navy, secondary = Gold, background = Paper)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Column {
                        Text("RONDAKU", color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        Text("Sistem Absensi Ronda", color = Gold, fontSize = 11.sp)
                    } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Navy)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Navy) {
                    listOf("Beranda", "Jadwal", "Rekap", "Admin").forEach { item ->
                        NavigationBarItem(selected = tab == item, onClick = { tab = item },
                            icon = { Text(when(item) { "Beranda" -> "⌂"; "Jadwal" -> "▦"; "Rekap" -> "▤"; else -> "⚙" }, fontSize = 20.sp) },
                            label = { Text(item) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Gold, selectedTextColor = Gold, indicatorColor = Color(0xFF263957), unselectedIconColor = Color.LightGray, unselectedTextColor = Color.LightGray))
                    }
                }
            }, containerColor = Paper
        ) { padding ->
            when (tab) {
                "Beranda" -> HomeScreen(Modifier.padding(padding), records.size, onFace = { showInfo = true })
                "Jadwal" -> ScheduleScreen(Modifier.padding(padding))
                "Rekap" -> RecordsScreen(Modifier.padding(padding), records)
                else -> AdminScreen(Modifier.padding(padding), onRefresh = { refresh() })
            }
        }
        if (showInfo) AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text("Absensi Vermuk") },
            text = { Text("Layar ini masih tahap prototipe. Kamera, pendaftaran wajah, pencocokan identitas, dan uji anti-foto harus dipasang sebelum absensi dinyatakan sah. Tidak ada absensi palsu yang akan disimpan.") },
            confirmButton = { TextButton(onClick = { showInfo = false }) { Text("Mengerti") } }
        )
    }
}

@Composable
fun HomeScreen(modifier: Modifier, total: Int, onFace: () -> Unit) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = Navy), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SELAMAT DATANG", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Jadwal ronda hari ini", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID")).format(Date()), color = Color.LightGray)
                Spacer(Modifier.height(4.dp))
                Button(onClick = onFace, modifier = Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Navy), shape = RoundedCornerShape(14.dp)) {
                    Text("ABSEN VERIFIKASI WAJAH", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Catatan tersimpan", total.toString(), Modifier.weight(1f))
            StatCard("Mode", "HYBRID", Modifier.weight(1f))
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Alur absensi", fontWeight = FontWeight.Bold, color = Navy)
                Text("1. Pilih jadwal ronda", color = Color.DarkGray)
                Text("2. Verifikasi wajah secara langsung", color = Color.DarkGray)
                Text("3. Simpan di HP saat offline", color = Color.DarkGray)
                Text("4. Sinkronkan otomatis saat internet tersedia", color = Color.DarkGray)
            }
        }
        Text("Versi prototipe 0.1.0", color = Color.Gray, fontSize = 11.sp)
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(label, color = Color.Gray, fontSize = 12.sp)
            Text(value, color = Navy, fontWeight = FontWeight.Black, fontSize = 21.sp)
        }
    }
}

@Composable
fun ScheduleScreen(modifier: Modifier) {
    val days = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Jadwal Ronda", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Navy)
        Text("Jadwal Pamuda dan Patua akan dimasukkan setelah daftar final dikonfirmasi.", color = Color.Gray)
        days.forEach { day ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(day, fontWeight = FontWeight.SemiBold, color = Navy)
                    Text("Pamuda  •  Patua", color = Color.Gray, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun RecordsScreen(modifier: Modifier, records: List<Attendance>) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Rekap Absensi", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Navy)
        if (records.isEmpty()) Text("Belum ada catatan absensi.", color = Color.Gray)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(records) { record ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(record.memberName, fontWeight = FontWeight.Bold, color = Navy)
                        Text("${record.groupName} • ${record.shiftDate} • ${record.syncStatus}", fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminScreen(modifier: Modifier, onRefresh: () -> Unit) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Panel Admin", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Navy)
        Text("Akun admin tunggal akan mengelola anggota, foto pendaftaran, jadwal Pamuda/Patua, dan rekap.", color = Color.DarkGray)
        Button(onClick = onRefresh, colors = ButtonDefaults.buttonColors(containerColor = Navy)) { Text("Perbarui rekap") }
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp)) {
                Text("Status sinkronisasi", color = Navy, fontWeight = FontWeight.Bold)
                Text("Database lokal sudah disiapkan. Server pusat dan sinkronisasi otomatis perlu dikonfigurasi.", color = Color.Gray, fontSize = 13.sp)
            }
        }
    }
}
