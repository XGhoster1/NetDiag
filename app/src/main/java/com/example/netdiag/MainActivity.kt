package com.example.netdiag

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.netdiag.ui.theme.NetDiagTheme
import android.content.Intent
import android.net.ProxyInfo
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.unit.dp
import androidx.core.util.TimeUtils.formatDuration

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AppScreen(openDateSettings = {
            startActivity(Intent(Settings.ACTION_DATE_SETTINGS))
        } )}
    }
}

class CheckViewModel: ViewModel() {
    var timeResult by mutableStateOf<TimeCheckResult?>(null)
        private set
    var proxyResult by mutableStateOf<ProxyCheckResult?>(null)
        private set
    var loading by mutableStateOf(false)
        private set

    fun runChecks(context: android.content.Context) {
        loading = true
        viewModelScope.launch {
            val t = TimeCheckResult.TimeChecker.checkTime()
            val p = ProxyChecker.checkProxy(context)
            timeResult = t
            proxyResult = p
            loading = false
        }

    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScreen(openDateSettings: () -> Unit) {
    val vm = remember { CheckViewModel() }
    val ctx = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(Unit) { vm.runChecks(ctx) }

    MaterialTheme {
        Scaffold(
            topBar = { TopAppBar(title = { Text("Integrity Checks") }) }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .padding(16.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(onClick = { vm.runChecks(ctx) }, enabled = !vm.loading) {
                    Text(if (vm.loading) "Checking..." else "Re-run Checks")
                }

                TimeCard(vm.timeResult, openDateSettings)
                ProxyCard(vm.proxyResult)
            }
        }
    }
}

@Composable
private fun TimeCard(result: TimeCheckResult?, openDateSettings: () -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Time Check", style = MaterialTheme.typography.titleMedium)
            when {
                result == null -> Text("No result yet.")
                result.serverNowMs == null -> Text("Couldn’t reach time server.")
                else -> {
                    val skewStr = result.skewMs?.let {
                        formatDuration(it) + if (it < 0) "(device behind)" else " (device ahead)"
                    } ?: "unknown"
                    Text("Time difference : $skewStr")
                    Text("Within tolerance (±5 min): ${result.isWithinTolerance}")
                    if (!result.isWithinTolerance) {
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = openDateSettings) {
                            Text("Open Date & Time Settings")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProxyCard(result: ProxyCheckResult?) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Proxy Check", style = MaterialTheme.typography.titleMedium)
            when {
                result == null -> Text("No result yet.")
                !result.hasProxy -> Text("No HTTP proxy detected on the active network.")
                else -> {
                    val p: ProxyInfo = result.proxy!!
                    Text("Proxy detected:")
                    Text("Host: ${p.host ?: "?"}")
                    Text("Port: ${p.port}")
                    p.exclusionList?.takeIf { it.isNotEmpty() }?.let {
                        Text("Exclusions: ${it.joinToString()}")
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Note: Proxies may be set per Wi‑Fi network (Advanced) or via device policy.")
                }
            }
        }
    }
}

fun formatDuration(ms: Long): String {
    val totalSeconds = kotlin.math.abs(ms) / 1000
    val days = totalSeconds / (24 * 3600)
    val hours = (totalSeconds % (24 * 3600)) / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return buildString {
        if (days > 0) append("$days day${if (days != 1L) "s" else ""} ")
        if (hours > 0) append("$hours h ")
        if (minutes > 0) append("$minutes min ")
        if (seconds > 0 && days == 0L) append("$seconds s")
        if (isEmpty()) append("0 s")
    }.trim()
}