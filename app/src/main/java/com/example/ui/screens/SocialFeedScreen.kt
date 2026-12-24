package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.UiState
import com.example.data.model.MediaAsset
import com.example.data.model.PostComment
import com.example.data.model.PostLike
import com.example.data.model.SavedPost
import com.example.data.model.SocialPost
import com.example.data.model.UserProfile
import com.example.ui.components.SyncedMediaImage
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraConfirmDialog
import com.example.ui.components.VyoraEmptyState
import com.example.ui.components.VyoraErrorState
import com.example.ui.components.VyoraFilterPanel
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraIconButton
import com.example.ui.components.VyoraLoadingState
import com.example.ui.components.VyoraPrimaryButton
import androidx.compose.ui.layout.ContentScale
import com.example.ui.theme.AmberFlare
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.VipGold
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Locale

private enum class FeedTab(val label: String) {
    ALL("All Posts"),
    SAVED("Saved"),
    MINE("My Posts")
}

private val POST_TYPES = listOf(
    "TEXT" to "Text",
    "IMAGE" to "Image",
    "WORLD_SHARE" to "World",
    "MISSION_ACHIEVEMENT" to "Mission",
    "AVATAR_ACTIVITY" to "Avatar",
    "CREATOR_SHARE" to "Creator"
)

private val POST_VISIBILITIES = listOf(
    "PUBLIC" to "Public",
    "FRIENDS_ONLY" to "Friends",
    "PRIVATE" to "Private"
)

@Composable
fun SocialFeedScreen(
    currentUserId: String,
    profile: UserProfile?,
    publicPostsState: UiState<List<SocialPost>>,
    myPostsState: UiState<List<SocialPost>>,
    myLikesState: UiState<List<PostLike>>,
    mySavedState: UiState<List<SavedPost>>,
    isBusy: Boolean,
    observeComments: (postId: String) -> Flow<List<PostComment>>,
    fetchMediaAsset: suspend (String) -> MediaAsset? = { null },
    onUploadImage: (Uri, (String) -> Unit) -> Unit = { _, onDone -> onDone("") },
    onCreatePost: (
        authorName: String,
        authorHandle: String,
        authorArchetype: String,
        postType: String,
        content: String,
        referenceTitle: String,
        visibility: String,
        mediaAssetId: String,
        onDone: () -> Unit
    ) -> Unit,
    onEditPost: (postId: String, content: String, visibility: String, onDone: () -> Unit) -> Unit,
    onDeletePost: (postId: String) -> Unit,
    onToggleLike: (SocialPost, String) -> Unit,
    onAddComment: (SocialPost, String, String, String, String, () -> Unit) -> Unit,
    onSharePost: (postId: String) -> Unit,
    onToggleSave: (postId: String) -> Unit,
    onReportPost: (postId: String, reason: String) -> Unit,
    onSubmitAppeal: (reason: String, onDone: () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableStateOf(FeedTab.ALL) }
    var typeFilter by remember { mutableStateOf("ALL") }

    // Composer state
    var composerText by remember { mutableStateOf("") }
    var composerType by remember { mutableStateOf("TEXT") }
    var composerVis by remember { mutableStateOf("PUBLIC") }
    var composerRefTitle by remember { mutableStateOf("") }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }

    // Modals
    var commentTarget by remember { mutableStateOf<SocialPost?>(null) }
    var editTarget by remember { mutableStateOf<SocialPost?>(null) }
    var deleteTarget by remember { mutableStateOf<SocialPost?>(null) }
    var reportTarget by remember { mutableStateOf<SocialPost?>(null) }
    var showAppealDialog by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedImageUri = uri
            if (composerType == "TEXT") composerType = "IMAGE"
        }
    }

    val authorName = profile?.displayName?.ifBlank { profile.handle } ?: "Explorer"
    val authorHandle = profile?.handle?.ifBlank { "explorer" } ?: "explorer"
    val authorArchetype = profile?.archetype?.ifBlank { "Explorer" } ?: "Explorer"

    val likedIds = (myLikesState as? UiState.Success)?.data?.map { it.postId }?.toSet().orEmpty()
    val savedIds = (mySavedState as? UiState.Success)?.data?.map { it.postId }?.toSet().orEmpty()
    val publicPosts = (publicPostsState as? UiState.Success)?.data.orEmpty()
    val myPosts = (myPostsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("social_feed_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("Social Feed", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            "Live posts, likes, replies & world shares",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                VyoraIconButton(
                    icon = Icons.Rounded.Gavel,
                    contentDescription = "Submit moderation appeal",
                    tint = VipGold,
                    onClick = { showAppealDialog = true },
                    modifier = Modifier.testTag("social_appeal_button")
                )
            }
        }

        // Create Post Composer
        item {
            VyoraGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = ElectricViolet.copy(alpha = 0.55f)
            ) {
                Text("Share with the Universe", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    POST_TYPES.forEach { (key, label) ->
                        FilterChip(
                            selected = composerType == key,
                            onClick = { composerType = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricViolet.copy(alpha = 0.34f),
                                selectedLabelColor = CyanHighlight
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = composerText,
                    onValueChange = { composerText = it.take(2000) },
                    placeholder = { Text("Share an update, discovery, or achievement...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_content_input"),
                    colors = vyoraTextFieldColors()
                )

                if (composerType in listOf("WORLD_SHARE", "MISSION_ACHIEVEMENT", "CREATOR_SHARE", "AVATAR_ACTIVITY")) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = composerRefTitle,
                        onValueChange = { composerRefTitle = it.take(120) },
                        label = { Text("Tagged world / mission / item title (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                }

                if (pickedImageUri != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CyanHighlight.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Photo ready to sync (${pickedImageUri?.lastPathSegment ?: "image"})",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanHighlight,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { pickedImageUri = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove image", tint = CyanHighlight)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("post_pick_image_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = "Attach image preview", tint = CyanHighlight)
                        }
                        POST_VISIBILITIES.forEach { (key, label) ->
                            FilterChip(
                                selected = composerVis == key,
                                onClick = { composerVis = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricBlue.copy(alpha = 0.34f),
                                    selectedLabelColor = CyanHighlight
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                VyoraPrimaryButton(
                    text = if (isBusy) "Publishing..." else "Publish Post",
                    enabled = !isBusy && composerText.trim().isNotEmpty(),
                    onClick = {
                        val content = composerText.trim()
                        val refTitle = composerRefTitle.trim()
                        val type = composerType
                        val vis = composerVis
                        val imgUri = pickedImageUri
                        val clearComposer = {
                            composerText = ""
                            composerRefTitle = ""
                            pickedImageUri = null
                            composerType = "TEXT"
                        }
                        if (imgUri != null) {
                            onUploadImage(imgUri) { assetId ->
                                onCreatePost(
                                    authorName,
                                    authorHandle,
                                    authorArchetype,
                                    if (type == "TEXT") "IMAGE" else type,
                                    content,
                                    refTitle,
                                    vis,
                                    assetId,
                                    clearComposer
                                )
                            }
                        } else {
                            onCreatePost(
                                authorName,
                                authorHandle,
                                authorArchetype,
                                type,
                                content,
                                refTitle,
                                vis,
                                "",
                                clearComposer
                            )
                        }
                    },
                    modifier = Modifier.testTag("publish_post_button")
                )
            }
        }

        // Feed Tabs
        item {
            VyoraFilterPanel(
                options = FeedTab.entries,
                selected = selectedTab,
                labelOf = { it.label },
                onSelect = { selectedTab = it }
            )
        }

        if (selectedTab == FeedTab.ALL) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = typeFilter == "ALL",
                        onClick = { typeFilter = "ALL" },
                        label = { Text("All Types") }
                    )
                    POST_TYPES.forEach { (key, label) ->
                        FilterChip(
                            selected = typeFilter == key,
                            onClick = { typeFilter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        val activeState = when (selectedTab) {
            FeedTab.ALL -> publicPostsState
            FeedTab.MINE -> myPostsState
            FeedTab.SAVED -> publicPostsState
        }

        when (activeState) {
            is UiState.Loading -> item { VyoraLoadingState("Syncing feed...") }
            is UiState.Error -> item { VyoraErrorState(activeState.message) }
            is UiState.Success -> {
                val baseList = when (selectedTab) {
                    FeedTab.ALL -> publicPosts.filter { typeFilter == "ALL" || it.postType == typeFilter }
                    FeedTab.MINE -> myPosts
                    FeedTab.SAVED -> (publicPosts + myPosts).distinctBy { it.id }.filter { it.id in savedIds }
                }

                if (baseList.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = when (selectedTab) {
                                FeedTab.ALL -> "No Posts Yet"
                                FeedTab.SAVED -> "No Saved Posts"
                                FeedTab.MINE -> "You Haven't Posted Yet"
                            },
                            subtitle = "Share your first update with the VYORA community.",
                            icon = Icons.Rounded.Public
                        )
                    }
                } else {
                    items(baseList, key = { it.id }) { post ->
                        SocialPostCard(
                            post = post,
                            isMine = post.authorId == currentUserId,
                            isLiked = post.id in likedIds,
                            isSaved = post.id in savedIds,
                            fetchMediaAsset = fetchMediaAsset,
                            onLike = { onToggleLike(post, authorName) },
                            onComment = { commentTarget = post },
                            onShare = { onSharePost(post.id) },
                            onSave = { onToggleSave(post.id) },
                            onEdit = { editTarget = post },
                            onDelete = { deleteTarget = post },
                            onReport = { reportTarget = post }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    // Comments & Replies Dialog
    commentTarget?.let { post ->
        CommentsDialog(
            post = post,
            observeComments = observeComments,
            isBusy = isBusy,
            onDismiss = { commentTarget = null },
            onSend = { body, parentId, onDone ->
                onAddComment(post, authorName, authorHandle, body, parentId, onDone)
            }
        )
    }

    // Edit Own Post Dialog
    editTarget?.let { post ->
        var updatedText by remember(post.id) { mutableStateOf(post.content) }
        var updatedVis by remember(post.id) { mutableStateOf(post.visibility) }
        AlertDialog(
            onDismissRequest = { editTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Edit Post") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = updatedText,
                        onValueChange = { updatedText = it.take(2000) },
                        label = { Text("Content") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        POST_VISIBILITIES.forEach { (key, label) ->
                            FilterChip(
                                selected = updatedVis == key,
                                onClick = { updatedVis = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = updatedText.trim().isNotEmpty() && !isBusy,
                    onClick = {
                        onEditPost(post.id, updatedText.trim(), updatedVis) {
                            editTarget = null
                        }
                    }
                ) { Text("Save", color = CyanHighlight) }
            },
            dismissButton = {
                TextButton(onClick = { editTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Delete Own Post Confirmation
    deleteTarget?.let { post ->
        VyoraConfirmDialog(
            title = "Delete Post?",
            message = "This permanently removes your post from the feed.",
            confirmLabel = "Delete",
            onConfirm = {
                onDeletePost(post.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    // Report Post Dialog
    reportTarget?.let { post ->
        var reason by remember(post.id) { mutableStateOf("Spam or inappropriate content") }
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Report Post") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Report @${post.authorHandle}'s post to VYORA moderators.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it.take(120) },
                        label = { Text("Reason") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = reason.trim().length >= 3,
                    onClick = {
                        onReportPost(post.id, reason.trim())
                        reportTarget = null
                    }
                ) { Text("Submit Report", color = AmberFlare) }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Appeal Dialog
    if (showAppealDialog) {
        var appealReason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAppealDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Submit Safety Appeal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "If a post or account action was applied in error, explain briefly so moderators can review it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = appealReason,
                        onValueChange = { appealReason = it.take(1000) },
                        label = { Text("Appeal explanation") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = appealReason.trim().length >= 4 && !isBusy,
                    onClick = {
                        onSubmitAppeal(appealReason.trim()) {
                            showAppealDialog = false
                        }
                    }
                ) { Text("Submit Appeal", color = CyanHighlight) }
            },
            dismissButton = {
                TextButton(onClick = { showAppealDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SocialPostCard(
    post: SocialPost,
    isMine: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    fetchMediaAsset: suspend (String) -> MediaAsset?,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit
) {
    val typeAccent = when (post.postType) {
        "WORLD_SHARE" -> ElectricBlue
        "MISSION_ACHIEVEMENT" -> VipGold
        "CREATOR_SHARE" -> ElectricViolet
        "AVATAR_ACTIVITY" -> CyanHighlight
        "IMAGE" -> EmeraldPulse
        else -> CyanHighlight
    }

    VyoraGlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (post.status == "HIDDEN") AmberFlare.copy(alpha = 0.6f) else ElectricViolet.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(typeAccent.copy(alpha = 0.2f))
                        .border(1.dp, typeAccent.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        post.authorName.take(1).uppercase().ifEmpty { "V" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = typeAccent
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(post.authorName.ifBlank { "Explorer" }, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "@${post.authorHandle} • ${formatSocialTime(post.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                VyoraBadge(label = post.postType.replace("_", " "), color = typeAccent)
                if (post.status == "HIDDEN") {
                    VyoraBadge(label = "HIDDEN", color = AmberFlare)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = post.content,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        if (post.mediaAssetId.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            SyncedMediaImage(
                assetId = post.mediaAssetId,
                fetchAsset = fetchMediaAsset,
                contentDescription = "Post image by ${post.authorName}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        }

        if (post.referenceTitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            VyoraBadge(label = "Tag: ${post.referenceTitle}", color = ElectricBlue)
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onLike, modifier = Modifier.testTag("like_post_${post.id}")) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) Color(0xFFFF5C8A) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("${post.likeCount}", style = MaterialTheme.typography.labelSmall)

                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onComment, modifier = Modifier.testTag("comment_post_${post.id}")) {
                    Icon(
                        Icons.Rounded.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = CyanHighlight
                    )
                }
                Text("${post.commentCount}", style = MaterialTheme.typography.labelSmall)

                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onShare) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = "Share post",
                        tint = ElectricBlue
                    )
                }
                Text("${post.shareCount}", style = MaterialTheme.typography.labelSmall)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onSave) {
                    Icon(
                        if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isSaved) "Remove bookmark" else "Save post",
                        tint = if (isSaved) VipGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isMine) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit post", tint = CyanHighlight)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete post", tint = MaterialTheme.colorScheme.error)
                    }
                } else {
                    IconButton(onClick = onReport) {
                        Icon(Icons.Rounded.Flag, contentDescription = "Report post", tint = AmberFlare)
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentsDialog(
    post: SocialPost,
    observeComments: (String) -> Flow<List<PostComment>>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSend: (body: String, parentCommentId: String, onDone: () -> Unit) -> Unit
) {
    val comments by remember(post.id) {
        observeComments(post.id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var draft by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<PostComment?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Comments (${comments.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (comments.isEmpty()) {
                    Text(
                        "No comments yet. Start the discussion!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(comments, key = { it.id }) { c ->
                            val isReply = c.parentCommentId.isNotBlank()
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = if (isReply) 20.dp else 0.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${c.authorName} (@${c.authorHandle})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CyanHighlight
                                        )
                                        Text(c.body, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (!isReply) {
                                        IconButton(onClick = { replyTo = c }) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Reply,
                                                contentDescription = "Reply to comment",
                                                tint = ElectricViolet
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (replyTo != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Replying to @${replyTo?.authorHandle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricViolet
                        )
                        TextButton(onClick = { replyTo = null }) { Text("Clear") }
                    }
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(1000) },
                    label = { Text(if (replyTo != null) "Write a reply..." else "Write a comment...") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = vyoraTextFieldColors()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = draft.trim().isNotEmpty() && !isBusy,
                onClick = {
                    onSend(draft.trim(), replyTo?.id.orEmpty()) {
                        draft = ""
                        replyTo = null
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = CyanHighlight)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Send", color = CyanHighlight)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

internal fun formatSocialTime(ts: Timestamp?): String {
    if (ts == null) return "Just now"
    val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    return fmt.format(ts.toDate())
}
