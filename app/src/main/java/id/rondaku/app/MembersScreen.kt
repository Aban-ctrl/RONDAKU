package id.rondaku.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.rondaku.app.data.Member
import id.rondaku.app.face.FaceEnrollmentScreen
import id.rondaku.app.data.RondakuDatabase
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun AdminScreen(
    modifier: Modifier,
    db: RondakuDatabase,
    onRefresh: () -> Unit
) {
    Column(
        modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Panel Admin",
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Button(
            onClick = onRefresh,
            colors = ButtonDefaults.buttonColors(containerColor = Navy)
        ) {
            Text("Perbarui rekap")
        }

        MembersScreen(
            modifier = Modifier.weight(1f),
            db = db
        )
    }
}

@Composable
fun MembersScreen(
    modifier: Modifier,
    db: RondakuDatabase
) {
    val scope = rememberCoroutineScope()

    var members by remember { mutableStateOf<List<Member>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var groupFilter by remember { mutableStateOf("Semua") }
    var showEditor by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<Member?>(null) }
    var pendingDelete by remember { mutableStateOf<Member?>(null) }
    var faceMember by remember { mutableStateOf<Member?>(null) }

    faceMember?.let { selectedMember ->
        FaceEnrollmentScreen(
            member = selectedMember,
            db = db,
            onClose = { faceMember = null }
        )
        return
    }

    fun refreshMembers() {
        scope.launch {
            members = db.memberDao().all()
        }
    }

    LaunchedEffect(Unit) {
        refreshMembers()
    }

    val visibleMembers = members.filter { member ->
        val matchesName = member.name.contains(search, ignoreCase = true)
        val matchesGroup =
            groupFilter == "Semua" || member.groupName == groupFilter

        matchesName && matchesGroup
    }

    Column(
        modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Data Anggota",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Text(
            "Total anggota: ${members.size}",
            color = Color.Gray,
            fontSize = 13.sp
        )

        Button(
            onClick = {
                editingMember = null
                showEditor = true
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Navy)
        ) {
            Text("+ TAMBAH ANGGOTA")
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Cari nama anggota") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Semua", "Pamuda", "Patua").forEach { group ->
                FilterChip(
                    selected = groupFilter == group,
                    onClick = { groupFilter = group },
                    label = { Text(group) }
                )
            }
        }

        if (visibleMembers.isEmpty()) {
            Text(
                if (members.isEmpty()) {
                    "Belum ada anggota. Silakan tambahkan anggota."
                } else {
                    "Anggota tidak ditemukan."
                },
                color = Color.Gray
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visibleMembers, key = { it.memberId }) { member ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(14.dp)
                    ) {
                        Text(
                            member.name,
                            fontWeight = FontWeight.Bold,
                            color = Navy,
                            fontSize = 16.sp
                        )

                        Text(
                            member.groupName,
                            color = Gold,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )

                        if (member.address.isNotBlank()) {
                            Text(
                                member.address,
                                color = Color.Gray,
                                fontSize = 12.sp
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    editingMember = member
                                    showEditor = true
                                }
                            ) {
                                Text("Edit")
                            }

                            TextButton(
                                onClick = { faceMember = member }
                            ) {
                                Text("Daftarkan Wajah", color = Navy)
                            }

                            TextButton(
                                onClick = { pendingDelete = member }
                            ) {
                                Text("Hapus", color = Color.Red)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        MemberEditorDialog(
            member = editingMember,
            onDismiss = { showEditor = false },
            onSave = { name, group, address ->
                val old = editingMember

                val member = Member(
                    memberId = old?.memberId ?: UUID.randomUUID().toString(),
                    name = name,
                    groupName = group,
                    address = address,
                    isActive = old?.isActive ?: true,
                    createdAt = old?.createdAt ?: System.currentTimeMillis()
                )

                scope.launch {
                    db.memberDao().save(member)
                    refreshMembers()
                }

                showEditor = false
            }
        )
    }

    pendingDelete?.let { member ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus anggota?") },
            text = {
                Text("Data ${member.name} akan dihapus dari daftar anggota.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            db.memberDao().delete(member.memberId)
                            refreshMembers()
                        }
                        pendingDelete = null
                    }
                ) {
                    Text("Hapus", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun MemberEditorDialog(
    member: Member?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember(member?.memberId) {
        mutableStateOf(member?.name ?: "")
    }

    var address by remember(member?.memberId) {
        mutableStateOf(member?.address ?: "")
    }

    var group by remember(member?.memberId) {
        mutableStateOf(member?.groupName ?: "Pamuda")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (member == null) "Tambah Anggota" else "Edit Anggota")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama lengkap") },
                    singleLine = true
                )

                Text("Kelompok", fontWeight = FontWeight.SemiBold)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = group == "Pamuda",
                        onClick = { group = "Pamuda" },
                        label = { Text("Pamuda") }
                    )

                    FilterChip(
                        selected = group == "Patua",
                        onClick = { group = "Patua" },
                        label = { Text("Patua") }
                    )
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Alamat (opsional)") }
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(name.trim(), group, address.trim())
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
