package com.example.flock

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.CalendarContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.flock.ui.theme.FlockTheme
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FlockTheme {
                FlockApp()
            }
        }
    }
}

@Composable
fun FlockApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var latestInvitation by remember { mutableStateOf<Invitation?>(null) }
    val userProfile = remember { mutableStateOf(UserProfile("You", mutableStateListOf("Hiking", "Reading", "Live Music"))) }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppScreen.entries.filter { it.icon != null }.forEach { screen ->
                item(
                    icon = { Icon(screen.icon!!, contentDescription = screen.title) },
                    label = { Text(screen.title) },
                    selected = currentRoute?.startsWith(screen.route) == true,
                    onClick = { navController.navigate(screen.route) }
                )
            }
        }
    ) {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            FlockNavHost(
                navController = navController,
                modifier = Modifier.padding(innerPadding),
                latestInvitation = latestInvitation,
                userProfile = userProfile.value,
                onSendInvitation = {
                    latestInvitation = it
                    navController.navigate(AppScreen.CHAT.route)
                }
            )
        }
    }
}

@Composable
fun FlockNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    latestInvitation: Invitation?,
    userProfile: UserProfile,
    onSendInvitation: (Invitation) -> Unit
) {
    NavHost(navController = navController, startDestination = AppScreen.MAP.route, modifier = modifier) {
        composable(AppScreen.MAP.route) {
            MapScreen(userProfile = userProfile, onNavigateToFriendSelection = { spotName ->
                navController.navigate("${AppScreen.FriendSelection.route}/$spotName")
            })
        }
        composable(AppScreen.CHAT.route) {
            ChatScreen(invitation = latestInvitation)
        }
        composable(AppScreen.PROFILE.route) {
            ProfileScreen(userProfile = userProfile, onNavigateToBusiness = { navController.navigate(AppScreen.Business.route) })
        }
        composable(AppScreen.Business.route) {
            BusinessScreen(onNavigateToRegistration = { tier ->
                navController.navigate("${AppScreen.BusinessRegistration.route}/$tier")
            })
        }
        composable("${AppScreen.BusinessRegistration.route}/{tier}") { backStackEntry ->
            val tier = backStackEntry.arguments?.getString("tier")
            BusinessRegistrationScreen(tier = tier, onRegistrationComplete = { businessName ->
                navController.navigate("${AppScreen.BusinessDashboard.route}/$businessName") {
                    popUpTo(AppScreen.Business.route)
                }
            })
        }
        composable("${AppScreen.BusinessDashboard.route}/{businessName}") { backStackEntry ->
            val businessName = backStackEntry.arguments?.getString("businessName")
            BusinessDashboardScreen(businessName = businessName, onNavigateToCreateAd = { navController.navigate(AppScreen.AdCreation.route) })
        }
        composable(AppScreen.AdCreation.route) {
            AdCreationScreen(onAdCreated = { navController.popBackStack() })
        }
        composable("${AppScreen.FriendSelection.route}/{spotName}") { backStackEntry ->
            val spotName = backStackEntry.arguments?.getString("spotName")
            FriendSelectionScreen(spotName = spotName, onSendInvitation = onSendInvitation)
        }
    }
}

enum class AppScreen(val title: String, val icon: ImageVector?, val route: String) {
    MAP("Map", Icons.Default.Place, "map"),
    CHAT("Chat", Icons.Default.MailOutline, "chat"),
    PROFILE("Profile", Icons.Default.AccountBox, "profile"),
    Business("For Business", null, "business"),
    BusinessRegistration("", null, "business-registration"),
    BusinessDashboard("", null, "business-dashboard"),
    AdCreation("", null, "ad-creation"),
    FriendSelection("", null, "friend-selection")
}

data class UserProfile(val name: String, val interests: MutableList<String>)
data class MeetupSpot(
    val name: String,
    val position: LatLng,
    val description: String,
    val associatedInterests: List<String> = emptyList(),
    val websiteUrl: String? = null
)
data class Friend(val name: String, val interests: List<String>)
data class FriendGroup(val name: String, val members: List<Friend>)
data class Message(val sender: String, val text: String, val isSystemMessage: Boolean = false)
data class Invitation(
    val spotName: String,
    val description: String,
    val cashPool: String,
    val date: String,
    val time: String,
    val invitedFriends: List<Friend>
)
data class SuggestedMeetup(val title: String, val spot: MeetupSpot)


val allInterests = listOf("Hiking", "Reading", "Live Music", "Art", "History", "Science", "Gaming", "Movies", "Photography", "Coffee", "Dancing", "Amusement Park")
val meetupSpots = listOf(
    MeetupSpot("Rittenhouse Square", LatLng(39.9496, -75.1726), "Popular park in Philadelphia", listOf("Hiking", "Art", "Reading")),
    MeetupSpot("Point State Park", LatLng(40.4414, -80.0130), "Park at the confluence of three rivers in Pittsburgh", listOf("Hiking", "History")),
    MeetupSpot("Hersheypark", LatLng(40.2885, -76.6545), "Chocolate-themed amusement park", listOf("Amusement Park"), "https://www.hersheypark.com/tickets/"),
    MeetupSpot("Philadelphia Museum of Art", LatLng(39.9656, -75.1810), "Major art museum", listOf("Art", "History"), "https://philamuseum.org/"),
    MeetupSpot("Carnegie Museum of Natural History", LatLng(40.4438, -79.9496), "Natural history museum", listOf("History", "Science"), "https://carnegiemnh.org/")
)
val friends = listOf(
    Friend("Alice", listOf("Hiking", "Photography")),
    Friend("Bob", listOf("Live Music", "Coffee")),
    Friend("Charlie", listOf("Reading", "Art", "Hiking")),
    Friend("David", listOf("Gaming", "Movies")),
    Friend("Eve", listOf("Live Music", "Dancing"))
)

val friendGroups = listOf(
    FriendGroup("Work Friends", friends.subList(0, 2)),
    FriendGroup("College Buddies", friends.subList(2, 5))
)

@Composable
fun MapScreen(userProfile: UserProfile, onNavigateToFriendSelection: (String) -> Unit) {
    val pennsylvania = LatLng(41.2033, -77.1945)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(pennsylvania, 7f)
    }
    var selectedSpot by remember { mutableStateOf<MeetupSpot?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val suggestedMeetups = remember(userProfile.interests) {
        meetupSpots.mapNotNull { spot ->
            val matchingInterest = spot.associatedInterests.firstOrNull { it in userProfile.interests }
            if (matchingInterest != null) {
                SuggestedMeetup("Try '$matchingInterest' at ${spot.name}", spot)
            } else {
                null
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            onMapClick = { selectedSpot = null }
        ) {
            meetupSpots.forEach { spot ->
                Marker(
                    state = rememberMarkerState(position = spot.position),
                    title = spot.name,
                    snippet = spot.description,
                    onInfoWindowClick = { selectedSpot = spot }
                )
            }
        }

        Column(Modifier.align(Alignment.BottomCenter)) {
            selectedSpot?.let { spot ->
                SpotDetailCard(spot, onNavigateToFriendSelection) { url ->
                    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                }
            }

            if (suggestedMeetups.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 4.dp
                ) {
                    Column {
                        Text(
                            "For You",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
                        )
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(suggestedMeetups) { suggestion ->
                                SuggestionCard(suggestion = suggestion) {
                                    coroutineScope.launch {
                                        cameraPositionState.animate(
                                            com.google.android.gms.maps.CameraUpdateFactory.newLatLngZoom(suggestion.spot.position, 15f),
                                            1000
                                        )
                                    }
                                    selectedSpot = suggestion.spot
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpotDetailCard(spot: MeetupSpot, onNavigateToFriendSelection: (String) -> Unit, onVisitWebsite: (String) -> Unit) {
    Card(
        modifier = Modifier.padding(16.dp).fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(spot.name, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(spot.description, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onNavigateToFriendSelection(spot.name) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Set up a meeting")
                }
                spot.websiteUrl?.let {
                    OutlinedButton(
                        onClick = { onVisitWebsite(it) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Visit Website")
                    }
                }
            }
        }
    }
}

@Composable
fun SuggestionCard(suggestion: SuggestedMeetup, onClick: () -> Unit) {
    Card(onClick = onClick) {
        Text(
            text = suggestion.title,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
fun FriendSelectionScreen(spotName: String?, onSendInvitation: (Invitation) -> Unit) {
    val selectedFriends = remember { mutableStateMapOf<Friend, Boolean>() }
    var description by rememberSaveable { mutableStateOf("") }
    var cashPool by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf("") }
    var time by rememberSaveable { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Invite friends to $spotName", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 16.dp))
        LazyColumn(modifier = Modifier.weight(1f)) {
            friendGroups.forEach { group ->
                item {
                    Text(group.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))
                    HorizontalDivider()
                }
                items(group.members) { friend ->
                    FriendRow(friend = friend, isSelected = selectedFriends[friend] ?: false) {
                        selectedFriends[friend] = it
                    }
                }
            }
        }
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Meetup Description") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text("Date (YYYY-MM-DD)") },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedTextField(
                value = time,
                onValueChange = { time = it },
                label = { Text("Time (HH:MM)") },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = cashPool,
            onValueChange = { cashPool = it },
            label = { Text("Cash Pool Amount ($)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                val newInvitation = Invitation(
                    spotName = spotName ?: "Unknown Spot",
                    description = description,
                    cashPool = cashPool,
                    date = date,
                    time = time,
                    invitedFriends = selectedFriends.filterValues { it }.keys.toList()
                )
                onSendInvitation(newInvitation)
            },
            modifier = Modifier.align(Alignment.End)
        ) {
            Text("Send Invitations")
        }
    }
}

@Composable
fun FriendRow(friend: Friend, isSelected: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = isSelected,
            onCheckedChange = onCheckedChange
        )
        Text(friend.name, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
fun ChatScreen(invitation: Invitation?) {
    val messages = remember { mutableStateListOf<Message>() }
    var newMessageText by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current

    LaunchedEffect(invitation) {
        if (invitation != null) {
            val spot = meetupSpots.find { it.name == invitation.spotName }
            val systemMessageText = buildString {
                append("Meetup created at ${invitation.spotName} on ${invitation.date} at ${invitation.time}. ")
                if (invitation.description.isNotBlank()) append("Description: '${invitation.description}'. ")
                if (invitation.cashPool.isNotBlank()) append("Cash pool: $${invitation.cashPool}. ")
                append("Invited: ${invitation.invitedFriends.joinToString { it.name }}.")
                spot?.websiteUrl?.let { append(" Visit their website: $it") }
            }
            if (messages.none { it.text == systemMessageText }) {
                messages.add(0, Message("System", systemMessageText, isSystemMessage = true))
            }
        }
    }

    LaunchedEffect(Unit) {
        if (messages.isEmpty()) {
            messages.add(Message("System", "This is the start of your chat history.", isSystemMessage = true))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).padding(16.dp),
            reverseLayout = true
        ) {
            items(messages.asReversed()) { message ->
                MessageBubble(message)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        if (invitation != null) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Button(
                    onClick = {
                        val cal = Calendar.getInstance()
                        val year = invitation.date.substring(0, 4).toInt()
                        val month = invitation.date.substring(5, 7).toInt() - 1
                        val day = invitation.date.substring(8, 10).toInt()
                        val hour = invitation.time.substring(0, 2).toInt()
                        val minute = invitation.time.substring(3, 5).toInt()
                        cal.set(year, month, day, hour, minute)

                        val intent = Intent(Intent.ACTION_INSERT).apply {
                            data = CalendarContract.Events.CONTENT_URI
                            putExtra(CalendarContract.Events.TITLE, "Meetup at ${invitation.spotName}")
                            putExtra(CalendarContract.Events.DESCRIPTION, invitation.description)
                            putExtra(CalendarContract.Events.EVENT_LOCATION, invitation.spotName)
                            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, cal.timeInMillis)
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text("Add to Calendar")
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newMessageText,
                onValueChange = { newMessageText = it },
                label = { Text("Your message") },
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (newMessageText.isNotBlank()) {
                        messages.add(0, Message("Me", newMessageText))
                        newMessageText = ""
                    }
                },
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text("Send")
            }
        }
    }
}

@Composable
fun MessageBubble(message: Message) {
    val horizontalAlignment = if (message.isSystemMessage) Alignment.CenterHorizontally else if (message.sender == "Me") Alignment.End else Alignment.Start
    val bubbleColor = if (message.isSystemMessage) MaterialTheme.colorScheme.secondaryContainer else if (message.sender == "Me") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = horizontalAlignment
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = bubbleColor,
            tonalElevation = 2.dp
        ) {
            Text(
                text = message.text,
                modifier = Modifier.padding(12.dp),
                style = if (message.isSystemMessage) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge
            )
        }
        if (!message.isSystemMessage) {
            Text(
                text = message.sender,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(userProfile: UserProfile, onNavigateToBusiness: () -> Unit) {
    var newInterest by rememberSaveable { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Hello, ${userProfile.name}!", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(24.dp))

        Text("Your Interests", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            userProfile.interests.forEach { interest ->
                InputChip(
                    selected = false,
                    onClick = { /* Not used */ },
                    label = { Text(interest) },
                    trailingIcon = {
                        IconButton(onClick = { userProfile.interests.remove(interest) }) {
                            Icon(Icons.Default.Close, contentDescription = "Remove interest")
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newInterest,
                onValueChange = { newInterest = it },
                label = { Text("Add an interest") },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = {
                if (newInterest.isNotBlank()) {
                    userProfile.interests.add(newInterest)
                    newInterest = ""
                }
            }) {
                Icon(Icons.Default.Add, contentDescription = "Add interest")
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(onClick = onNavigateToBusiness, modifier = Modifier.fillMaxWidth()) {
            Text("For Business")
        }
    }
}

@Composable
fun BusinessScreen(onNavigateToRegistration: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Partner with Flock", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(bottom = 16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            BusinessTierCard("Base", "$35/mo", listOf("Appear on the map", "Display your information")) {
                onNavigateToRegistration("Base")
            }
            BusinessTierCard("Premium", "$50/mo", listOf("Base features", "Highlighted placement", "Visitor analytics", "Run advertisements")) {
                onNavigateToRegistration("Premium")
            }
        }
    }
}

@Composable
fun BusinessTierCard(tier: String, price: String, features: List<String>, onGetStarted: () -> Unit) {
    Card(modifier = Modifier.width(180.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(tier, style = MaterialTheme.typography.titleLarge)
            Text(price, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(vertical = 8.dp))
            features.forEach {
                Text("• $it", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = onGetStarted, modifier = Modifier.fillMaxWidth()) {
                Text("Get Started")
            }
        }
    }
}

@Composable
fun BusinessRegistrationScreen(tier: String?, onRegistrationComplete: (String) -> Unit) {
    var businessName by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var website by rememberSaveable { mutableStateOf("") }
    var contactEmail by rememberSaveable { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }

    if (submitted) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Registration submitted! Thank you.", style = MaterialTheme.typography.headlineSmall)
        }
        LaunchedEffect(Unit) {
            delay(2000)
            onRegistrationComplete(businessName)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                Text("Register for $tier Plan", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 16.dp))
                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text("Business Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it },
                    label = { Text("Website URL") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = contactEmail,
                    onValueChange = { contactEmail = it },
                    label = { Text("Contact Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = { submitted = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Submit")
                }
            }
        }
    }
}

@Composable
fun BusinessDashboardScreen(businessName: String?, onNavigateToCreateAd: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text("Welcome, $businessName", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(bottom = 16.dp))
            Text("This is your business dashboard. More features coming soon!", textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 24.dp))
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Visitor Analytics", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
                    Text("Top Interests: Hiking, Live Music, Art")
                    Text("Busiest Day: Saturday")
                    Text("Popular Age Group: 25-34")
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Advertising", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
                    Text("Your current plan allows for 5 featured listings per month.")
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { onNavigateToCreateAd() }) {
                        Text("Create New Ad")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdCreationScreen(onAdCreated: () -> Unit) {
    var adTitle by rememberSaveable { mutableStateOf("") }
    var adText by rememberSaveable { mutableStateOf("") }
    var targetInterest by rememberSaveable { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }

    if (submitted) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Ad created successfully!", style = MaterialTheme.typography.headlineSmall)
        }
        LaunchedEffect(Unit) {
            delay(2000)
            onAdCreated()
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                Text("Create a New Ad", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 16.dp))
                OutlinedTextField(
                    value = adTitle,
                    onValueChange = { adTitle = it },
                    label = { Text("Ad Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = adText,
                    onValueChange = { adText = it },
                    label = { Text("Ad Text") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Target Interest", style = MaterialTheme.typography.titleMedium)
                FlowRow(modifier = Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    allInterests.forEach { interest ->
                        InputChip(
                            selected = targetInterest == interest,
                            onClick = { targetInterest = interest },
                            label = { Text(interest) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = { submitted = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Create Ad")
                }
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
fun FlockAppPreview() {
    FlockTheme {
        FlockApp()
    }
}
