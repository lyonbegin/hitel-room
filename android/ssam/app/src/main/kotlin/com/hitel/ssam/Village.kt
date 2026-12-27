package com.hitel.ssam

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Existing enrollments are the source of truth; no client-issued rewards. */
@Composable fun VillageWorld(vm: TutorModel) {
    var discover by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(null) }
    BackHandler(discover || selected != null) { discover = false; selected = null }
    if (discover) {
        Column {
            TextButton(onClick = { discover = false }) { Text("나의 세계로") }
            Box(Modifier.weight(1f)) { Home(vm) }
        }
        return
    }
    val course = vm.book.classes.firstOrNull { it.course.id == selected }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (course != null) {
            TextButton(onClick = { selected = null }) { Text("나의 세계로") }
            Heading(course.course.name + " 마을")
            Small("완료한 수업: " + course.days.count { it.done })
            Small("마을 엔진 및 서버 하트 장부 연결 전")
            Button(onClick = { vm.lesson(course) }, modifier = Modifier.fillMaxWidth()) { Text("오늘의 수업 시작") }
        } else {
            Heading("나의 세계", 26)
            Small("수업 하나마다 마을 하나")
            Button(onClick = { discover = true }, modifier = Modifier.fillMaxWidth()) { Text("새 마을 만들기") }
            if (vm.book.classes.isEmpty()) Small("수업을 선택하면 첫 마을이 생겨요.")
            vm.book.classes.forEach { row ->
                OutlinedButton(onClick = { selected = row.course.id }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(8.dp)) {
                        Heading(row.course.name + " 마을", 18)
                        Small("완료한 수업: " + row.days.count { it.done })
                    }
                }
            }
        }
    }
}
