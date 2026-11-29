package org.visorlink.app.ui.screens.search

import org.visorlink.app.ui.components.VlTopAppBar
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.R
import org.visorlink.app.ui.components.chat.InteractiveLinkSticker
import org.visorlink.app.ui.components.chat.LinkStickerPose
import org.visorlink.app.ui.components.VlAmbientGlow
import org.visorlink.app.ui.components.VlTextField
import org.visorlink.app.ui.components.search.*
import org.visorlink.app.ui.theme.ThemeViewModel
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    initialQuery: String? = null,
    onNavigateBack: () -> Unit,
    onOpenChat: (chatId: String, otherUid: String) -> Unit,
    onJoinedGroup: (chatId: String) -> Unit,
    viewModel: SearchViewModel = koinViewModel(),
    themeViewModel: ThemeViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val hapticEnabled by themeViewModel.hapticEnabled.collectAsStateWithLifecycle()
    val haptic = rememberHaptic()

    LaunchedEffect(initialQuery) {
        viewModel.initSearch(initialQuery)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            VlTopAppBar(
                title = { Text(stringResource(R.string.search_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    org.visorlink.app.ui.components.VlTopAppBarButton(onClick = {
                        haptic.perform(HapticType.CLICK, hapticEnabled)
                        onNavigateBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                )
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            VlAmbientGlow()

            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(16.dp))

                VlTextField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChange,
                    label = "Search users or channels",
                    leading = { Icon(Icons.Default.Search, null) },
                    trailing = {
                        if (uiState.query.isNotEmpty())
                            IconButton(onClick = { viewModel.onQueryChange("") }) {
                                Icon(Icons.Default.Clear, null)
                            }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        focusManager.clearFocus(); viewModel.search()
                    }),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = { focusManager.clearFocus(); viewModel.search() },
                    enabled = uiState.query.isNotEmpty() && !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = VlTheme.tokens.shapes.button
                ) {
                    if (uiState.isLoading)
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    else {
                        Icon(Icons.Default.Search, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_search))
                    }
                }

                Spacer(Modifier.height(24.dp))

                uiState.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 16.dp))
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    uiState.userResult?.let { userResult ->
                        item {
                            UserResultCard(
                                user = userResult,
                                onChatClick = {
                                    scope.launch {
                                        val chatId = viewModel.openOrCreateChat(userResult)
                                        onOpenChat(chatId, userResult.uid)
                                    }
                                }
                            )
                        }
                    }

                    uiState.chatResult?.let { chatResult ->
                        item {
                            GroupResultCard(
                                result = chatResult,
                                isJoining = uiState.isJoining,
                                onJoinClick = {
                                    scope.launch {
                                        val chatId = viewModel.joinChatByTag(chatResult.tag)
                                        onJoinedGroup(chatId)
                                    }
                                }
                            )
                        }
                    }

                    if (uiState.notFound && uiState.error == null) {
                        item {
                            if (uiState.query.length > 10) {
                                InviteTokenCard(
                                    isJoining = uiState.isJoining,
                                    onJoinClick = {
                                        scope.launch {
                                            val chatId = viewModel.joinByInviteToken(uiState.query)
                                            onJoinedGroup(chatId)
                                        }
                                    }
                                )
                            } else {
                                Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        InteractiveLinkSticker(
                                            pose = LinkStickerPose.CONFUSED,
                                            size = 128.dp,
                                            animate = true,
                                            interactive = true
                                        )
                                        Text(
                                            stringResource(R.string.search_not_found),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else if (!uiState.isLoading && uiState.userResult == null && uiState.chatResult == null && uiState.error == null) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    InteractiveLinkSticker(
                                        pose = LinkStickerPose.PEEK,
                                        size = 120.dp,
                                        animate = true,
                                        interactive = true
                                    )
                                    Text(
                                        stringResource(R.string.link_search_idle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
