package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.ui.settings.SettingsPageScreen
import io.github.stableboy1.cookbook.ui.settings.SettingsPage
import io.github.stableboy1.cookbook.ui.components.JustSaved
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.stableboy1.cookbook.data.ThemeMode
import io.github.stableboy1.cookbook.platform.storePhotoBytes
import io.github.stableboy1.cookbook.platform.ProvideAppLanguage
import io.github.stableboy1.cookbook.platform.TimerTexts
import io.github.stableboy1.cookbook.platform.dispatchPlatformBack
import io.github.stableboy1.cookbook.platform.findRecipeLink
import io.github.stableboy1.cookbook.platform.findVideoLink
import io.github.stableboy1.cookbook.platform.hasPlatformBackHandler
import io.github.stableboy1.cookbook.platform.isWebApp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.timer_notif_done
import io.github.stableboy1.cookbook.resources.timer_notif_more
import io.github.stableboy1.cookbook.resources.timer_notif_running
import io.github.stableboy1.cookbook.resources.timer_notif_stop
import io.github.stableboy1.cookbook.social.Account
import io.github.stableboy1.cookbook.ui.components.EdgeSwipeBack
import io.github.stableboy1.cookbook.ui.components.LocalNavAnimation
import io.github.stableboy1.cookbook.ui.components.LocalSharedTransition
import io.github.stableboy1.cookbook.ui.components.LocalSwipingBack
import io.github.stableboy1.cookbook.ui.components.screenArrives
import io.github.stableboy1.cookbook.ui.components.screenLeaves
import io.github.stableboy1.cookbook.ui.detail.DetailScreen
import io.github.stableboy1.cookbook.ui.detail.DetailViewModel
import io.github.stableboy1.cookbook.ui.edit.EditScreen
import io.github.stableboy1.cookbook.ui.edit.EditViewModel
import io.github.stableboy1.cookbook.ui.home.HomeScreen
import io.github.stableboy1.cookbook.ui.home.HomeViewModel
import io.github.stableboy1.cookbook.ui.importer.rememberWebImport
import io.github.stableboy1.cookbook.ui.importer.WebImport
import io.github.stableboy1.cookbook.ui.scan.ScanScreen
import io.github.stableboy1.cookbook.ui.scan.ScanViewModel
import io.github.stableboy1.cookbook.ui.plan.PlanScreen
import io.github.stableboy1.cookbook.ui.plan.PlanViewModel
import io.github.stableboy1.cookbook.ui.report.LocalReportProblem
import io.github.stableboy1.cookbook.ui.report.ReportProblemSheet
import io.github.stableboy1.cookbook.ui.report.ReportsScreen
import io.github.stableboy1.cookbook.ui.settings.SettingsScreen
import io.github.stableboy1.cookbook.ui.settings.SettingsViewModel
import io.github.stableboy1.cookbook.ui.share.IncomingFileDialog
import io.github.stableboy1.cookbook.ui.shopping.ShoppingViewModel
import io.github.stableboy1.cookbook.ui.social.FeedScreen
import io.github.stableboy1.cookbook.ui.social.FeedViewModel
import io.github.stableboy1.cookbook.ui.social.PersonScreen
import io.github.stableboy1.cookbook.ui.social.FriendsScreen
import io.github.stableboy1.cookbook.ui.social.ProfileScreen
import io.github.stableboy1.cookbook.ui.social.SocialViewModel
import io.github.stableboy1.cookbook.ui.tags.TagsScreen
import io.github.stableboy1.cookbook.ui.tags.TagsViewModel
import io.github.stableboy1.cookbook.ui.theme.CookbookTheme
import io.github.stableboy1.cookbook.ui.timer.TimerDoneGlow
import io.github.stableboy1.cookbook.ui.welcome.WelcomeTour
import io.github.stableboy1.cookbook.ui.whatsnew.LATEST_WHATS_NEW
import io.github.stableboy1.cookbook.ui.whatsnew.WhatsNewSheet
import io.github.stableboy1.cookbook.ui.whatsnew.whatsNewSince
import io.github.stableboy1.cookbook.ui.wheel.WheelScreen
import io.github.stableboy1.cookbook.ui.wheel.WheelViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.stringResource

@Serializable
object HomeRoute

@Serializable
object TagsRoute

@Serializable
data class DetailRoute(val id: Long)

/** [id] 0 = new recipe. */
@Serializable
data class EditRoute(val id: Long = 0L, val step: Int = 0)

@Serializable
object SettingsRoute

/** One of the settings with a page of its own. */
@Serializable
data class SettingsPageRoute(val page: String)

@Serializable
object ScanRoute

@Serializable
object FriendsRoute

@Serializable
object ProfileRoute

@Serializable
object FeedRoute

@Serializable
data class PersonRoute(val personId: String)

@Serializable
data class ChatRoute(val friendId: String)

/** [day]: a day in the week to show first (Int.MIN_VALUE = this week). */
@Serializable
data class PlanRoute(val day: Int = Int.MIN_VALUE, val tab: Int = 0)

@Serializable
object WheelRoute

@Serializable
object ReportsRoute

/**
 * [onDarkTheme] lets the platform match its status/navigation bar icons.
 * [incomingFile] is a recipe file opened from another app; it's offered for import.
 */
@Composable
fun App(
    container: AppContainer,
    onDarkTheme: (Boolean) -> Unit = {},
    incomingFile: String? = null,
    onIncomingFileHandled: () -> Unit = {},
    incomingText: String? = null,
    onIncomingTextHandled: () -> Unit = {},
) {
    val repository = container.repository
    // null until read from the database (avoids a flash of the wrong theme or language).
    val themeFlow = remember { repository.observeThemeMode() }
    val languageFlow = remember { repository.observeLanguage() }
    val keepScreenOnFlow = remember { repository.observeKeepScreenOn() }
    val themeMode by themeFlow.collectAsState(initial = null)
    val language by languageFlow.collectAsState(initial = null)
    val keepScreenOn by keepScreenOnFlow.collectAsState(initial = true)
    // Timer alarm choices from Settings (sound off, vibration on by default).
    LaunchedEffect(Unit) { repository.observeTimerSound().collect { container.timers.sound = it } }
    LaunchedEffect(Unit) { repository.observeTimerVibrate().collect { container.timers.vibrate = it } }
    val mode = themeMode ?: return
    val lang = language ?: return
    val dark = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    LaunchedEffect(dark) { onDarkTheme(dark) }
    ProvideAppLanguage(lang.code) {
        // Texts for the "timer running / done" notifications, in the app language.
        val timerTexts = TimerTexts(
            running = stringResource(Res.string.timer_notif_running),
            done = stringResource(Res.string.timer_notif_done),
            more = stringResource(Res.string.timer_notif_more),
            stop = stringResource(Res.string.timer_notif_stop),
        )
        LaunchedEffect(timerTexts) { container.timers.texts = timerTexts }
        AppContent(container, dark, keepScreenOn, incomingFile, onIncomingFileHandled, incomingText, onIncomingTextHandled)
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AppContent(
    container: AppContainer,
    dark: Boolean,
    keepScreenOn: Boolean,
    incomingFile: String?,
    onIncomingFileHandled: () -> Unit,
    incomingText: String?,
    onIncomingTextHandled: () -> Unit,
) {
    CookbookTheme(darkTheme = dark) {
        IncomingFileDialog(container.backup, incomingFile, onIncomingFileHandled)
        val nav = rememberNavController()
        /** A TikTok/Instagram/YouTube Shorts video: a new recipe, filled in from its caption. */
        fun startVideoRecipe(link: String, sharedText: String) {
            EditViewModel.prefill = EditViewModel.Prefill(link, sharedText)
            nav.navigate(EditRoute())
        }
        // A page shared from the browser: offer to import it (the link dialog shows it first).
        val webImport = rememberWebImport(container.backup, onVideo = { startVideoRecipe(it, "") })

        LaunchedEffect(Unit) { container.recipeSharing.run() }
        // Photo names instead of full paths, and photos no recipe uses anymore are removed.
        LaunchedEffect(Unit) {
            try {
                container.repository.tidyPhotos()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                println("Cookbook: tidyPhotos failed: ${e.message}")
            }
        }
        val appScope = rememberCoroutineScope()
        LaunchedEffect(incomingText) {
            incomingText?.let { text ->
                val video = findVideoLink(text)
                if (video != null) {
                    // Any text shared along with the link is usually the caption.
                    startVideoRecipe(video, text.lines().filterNot { "http" in it }.joinToString("\n"))
                } else {
                    webImport.askLink(findRecipeLink(text) ?: text.trim())
                }
                onIncomingTextHandled()
            }
        }
        // Push notifications: keep this device's registration current (signed in, language).
        val account by container.social.account.collectAsState()
        val signedIn = account is Account.SignedIn
        val languageFlow = remember { container.repository.observeLanguage() }
        val pushLanguage by languageFlow.collectAsState(initial = null)
        LaunchedEffect(signedIn, pushLanguage) {
            if (signedIn && pushLanguage != null) container.pushNotifications.refresh()
        }
        // A tapped push notification opens the Feed (or Friends).
        val pushOpened by container.push.opened.collectAsState()
        LaunchedEffect(pushOpened) {
            val target = pushOpened ?: return@LaunchedEffect
            container.push.opened.value = null
            when (target) {
                "friends" -> nav.navigate(FriendsRoute) { launchSingleTop = true }
                "reports" -> nav.navigate(ReportsRoute) { launchSingleTop = true }
                else -> nav.navigate(FeedRoute) { launchSingleTop = true }
            }
        }
        val friends by container.social.friends.collectAsState()
        val feed by container.social.feed.collectAsState()
        val feedSeenFlow = remember { container.repository.observeFeedSeen() }
        val feedSeen by feedSeenFlow.collectAsState(initial = Long.MAX_VALUE)
        val chatMessages by container.social.messages.collectAsState()
        val notifications by container.social.notifications.collectAsState()
        // Friend requests count at Friends, everything else at the Feed.
        val feedNews = feed.orEmpty().count { !it.mine && it.createdAt > feedSeen } +
            chatMessages.orEmpty().count { !it.mine && it.createdAt > feedSeen } +
            notifications.count { !it.read && it.kind != "friend_request" }
        var swipePop by remember { mutableStateOf(false) }
        // The welcome tour: once in a new cookbook, and again from Settings.
        val showWelcomeFlow = remember { container.repository.observeShowWelcome() }
        val firstWelcome by showWelcomeFlow.collectAsState(initial = false)
        var welcomeAgain by remember { mutableStateOf(false) }
        val settled by nav.currentBackStackEntryAsState()
        // "Report a problem", from Settings or an error message's Report button.
        var reportError by remember { mutableStateOf<String?>(null) }
        var reporting by remember { mutableStateOf(false) }
        val openReport: (String?) -> Unit = { error -> reportError = error; reporting = true }
        CompositionLocalProvider(LocalReportProblem provides openReport) {
        // One screen leaves before the next arrives, instead of both showing at once.
        SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransition provides this, LocalSwipingBack provides swipePop) {
        // Web app: slide from the left edge to go back, like an iPhone app.
        val backStack by nav.currentBackStackEntryAsState()
        EdgeSwipeBack(
            enabled = isWebApp && (backStack != null && nav.previousBackStackEntry != null || hasPlatformBackHandler()),
            handledInPlace = ::hasPlatformBackHandler,
            onHandleInPlace = { dispatchPlatformBack() },
            onSwiping = { swipePop = it },
            // Seen between two screens: without it the bare (white) window flashes, worst in dark mode.
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
        ) {
        NavHost(
            navController = nav,
            startDestination = HomeRoute,
            enterTransition = { screenArrives(forward = true) },
            exitTransition = { screenLeaves(forward = true) },
            // While a finger swipes back, the page slides along with the previous one underneath.
            popEnterTransition = {
                if (swipePop) slideInHorizontally(tween(300, easing = LinearEasing)) { -it / 4 } else screenArrives(forward = false)
            },
            popExitTransition = {
                if (swipePop) slideOutHorizontally(tween(300, easing = LinearEasing)) { it } else screenLeaves(forward = false)
            },
        ) {
            composable<HomeRoute> { entry ->
              CompositionLocalProvider(LocalNavAnimation provides this) {
                // Coming back to Home: check for new posts and friend requests (quietly).
                LaunchedEffect(Unit) {
                    if (container.social.account.value is Account.SignedIn) {
                        runCatching { container.social.refreshFeed() }
                        runCatching { container.social.refreshFriends() }
                        runCatching { container.social.refreshNotifications() }
                    }
                }
                HomeScreen(
                    viewModel = viewModel { HomeViewModel(container.repository) },
                    onAddRecipe = { if (entry.isActive()) nav.navigate(EditRoute()) },
                    onOpenRecipe = { id -> if (entry.isActive()) nav.navigate(DetailRoute(id)) },
                    onSettings = { if (entry.isActive()) nav.navigate(SettingsRoute) },
                    feedCount = feedNews,
                    onFeed = { if (entry.isActive()) nav.navigate(FeedRoute) },
                    friendsCount = friends.incoming.size,
                    onFriends = { if (entry.isActive()) nav.navigate(FriendsRoute) },
                    timers = container.timers,
                    onPlan = { if (entry.isActive()) nav.navigate(PlanRoute()) },
                    onOpenDraft = { id -> if (entry.isActive()) nav.navigate(EditRoute(id)) },
                    onShopping = { if (entry.isActive()) nav.navigate(PlanRoute(tab = 1)) },
                    onTryDemo = {
                        appScope.launch {
                            runCatching {
                                // Starter recipes (Seppe's favourites), with their photos.
                                container.backup.import(Res.readBytes("files/starter/recipes.json").decodeToString()) { entry ->
                                    runCatching { storePhotoBytes(Res.readBytes("files/starter/$entry")) }.getOrNull()
                                }
                            }
                        }
                    },
                    onImportLink = { webImport.askLink() },
                )
              }
            }
            composable<PlanRoute> { entry ->
                val route = entry.toRoute<PlanRoute>()
                val day = route.day
                PlanScreen(
                    viewModel = viewModel { PlanViewModel(container.repository, day.takeIf { it != Int.MIN_VALUE }) },
                    shopping = viewModel { ShoppingViewModel(container.repository, container.social) },
                    backup = container.backup,
                    initialTab = route.tab,
                    onBack = { nav.popIfActive(entry) },
                    onOpenRecipe = { id -> if (entry.isActive()) nav.navigate(DetailRoute(id)) },
                    onSpin = { if (entry.isActive()) nav.navigate(WheelRoute) },
                )
            }
            composable<WheelRoute> { entry ->
                WheelScreen(
                    viewModel = viewModel { WheelViewModel(container.repository) },
                    onBack = { nav.popIfActive(entry) },
                    onOpenRecipe = { id -> if (entry.isActive()) nav.navigate(DetailRoute(id)) },
                    onPlanned = { day ->
                        // Show the menu on the calendar; Back then goes Home.
                        nav.navigate(PlanRoute(day)) { popUpTo<HomeRoute> { inclusive = false } }
                    },
                )
            }
            composable<SettingsRoute> { entry ->
                SettingsScreen(
                    viewModel = viewModel { SettingsViewModel(container.repository) },
                    backup = container.backup,
                    onBack = { nav.popIfActive(entry) },
                    onManageTags = { if (entry.isActive()) nav.navigate(TagsRoute) },
                    onFriends = { if (entry.isActive()) nav.navigate(FriendsRoute) },
                    onWelcome = { welcomeAgain = true },
                    push = container.pushNotifications,
                    social = container.social,
                    onReports = { if (entry.isActive()) nav.navigate(ReportsRoute) },
                    onPage = { if (entry.isActive()) nav.navigate(SettingsPageRoute(it.name)) },
                )
            }
            composable<SettingsPageRoute> { entry ->
                SettingsPageScreen(
                    page = SettingsPage.valueOf(entry.toRoute<SettingsPageRoute>().page),
                    viewModel = viewModel { SettingsViewModel(container.repository) },
                    backup = container.backup,
                    onBack = { nav.popIfActive(entry) },
                    onVideo = { if (entry.isActive()) startVideoRecipe(it, "") },
                )
            }
            composable<ReportsRoute> { entry ->
                ReportsScreen(social = container.social, onBack = { nav.popIfActive(entry) })
            }
            composable<FeedRoute> { entry ->
                FeedScreen(
                    viewModel = viewModel { FeedViewModel(container.social, container.backup, container.repository) },
                    onBack = { nav.popIfActive(entry) },
                    onFriends = { if (entry.isActive()) nav.navigate(FriendsRoute) },
                    onOpenPerson = { p -> if (entry.isActive()) nav.navigate(PersonRoute(p.id)) },
                )
            }
            composable<FriendsRoute> { entry ->
                FriendsScreen(
                    viewModel = viewModel { SocialViewModel(container.social, container.photoStorage, container.repository) },
                    backup = container.backup,
                    onBack = { nav.popIfActive(entry) },
                    onProfile = { if (entry.isActive()) nav.navigate(ProfileRoute) },
                    onOpenFriend = { friend -> if (entry.isActive()) nav.navigate(PersonRoute(friend.id)) },
                    onMessage = { friend -> if (entry.isActive()) nav.navigate(ChatRoute(friend.id)) },
                )
            }
            composable<PersonRoute> { entry ->
                val route = entry.toRoute<PersonRoute>()
                PersonScreen(
                    viewModel = viewModel { FeedViewModel(container.social, container.backup, container.repository) },
                    personId = route.personId,
                    onBack = { nav.popIfActive(entry) },
                    onMessage = { friend -> if (entry.isActive()) nav.navigate(ChatRoute(friend.id)) },
                    onOpenPerson = { p -> if (entry.isActive()) nav.navigate(PersonRoute(p.id)) },
                    onEditProfile = { if (entry.isActive()) nav.navigate(ProfileRoute) },
                )
            }
            composable<ChatRoute> { entry ->
                val route = entry.toRoute<ChatRoute>()
                FeedScreen(
                    viewModel = viewModel { FeedViewModel(container.social, container.backup, container.repository) },
                    onBack = { nav.popIfActive(entry) },
                    onFriends = { if (entry.isActive()) nav.navigate(FriendsRoute) },
                    onOpenPerson = { p -> if (entry.isActive()) nav.navigate(PersonRoute(p.id)) },
                    initialChat = route.friendId,
                )
            }
            composable<ProfileRoute> { entry ->
                ProfileScreen(
                    viewModel = viewModel { SocialViewModel(container.social, container.photoStorage, container.repository) },
                    onBack = { nav.popIfActive(entry) },
                )
            }
            composable<TagsRoute> { entry ->
                TagsScreen(
                    viewModel = viewModel { TagsViewModel(container.repository) },
                    onBack = { nav.popIfActive(entry) },
                )
            }
            composable<DetailRoute> { entry ->
                val id = entry.toRoute<DetailRoute>().id
              val textSize by remember { container.repository.observeRecipeTextSize() }.collectAsState(initial = "normal")
              val density = LocalDensity.current
              val factor = when (textSize) { "small" -> 0.9f; "large" -> 1.2f; else -> 1f }
              CompositionLocalProvider(
                  LocalNavAnimation provides this,
                  LocalDensity provides Density(density.density, density.fontScale * factor),
              ) {
                DetailScreen(
                    viewModel = viewModel { DetailViewModel(container.repository, id) },
                    keepScreenOn = keepScreenOn,
                    backup = container.backup,
                    timers = container.timers,
                    social = container.social,
                    onFriends = { if (entry.isActive()) nav.navigate(FriendsRoute) },
                    onBack = { nav.popIfActive(entry) },
                    onEdit = { if (entry.isActive()) nav.navigate(EditRoute(id)) },
                    onEditStep = { step -> if (entry.isActive()) nav.navigate(EditRoute(id, step)) },
                    onOpenShopping = { if (entry.isActive()) nav.navigate(PlanRoute(tab = 1)) },
                )
              }
            }
            composable<ScanRoute> { entry ->
                ScanScreen(
                    viewModel = viewModel { ScanViewModel(container.repository) },
                    onBack = { nav.popIfActive(entry) },
                    onDone = { text, photo ->
                        if (entry.isActive()) {
                            // Back to the New recipe page this was opened from; it fills itself in.
                            EditViewModel.scanned = EditViewModel.Prefill("", "", text, photo)
                            nav.popBackStack()
                        }
                    },
                )
            }
            composable<EditRoute> { entry ->
                val route = entry.toRoute<EditRoute>()
                val id = route.id
                val editor = viewModel { EditViewModel(container.repository, id, route.step) }
                EditScreen(
                    viewModel = editor,
                    onFromLink = {
                        webImport.askLink(
                            from = WebImport.NewRecipePage(
                                onVideo = editor::fillFromVideo,
                                // The recipe is in the cookbook now: an empty page has no use anymore.
                                onImported = { if (!editor.hasChanges) nav.popIfActive(entry) },
                            ),
                        )
                    },
                    onScan = { if (entry.isActive()) nav.navigate(ScanRoute) },
                    onClose = { nav.popIfActive(entry) },
                    onSaved = { savedId ->
                        if (entry.isActive()) {
                            if (id == 0L) {
                                // Home shows where the new recipe landed when you go back.
                                JustSaved.recipeId = savedId
                                // New recipe: show it, with Home underneath.
                                nav.navigate(DetailRoute(savedId)) {
                                    popUpTo<HomeRoute> { inclusive = false }
                                }
                            } else {
                                nav.popBackStack()
                            }
                        }
                    },
                )
            }
        }
        }
        }
        }
        }
        if (reporting) {
            val screen = settled?.destination?.route.orEmpty().substringAfterLast('.').substringBefore('/').substringBefore('?')
            ReportProblemSheet(
                social = container.social,
                photoStorage = container.photoStorage,
                error = reportError,
                screen = screen,
                onDismiss = { reporting = false; reportError = null },
            )
        }
        TimerDoneGlow(container.timers)
        if (firstWelcome || welcomeAgain) {
            WelcomeTour(onDone = {
                welcomeAgain = false
                appScope.launch {
                    // A new cookbook needn't hear what changed in earlier versions.
                    if (firstWelcome) container.repository.setWhatsNewSeen(LATEST_WHATS_NEW)
                    container.repository.setWelcomeSeen()
                }
            })
        } else {
            // After an update: a short "What's new" once.
            val whatsNewFlow = remember { container.repository.observeWhatsNewSeen() }
            val whatsNewSeen by whatsNewFlow.collectAsState(initial = null)
            val seen = whatsNewSeen
            if (seen != null && seen < LATEST_WHATS_NEW) {
                WhatsNewSheet(whatsNewSince(seen)) {
                    appScope.launch { container.repository.setWhatsNewSeen(LATEST_WHATS_NEW) }
                }
            } else if (seen != null && !io.github.stableboy1.cookbook.platform.isWebApp) {
                // Android: a newer build on the website? Offer it (the web app updates itself).
                io.github.stableboy1.cookbook.ui.update.UpdatePrompt(container.repository)
            }
        }
    }
}

/** Ignores taps on a screen that is already leaving (prevents double navigation). */
private fun NavBackStackEntry.isActive(): Boolean =
    lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

private fun NavHostController.popIfActive(entry: NavBackStackEntry) {
    if (entry.isActive()) popBackStack()
}
