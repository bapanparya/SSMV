
package `in`.ac.ssmkeshpur.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.Html
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

private const val COLLEGE_URL = "https://ssmkeshpur.ac.in"

private const val NOTICES_API =
    "$COLLEGE_URL/wp-json/wp/v2/posts?per_page=25&_fields=id,date,link,title,excerpt"

private const val STUDENT_LOGIN =
    "https://ssmv-cloud.in/StudentPortal/Login.aspx"

private const val STAFF_LOGIN =
    "https://ssmv-cloud.in/Login.aspx?redirecturl=College&type=S"

private const val ALUMNI_LOGIN =
    "https://ssmv-cloud.in/alumni/alumnilogin.aspx"

private const val NOTIFICATION_TOPIC = "all_users"

class MainActivity : ComponentActivity() {

    private var notificationUrl by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        notificationUrl = intent?.getStringExtra("notice_url")

        requestNotificationPermission()
        subscribeToNotifications()

        WindowCompat.setDecorFitsSystemWindows(window, true)

        setContent {
            SSMVApp(notificationUrl)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        notificationUrl = intent.getStringExtra("notice_url")
    }

    private fun requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (
                checkSelfPermission(
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    2001
                )
            }
        }
    }

    private fun subscribeToNotifications() {

        FirebaseMessaging.getInstance()
            .subscribeToTopic(NOTIFICATION_TOPIC)
            .addOnCompleteListener { task ->

                if (!task.isSuccessful) {
                    android.util.Log.e(
                        "SSMV",
                        "Notification subscription failed",
                        task.exception
                    )
                } else {
                    android.util.Log.d(
                        "SSMV",
                        "Subscribed to all_users"
                    )
                }
            }
    }
}

private enum class Tab(val label: String) {
    HOME("Home"),
    NOTICES("Notices"),
    STUDENT("Student"),
    ABOUT("About")
}

private val Navy = Color(0xFF103B70)
private val Blue = Color(0xFF1557A6)
private val Pale = Color(0xFFF2F6FC)

private data class Notice(
    val id: Int,
    val date: String,
    val link: String,
    val title: String,
    val excerpt: String
)

private suspend fun fetchNotices(): List<Notice> =
    withContext(Dispatchers.IO) {

        val connection =
            (URL(NOTICES_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 20000
                setRequestProperty("Accept", "application/json")
            }

        try {
            if (connection.responseCode != 200) {
                error("Notice service returned HTTP ${connection.responseCode}")
            }

            val body = connection.inputStream.bufferedReader().use {
                it.readText()
            }

            val array = JSONArray(body)

            (0 until array.length()).map { i ->

                val item = array.getJSONObject(i)

                Notice(
                    id = item.optInt("id"),
                    date = item.optString("date"),
                    link = item.optString("link", COLLEGE_URL),

                    title = Html.fromHtml(
                        item.optJSONObject("title")
                            ?.optString("rendered").orEmpty(),
                        Html.FROM_HTML_MODE_COMPACT
                    ).toString(),

                    excerpt = Html.fromHtml(
                        item.optJSONObject("excerpt")
                            ?.optString("rendered").orEmpty(),
                        Html.FROM_HTML_MODE_COMPACT
                    ).toString().replace(Regex("\\s+"), " ").trim()
                )
            }

        } finally {
            connection.disconnect()
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SSMVApp(notificationUrl: String?) {

    var selected by remember { mutableStateOf(Tab.HOME) }
    var webUrl by remember { mutableStateOf(COLLEGE_URL) }
    var showWeb by remember { mutableStateOf(false) }

    // Open the notice received through a notification.
    LaunchedEffect(notificationUrl) {

        val target = notificationUrl
            ?.takeIf { it.startsWith("https://") }

        if (target != null) {
            webUrl = target
            showWeb = true
        }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Navy,
            secondary = Blue,
            background = Pale,
            surface = Color.White
        )
    ) {

        Scaffold(

            topBar = {
                TopAppBar(
                    title = {
                        Column {

                            Text(
                                "SSMV",
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            )

                            Text(
                                "Sukumar Sengupta Mahavidyalaya",
                                fontSize = 11.sp
                            )
                        }
                    },

                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Navy,
                        titleContentColor = Color.White
                    ),

                    actions = {
                        IconButton(
                            onClick = {
                                webUrl = COLLEGE_URL
                                showWeb = true
                            }
                        ) {
                            Icon(
                                Icons.Default.Language,
                                "Open website",
                                tint = Color.White
                            )
                        }
                    }
                )
            },

            bottomBar = {
                NavigationBar(containerColor = Color.White) {

                    Tab.values().forEach { tab ->

                        val icon = when (tab) {
                            Tab.HOME -> Icons.Default.Home
                            Tab.NOTICES -> Icons.Default.Campaign
                            Tab.STUDENT -> Icons.Default.School
                            Tab.ABOUT -> Icons.Default.Info
                        }

                        NavigationBarItem(
                            selected = selected == tab && !showWeb,

                            onClick = {
                                selected = tab
                                showWeb = false
                            },

                            icon = {
                                Icon(icon, contentDescription = tab.label)
                            },

                            label = {
                                Text(tab.label)
                            }
                        )
                    }
                }
            },

            containerColor = Pale

        ) { padding ->

            if (showWeb) {

                WebPage(
                    webUrl,
                    Modifier.padding(padding)
                ) {
                    showWeb = false
                }

            } else {

                when (selected) {

                    Tab.HOME -> HomeScreen(
                        Modifier.padding(padding),
                        onNotices = { selected = Tab.NOTICES },
                        onStudent = { selected = Tab.STUDENT },
                        onOpen = {
                            webUrl = it
                            showWeb = true
                        }
                    )

                    Tab.NOTICES -> NoticeScreen(
                        Modifier.padding(padding),
                        onOpen = {
                            webUrl = it
                            showWeb = true
                        }
                    )

                    Tab.STUDENT -> StudentScreen(
                        Modifier.padding(padding),
                        onOpen = {
                            webUrl = it
                            showWeb = true
                        }
                    )

                    Tab.ABOUT -> AboutScreen(
                        Modifier.padding(padding),
                        onOpen = {
                            webUrl = it
                            showWeb = true
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    modifier: Modifier,
    onNotices: () -> Unit,
    onStudent: () -> Unit,
    onOpen: (String) -> Unit
) {

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        item {

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Navy
                ),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {

                Column(Modifier.padding(22.dp)) {

                    Text(
                        "WELCOME TO",
                        color = Color(0xFFB9D8FF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        "Sukumar Sengupta\nMahavidyalaya",
                        color = Color.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 31.sp
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Keshpur, Paschim Medinipur, West Bengal",
                        color = Color.White.copy(alpha = .9f),
                        fontSize = 13.sp
                    )

                    Spacer(Modifier.height(16.dp))

                    Text(
                        "Education for Knowledge, Values and Excellence",
                        color = Color(0xFFE0EDFF),
                        fontSize = 13.sp
                    )

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = { onOpen(COLLEGE_URL) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White
                        )
                    ) {
                        Text("Visit College Website", color = Navy)

                        Spacer(Modifier.width(6.dp))

                        Icon(
                            Icons.Default.ArrowForward,
                            null,
                            tint = Navy
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Quick Access",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
        }

        item {

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    QuickCard(
                        "Notices",
                        "Latest announcements",
                        Icons.Default.Campaign,
                        Modifier.weight(1f),
                        onNotices
                    )

                    QuickCard(
                        "Student Corner",
                        "Student portal",
                        Icons.Default.School,
                        Modifier.weight(1f),
                        onStudent
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    QuickCard(
                        "Departments",
                        "Courses and faculty",
                        Icons.Default.MenuBook,
                        Modifier.weight(1f)
                    ) {
                        onOpen(COLLEGE_URL)
                    }

                    QuickCard(
                        "Results",
                        "Examination updates",
                        Icons.Default.Assignment,
                        Modifier.weight(1f)
                    ) {
                        onOpen(COLLEGE_URL)
                    }
                }
            }
        }

        item {

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {

                Column(Modifier.padding(16.dp)) {

                    Text(
                        "About the Institution",
                        color = Navy,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        "Established in 2004, Sukumar Sengupta Mahavidyalaya is committed to inclusive higher education and the holistic development of students.",
                        color = Color(0xFF4C596A),
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )

                    TextButton(
                        onClick = { onOpen(COLLEGE_URL) }
                    ) {
                        Text("Explore more")
                    }
                }
            }
        }

        item {
            Text(
                "Official digital platform • ssmkeshpur.ac.in",
                color = Color.Gray,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun QuickCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    onClick: () -> Unit
) {

    Card(
        modifier.height(118.dp).clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        shape = RoundedCornerShape(16.dp)
    ) {

        Column(
            Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {

            Icon(icon, null, tint = Blue)

            Column {

                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    color = Navy,
                    fontSize = 14.sp
                )

                Text(
                    subtitle,
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun NoticeScreen(
    modifier: Modifier,
    onOpen: (String) -> Unit
) {

    var notices by remember {
        mutableStateOf<List<Notice>>(emptyList())
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var loading by remember {
        mutableStateOf(true)
    }

    LaunchedEffect(Unit) {

        try {
            notices = fetchNotices()

        } catch (e: Exception) {
            error = e.message ?: "Unable to load notices"

        } finally {
            loading = false
        }
    }

    Column(modifier.fillMaxSize()) {

        Text(
            "Latest College Notices",
            Modifier.padding(
                start = 16.dp,
                top = 16.dp,
                bottom = 8.dp
            ),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        when {

            loading -> {

                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            error != null -> {

                Column(Modifier.padding(16.dp)) {

                    Text(
                        "Notice list could not be loaded.",
                        color = Color(0xFFB3261E),
                        fontWeight = FontWeight.Bold
                    )

                    Text(error ?: "")

                    TextButton(
                        onClick = {
                            error = null
                            loading = true
                        }
                    ) {
                        Text("Retry")
                    }
                }
            }

            notices.isEmpty() -> {

                Text(
                    "No notices are currently available.",
                    Modifier.padding(16.dp)
                )
            }

            else -> {

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    items(notices, key = { it.id }) { notice ->

                        Card(
                            Modifier.fillMaxWidth().clickable {
                                onOpen(notice.link)
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            )
                        ) {

                            Column(Modifier.padding(14.dp)) {

                                Text(
                                    notice.title.ifBlank {
                                        "College Notice"
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    color = Navy,
                                    fontSize = 15.sp
                                )

                                if (notice.excerpt.isNotBlank()) {

                                    Spacer(Modifier.height(5.dp))

                                    Text(
                                        notice.excerpt.take(180),
                                        color = Color.DarkGray,
                                        fontSize = 12.sp
                                    )
                                }

                                Spacer(Modifier.height(8.dp))

                                Text(
                                    notice.date.take(10) +
                                        "  •  Open notice",
                                    color = Blue,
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

@Composable
private fun StudentScreen(
    modifier: Modifier,
    onOpen: (String) -> Unit
) {

    Column(
        modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            "Student & Campus Portals",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Text(
            "Choose the portal you want to access.",
            color = Color.DarkGray
        )

        PortalCard(
            "Student Login",
            "Access the student portal",
            Icons.Default.Person
        ) {
            onOpen(STUDENT_LOGIN)
        }

        PortalCard(
            "Staff Login",
            "Faculty and staff access",
            Icons.Default.Badge
        ) {
            onOpen(STAFF_LOGIN)
        }

        PortalCard(
            "Alumni Login",
            "Alumni portal access",
            Icons.Default.Groups
        ) {
            onOpen(ALUMNI_LOGIN)
        }

        PortalCard(
            "College Website",
            "Official information and resources",
            Icons.Default.Language
        ) {
            onOpen(COLLEGE_URL)
        }
    }
}

@Composable
private fun PortalCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {

    Card(
        Modifier.fillMaxWidth().clickable {
            onClick()
        },
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {

        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            Icon(
                icon,
                null,
                tint = Blue,
                modifier = Modifier.size(28.dp)
            )

            Column(Modifier.weight(1f)) {

                Text(
                    title,
                    color = Navy,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    subtitle,
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }

            Icon(
                Icons.Default.OpenInNew,
                null,
                tint = Blue
            )
        }
    }
}

@Composable
private fun AboutScreen(
    modifier: Modifier,
    onOpen: (String) -> Unit
) {

    Column(
        modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            "About SSMV",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Text(
            "Sukumar Sengupta Mahavidyalaya",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )

        Text("Established: 9 March 2004")
        Text("Affiliation: Vidyasagar University")
        Text("Location: Keshpur, Paschim Medinipur, West Bengal – 721150")

        HorizontalDivider()

        Text(
            "Official Website",
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        TextButton(
            onClick = { onOpen(COLLEGE_URL) }
        ) {
            Text(COLLEGE_URL)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebPage(
    url: String,
    modifier: Modifier,
    onBack: () -> Unit
) {

    val context = androidx.compose.ui.platform.LocalContext.current

    val webView = remember(context) {

        WebView(context).apply {

            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true

            webViewClient = object : WebViewClient() {}
            webChromeClient = WebChromeClient()
        }
    }

    LaunchedEffect(url) {

        if (webView.url != url) {
            webView.loadUrl(url)
        }
    }

    BackHandler(enabled = true) {

        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            onBack()
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier.fillMaxSize(),
        update = {
            if (it.url.isNullOrBlank()) {
                it.loadUrl(url)
            }
        }
    )
}
