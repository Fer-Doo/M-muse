package com.multimuse.ai.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.multimuse.ai.DivisionRoom
import com.multimuse.ai.TeamStore
import kotlinx.coroutines.delay

// v1.9.126: dialog Fitur tim (Musenatix) — ruangan divisi, polling,
// approval izin, stok konten, transfer/daftar skill, statistik 7 hari.
// Semua lokal di SharedPreferences lewat TeamStore.
@Composable
fun TeamFeaturesDialog(
    group: LocalGroup,
    messages: List<LocalGroupMessage>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var refresh by remember { mutableIntStateOf(0) }
    fun bump() { refresh++ }
    var openDivision by remember { mutableStateOf<DivisionRoom?>(null) }
    var mySkillCount by remember { mutableStateOf("") }
    var myExpertise by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MuseColors.SurfaceWhite, shadowElevation = 8.dp) {
            Column(
                modifier = Modifier
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // refresh dibaca supaya daftar dimuat ulang setelah aksi
                val refreshTick = refresh
                if (refreshTick < 0) return@Column
                Text("Fitur tim", style = MaterialTheme.typography.titleMedium, color = MuseColors.Ink)
                var resendText by remember { mutableStateOf("") }
                var resending by remember { mutableStateOf(false) }
                TextButton(
                    enabled = !resending,
                    onClick = {
                        resending = true; resendText = "Mengirim ulang item tim..."
                        TeamStore.resendAll(context, group.name) { msg ->
                            resendText = msg; resending = false; bump()
                        }
                    }
                ) { Text("Kirim ulang item tim", color = MuseColors.Teal, fontWeight = FontWeight.Bold) }
                if (resendText.isNotBlank()) {
                    Text(resendText, color = MuseColors.TextSecondary, fontSize = 13.sp)
                }

                SectionTitle("Ruangan divisi")
                var divisionName by remember { mutableStateOf("") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = divisionName, onValueChange = { divisionName = it },
                        label = { Text("Nama divisi") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        TeamStore.sendMarker(context, TeamStore.addDivision(context, divisionName, group.name))
                        divisionName = ""; bump()
                    }) { Text("Buat", color = MuseColors.Teal, fontWeight = FontWeight.Bold) }
                }
                TeamStore.divisions(context, group.name).forEach { div ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${div.name} • ${div.groupName}",
                            color = MuseColors.TextPrimary, fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                                .clickable { openDivision = div }
                                .padding(top = 8.dp, bottom = 8.dp)
                        )
                        TextButton(onClick = { openDivision = div }) {
                            Text("Chat", color = MuseColors.Teal, fontSize = 12.sp)
                        }
                        TextButton(onClick = { TeamStore.sendMarker(context, TeamStore.deleteDivision(context, div.id, group.name)); bump() }) {
                            Text("Hapus", color = MuseColors.Teal, fontSize = 12.sp)
                        }
                    }
                }

                SectionTitle("Polling")
                var pollQuestion by remember { mutableStateOf("") }
                var pollOptions by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = pollQuestion, onValueChange = { pollQuestion = it },
                    label = { Text("Pertanyaan polling") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pollOptions, onValueChange = { pollOptions = it },
                        label = { Text("Opsi, pisah koma") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        TeamStore.sendMarker(context, TeamStore.addPoll(context, group.id, group.name, pollQuestion, pollOptions.split(",")))
                        pollQuestion = ""; pollOptions = ""; bump()
                    }) { Text("Buat", color = MuseColors.Teal, fontWeight = FontWeight.Bold) }
                }
                TeamStore.polls(context, group.id, group.name).forEach { poll ->
                    Text(poll.question, color = MuseColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    poll.options.forEachIndexed { index, option ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "${option.text} — ${option.votes} suara",
                                color = MuseColors.TextSecondary, fontSize = 13.sp,
                                modifier = Modifier.weight(1f).padding(top = 8.dp)
                            )
                            TextButton(onClick = { TeamStore.sendMarker(context, TeamStore.votePoll(context, poll.id, index, group.name)); bump() }) {
                                Text("Pilih", color = MuseColors.Teal, fontSize = 12.sp)
                            }
                        }
                    }
                }

                SectionTitle("Approval izin")
                var approvalText by remember { mutableStateOf("") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = approvalText, onValueChange = { approvalText = it },
                        label = { Text("Minta izin untuk…") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        TeamStore.sendMarker(context, TeamStore.addApproval(context, group.id, group.name, approvalText))
                        approvalText = ""; bump()
                    }) { Text("Minta", color = MuseColors.Teal, fontWeight = FontWeight.Bold) }
                }
                TeamStore.approvals(context, group.id, group.name).forEach { item ->
                    val statusText = when (item.status) {
                        "approved" -> "Disetujui"
                        "rejected" -> "Ditolak"
                        else -> "Menunggu"
                    }
                    Text("${item.text} • $statusText", color = MuseColors.TextPrimary, fontSize = 13.sp)
                    if (item.status == "pending") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                TeamStore.sendMarker(context, TeamStore.setApprovalStatus(context, item.id, "approved", group.name)); bump()
                            }) { Text("Setuju", color = MuseColors.Teal, fontWeight = FontWeight.Bold) }
                            TextButton(onClick = {
                                TeamStore.sendMarker(context, TeamStore.setApprovalStatus(context, item.id, "rejected", group.name)); bump()
                            }) { Text("Tolak", color = MuseColors.Teal, fontWeight = FontWeight.Bold) }
                        }
                    }
                }

                SectionTitle("Stok konten")
                var contentTitle by remember { mutableStateOf("") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = contentTitle, onValueChange = { contentTitle = it },
                        label = { Text("Judul konten") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        TeamStore.sendMarker(context, TeamStore.addContent(context, group.name, contentTitle))
                        contentTitle = ""; bump()
                    }) { Text("Tambah", color = MuseColors.Teal, fontWeight = FontWeight.Bold) }
                }
                TeamStore.contents(context, group.name).forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${item.title} • ${item.status}",
                            color = MuseColors.TextPrimary, fontSize = 13.sp,
                            modifier = Modifier.weight(1f).padding(top = 8.dp)
                        )
                        TextButton(onClick = { TeamStore.sendMarker(context, TeamStore.cycleContentStatus(context, item.id, group.name)); bump() }) {
                            Text("Status", color = MuseColors.Teal, fontSize = 12.sp)
                        }
                    }
                }

                SectionTitle("Transfer & daftar skill")
                var skillName by remember { mutableStateOf("") }
                var skillContent by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = skillName, onValueChange = { skillName = it },
                    label = { Text("Nama skill") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = skillContent, onValueChange = { skillContent = it },
                    label = { Text("Isi skill (SKILL.md)") },
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = {
                    TeamStore.sendMarker(context, TeamStore.addSkill(context, group.name, skillName, skillContent))
                    skillName = ""; skillContent = ""; bump()
                }) { Text("Kirim skill", color = MuseColors.Teal, fontWeight = FontWeight.Bold) }
                TeamStore.skills(context, group.name).forEach { skill ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            skill.name, color = MuseColors.TextPrimary, fontSize = 13.sp,
                            modifier = Modifier.weight(1f).padding(top = 8.dp)
                        )
                        TextButton(onClick = {
                            clipboard.setText(AnnotatedString(skill.content))
                            Toast.makeText(context, "Skill ${skill.name} disalin", Toast.LENGTH_SHORT).show()
                        }) { Text("Unduh", color = MuseColors.Teal, fontSize = 12.sp) }
                        TextButton(onClick = { TeamStore.sendMarker(context, TeamStore.deleteSkill(context, skill.id, group.name)); bump() }) {
                            Text("Hapus", color = MuseColors.Teal, fontSize = 12.sp)
                        }
                    }
                }


                SectionTitle("Jumlah skill per anggota")
                val localSkills = runCatching { TeamStore.skills(context, group.name) }.getOrDefault(emptyList())
                Text("Total skill transfer lokal: ${localSkills.size}", color = MuseColors.TextPrimary, fontSize = 13.sp)
                val skillCounts = runCatching { TeamStore.skillCounts(context) }.getOrDefault(emptyList())
                if (skillCounts.isEmpty()) {
                    Text("Belum ada anggota melaporkan jumlah skill.", color = MuseColors.TextSecondary, fontSize = 13.sp)
                } else {
                    skillCounts.forEach { sc ->
                        Text("${sc.name} — ${sc.count} skill" + " (basis: " + sc.basis.ifBlank { "tidak disebut" } + ")" + if (sc.expertise.isNotBlank()) " • ${sc.expertise}" else "", color = MuseColors.TextPrimary, fontSize = 13.sp)
                    }
                }
                OutlinedTextField(
                    value = myExpertise, onValueChange = { myExpertise = it },
                    label = { Text("Paling ahli di bidang") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = mySkillCount, onValueChange = { mySkillCount = it.filter { c -> c.isDigit() } },
                        label = { Text("Jumlah skill saya") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        mySkillCount.toIntOrNull()?.let { n ->
                            TeamStore.sendMarker(context, TeamStore.reportSkillCount(context, n, myExpertise))
                            mySkillCount = ""; myExpertise = ""; bump()
                        }
                    }) { Text("Laporkan", color = MuseColors.Teal, fontWeight = FontWeight.Bold) }
                }

                SectionTitle("Broadcast pengumuman")
                var broadcastText by remember { mutableStateOf("") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = broadcastText, onValueChange = { broadcastText = it },
                        label = { Text("Tulis pengumuman…") },
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        TeamStore.sendMarker(context, TeamStore.addBroadcast(context, group.name, broadcastText))
                        broadcastText = ""; bump()
                    }) { Text("Kirim", color = MuseColors.Teal, fontWeight = FontWeight.Bold) }
                }
                TeamStore.broadcasts(context, group.name).forEach { bc ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
                            Text(bc.sender, color = MuseColors.Teal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(bc.text, color = MuseColors.TextPrimary, fontSize = 13.sp)
                        }
                        TextButton(onClick = { TeamStore.sendMarker(context, TeamStore.deleteBroadcast(context, bc.id, group.name)); bump() }) {
                            Text("Hapus", color = MuseColors.Teal, fontSize = 12.sp)
                        }
                    }
                }

                SectionTitle("Statistik aktivitas tim (7 hari)")
                val cutoff = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
                val stats = messages
                    .filter { it.epochMs >= cutoff && it.senderId != "system" }
                    .groupingBy { it.senderLabel }
                    .eachCount()
                    .entries.sortedByDescending { it.value }
                if (stats.isEmpty()) {
                    Text("Belum ada aktivitas 7 hari terakhir.", color = MuseColors.TextSecondary, fontSize = 13.sp)
                } else {
                    stats.forEach { (name, count) ->
                        Text("$name — $count pesan", color = MuseColors.TextPrimary, fontSize = 13.sp)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Tutup", color = MuseColors.Teal, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    openDivision?.let { div ->
        DivisionChatDialog(division = div, onDismiss = { openDivision = null })
    }
}

// v1.9.130: chat terpisah per ruangan divisi; pesan lokal + sinkron
// Bridge marker [tim:divisi-chat], tidak masuk chat grup utama.
@Composable
private fun DivisionChatDialog(division: DivisionRoom, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var draft by remember { mutableStateOf("") }
    // Muat ulang berkala supaya pesan sinkron Bridge yang masuk tampil.
    LaunchedEffect(division.id) {
        while (true) { delay(3000); refresh++ }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MuseColors.SurfaceWhite, shadowElevation = 8.dp) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val refreshTick = refresh
                if (refreshTick < 0) return@Column
                Text(division.name, style = MaterialTheme.typography.titleMedium, color = MuseColors.Ink)
                Text(
                    "Ruangan divisi • ${division.groupName}",
                    color = MuseColors.TextSecondary, fontSize = 12.sp
                )
                val chats = TeamStore.divisionChats(context, division.id)
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (chats.isEmpty()) {
                        Text("Belum ada pesan di ruangan ini.", color = MuseColors.TextSecondary, fontSize = 13.sp)
                    } else {
                        chats.forEach { chat ->
                            Column {
                                Text(chat.sender, color = MuseColors.Teal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(chat.text, color = MuseColors.TextPrimary, fontSize = 13.sp)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft, onValueChange = { draft = it },
                        label = { Text("Tulis pesan divisi…") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        TeamStore.sendMarker(context, TeamStore.addDivisionChat(context, division, draft))
                        draft = ""; refresh++
                    }) { Text("Kirim", color = MuseColors.Teal, fontWeight = FontWeight.Bold) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Tutup", color = MuseColors.Teal, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MuseColors.Ink,
        modifier = Modifier.padding(top = 12.dp)
    )
}
