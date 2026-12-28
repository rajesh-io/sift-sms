package com.sift.sms.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import com.sift.sms.R
import com.sift.sms.ui.screens.categories.CategoriesScreen
import com.sift.sms.ui.screens.categories.CategoryInboxScreen
import com.sift.sms.ui.screens.collections.ArchivedScreen
import com.sift.sms.ui.screens.collections.BlockedSendersScreen
import com.sift.sms.ui.screens.collections.SpamScreen
import com.sift.sms.ui.screens.collections.StarredMessagesScreen
import com.sift.sms.ui.screens.collections.TrashScreen
import com.sift.sms.ui.screens.travel.TravelRemindersScreen
import com.sift.sms.ui.screens.conversation.ContactDetailsScreen
import com.sift.sms.ui.screens.conversation.ConversationScreen
import com.sift.sms.ui.screens.conversation.NewMessageScreen
import com.sift.sms.ui.screens.inbox.InboxScreen
import com.sift.sms.ui.screens.search.SearchScreen
import com.sift.sms.ui.screens.settings.AppIconScreen
import com.sift.sms.ui.screens.settings.SettingsScreen
import com.sift.sms.ui.theme.SiftTheme

sealed class SiftRoute(val route: String) {
    data object Inbox : SiftRoute("inbox")
    data object Categories : SiftRoute("categories")
    data object Search : SiftRoute("search")
    data object Settings : SiftRoute("settings")
    data object CategoryInbox : SiftRoute("category/{categoryId}") {
        fun create(categoryId: String) = "category/$categoryId"
    }
    data object Conversation : SiftRoute("conversation/{threadId}") {
        fun create(threadId: Long) = "conversation/$threadId"
    }
    data object NewMessage : SiftRoute("new_message?recipient={recipient}") {
        fun create(recipient: String = "") = "new_message?recipient=${android.net.Uri.encode(recipient)}"
    }
    data object ContactDetails : SiftRoute("details/{threadId}") {
        fun create(threadId: Long) = "details/$threadId"
    }
    data object Starred : SiftRoute("starred")
    data object Travel : SiftRoute("travel")
    data object Archived : SiftRoute("archived")
    data object Trash : SiftRoute("trash")
    data object Spam : SiftRoute("spam")
    data object Blocked : SiftRoute("blocked")
    data object AppIcon : SiftRoute("app_icon")
}

private data class BottomTab(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomTabs = listOf(
    BottomTab(SiftRoute.Inbox.route, R.string.nav_inbox, Icons.Rounded.Inbox, Icons.Outlined.Inbox),
    BottomTab(SiftRoute.Categories.route, R.string.nav_categories, Icons.Rounded.Category, Icons.Outlined.Category),
    BottomTab(SiftRoute.Search.route, R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search),
    BottomTab(SiftRoute.Settings.route, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@Composable
fun SiftNavHost(
    initialThreadId: Long? = null,
    initialRecipient: String? = null,
    onRequestDefaultSms: () -> Unit,
    onConsumeDeepLink: () -> Unit = {}
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    LaunchedEffect(initialThreadId, initialRecipient) {
        if (initialThreadId != null && initialThreadId > 0L) {
            navController.navigate(SiftRoute.Conversation.create(initialThreadId)) {
                launchSingleTop = true
            }
            onConsumeDeepLink()
        } else if (!initialRecipient.isNullOrBlank()) {
            navController.navigate(SiftRoute.NewMessage.create(initialRecipient)) {
                launchSingleTop = true
            }
            onConsumeDeepLink()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        ),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                Box {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val tabLabel = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = SiftTheme.colors.mutedText,
                                    unselectedTextColor = SiftTheme.colors.mutedText,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = SiftTheme.colors.hairline)
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = SiftRoute.Inbox.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { fadeIn(tween(180)) },
            exitTransition = { fadeOut(tween(160)) }
        ) {
            composable(SiftRoute.Inbox.route) {
                InboxScreen(
                    onOpenConversation = { id -> navController.navigate(SiftRoute.Conversation.create(id)) },
                    onNewMessage = { navController.navigate(SiftRoute.NewMessage.create()) },
                    onOpenArchived = { navController.navigate(SiftRoute.Archived.route) },
                    onOpenStarred = { navController.navigate(SiftRoute.Starred.route) },
                    onOpenTrash = { navController.navigate(SiftRoute.Trash.route) },
                    onOpenSpam = { navController.navigate(SiftRoute.Spam.route) },
                    onRequestDefaultSms = onRequestDefaultSms,
                    snackbarHostState = snackbarHostState
                )
            }

            composable(SiftRoute.Categories.route) {
                CategoriesScreen(
                    onOpenCategory = { cat -> navController.navigate(SiftRoute.CategoryInbox.create(cat.id)) },
                    onOpenTravel = { navController.navigate(SiftRoute.Travel.route) },
                    onOpenStarred = { navController.navigate(SiftRoute.Starred.route) },
                    onOpenArchived = { navController.navigate(SiftRoute.Archived.route) },
                    onOpenTrash = { navController.navigate(SiftRoute.Trash.route) },
                    onOpenSpam = { navController.navigate(SiftRoute.Spam.route) }
                )
            }

            composable(SiftRoute.Search.route) {
                SearchScreen(
                    onOpenConversation = { id -> navController.navigate(SiftRoute.Conversation.create(id)) }
                )
            }

            composable(SiftRoute.Settings.route) {
                SettingsScreen(
                    onOpenBlockedSenders = { navController.navigate(SiftRoute.Blocked.route) },
                    onOpenAppIcon = { navController.navigate(SiftRoute.AppIcon.route) },
                    onRequestDefaultSms = onRequestDefaultSms,
                    snackbarHostState = snackbarHostState
                )
            }

            composable(
                route = SiftRoute.CategoryInbox.route,
                arguments = listOf(navArgument("categoryId") { type = NavType.StringType }),
                enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(220)) },
                popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(200)) }
            ) {
                CategoryInboxScreen(
                    onBack = { navController.popBackStack() },
                    onOpenConversation = { id -> navController.navigate(SiftRoute.Conversation.create(id)) }
                )
            }

            composable(
                route = SiftRoute.Conversation.route,
                arguments = listOf(navArgument("threadId") { type = NavType.LongType }),
                enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(220)) },
                popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(200)) }
            ) {
                ConversationScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDetails = { id -> navController.navigate(SiftRoute.ContactDetails.create(id)) },
                    snackbarHostState = snackbarHostState
                )
            }

            composable(
                route = SiftRoute.NewMessage.route,
                arguments = listOf(navArgument("recipient") { type = NavType.StringType; defaultValue = "" }),
                enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, tween(220)) },
                popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, tween(200)) }
            ) { entry ->
                val recipient = entry.arguments?.getString("recipient").orEmpty()
                NewMessageScreen(
                    initialRecipient = recipient,
                    onBack = { navController.popBackStack() },
                    onThreadCreated = { threadId ->
                        navController.navigate(SiftRoute.Conversation.create(threadId)) {
                            popUpTo(SiftRoute.Inbox.route)
                        }
                    },
                    snackbarHostState = snackbarHostState
                )
            }

            composable(
                route = SiftRoute.ContactDetails.route,
                arguments = listOf(navArgument("threadId") { type = NavType.LongType })
            ) {
                ContactDetailsScreen(
                    onBack = { navController.popBackStack() },
                    onDeleted = {
                        navController.popBackStack(SiftRoute.Inbox.route, inclusive = false)
                    }
                )
            }

            composable(SiftRoute.Starred.route) {
                StarredMessagesScreen(
                    onBack = { navController.popBackStack() },
                    onOpenConversation = { id -> navController.navigate(SiftRoute.Conversation.create(id)) }
                )
            }

            composable(SiftRoute.Travel.route) {
                TravelRemindersScreen(
                    onBack = { navController.popBackStack() },
                    onOpenConversation = { id -> navController.navigate(SiftRoute.Conversation.create(id)) }
                )
            }

            composable(SiftRoute.Archived.route) {
                ArchivedScreen(
                    onBack = { navController.popBackStack() },
                    onOpenConversation = { id -> navController.navigate(SiftRoute.Conversation.create(id)) }
                )
            }

            composable(SiftRoute.Trash.route) {
                TrashScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(SiftRoute.Spam.route) {
                SpamScreen(
                    onBack = { navController.popBackStack() },
                    onOpenConversation = { id -> navController.navigate(SiftRoute.Conversation.create(id)) }
                )
            }

            composable(SiftRoute.Blocked.route) {
                BlockedSendersScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = SiftRoute.AppIcon.route,
                enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(220)) },
                popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(200)) }
            ) {
                AppIconScreen(
                    onBack = { navController.popBackStack() },
                    snackbarHostState = snackbarHostState
                )
            }
        }
    }
}
