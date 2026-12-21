package io.github.stableboy1.cookbook.social

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One ingredient as shared (same three parts as in the cookbook). */
@Serializable
data class PostIngredient(
    @SerialName("q") val quantity: String = "",
    @SerialName("u") val unit: String = "",
    @SerialName("n") val name: String = "",
)

/** The recipe inside a post. New fields must get defaults (older app versions read this too). */
@Serializable
data class PostRecipe(
    val ingredients: List<PostIngredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val notes: String = "",
    val tags: List<String> = emptyList(),
    val servings: Int? = null,
    val minutes: Int? = null,
    val vegetarian: Boolean = false,
    val difficulty: Int? = null,
    /** A plain photo post on the Feed (text in the caption), not a recipe. */
    val photoOnly: Boolean = false,
)

@Serializable
internal data class PostRow(
    val id: String,
    val author: String,
    val recipient: String? = null,
    val title: String,
    val recipe: PostRecipe = PostRecipe(),
    @SerialName("photo_path") val photoPath: String? = null,
    val caption: String = "",
    @SerialName("created_at") val createdAt: String,
)

@Serializable
internal data class NewPost(
    val author: String,
    val recipient: String?,
    val title: String,
    val recipe: PostRecipe,
    @SerialName("photo_path") val photoPath: String?,
    val caption: String,
)

/** A post as the Feed shows it. */
data class FeedPost(
    val id: String,
    val author: Profile,
    /** Sent straight to one friend (null = on the Feed). */
    val sentTo: Profile?,
    val title: String,
    val recipe: PostRecipe,
    val photoPath: String?,
    /** A temporary link to the photo (valid about an hour). */
    val photoUrl: String?,
    val caption: String,
    /** Milliseconds since 1970. */
    val createdAt: Long,
    val mine: Boolean,
    val likes: Int = 0,
    val likedByMe: Boolean = false,
    /** Oldest first. */
    val comments: List<Comment> = emptyList(),
)

/** A comment, or an "I made this" reply ([madeIt], usually with a photo). */
data class Comment(
    val id: String,
    val postId: String,
    val author: Profile,
    val body: String,
    val photoPath: String?,
    val photoUrl: String?,
    val madeIt: Boolean,
    val createdAt: Long,
    val mine: Boolean,
    /** Yours, or on your post. */
    val canDelete: Boolean,
    /** The comment this one answers (null for a top-level comment). */
    val parentId: String? = null,
    val hearts: Int = 0,
    val heartedByMe: Boolean = false,
)

/** A message between two friends (shown in Chats), maybe with a photo. */
data class ChatMessage(
    val id: String,
    val from: Profile,
    val to: Profile,
    val body: String,
    val createdAt: Long,
    val mine: Boolean,
    val photoPath: String? = null,
    /** A temporary link to the photo (valid about an hour). */
    val photoUrl: String? = null,
) {
    /** The text to show: none for a photo sent without words. */
    val text: String get() = if (photoPath != null && body == PHOTO_ONLY) "" else body

    companion object {
        /** The text of a photo sent without words (older app versions show this). */
        const val PHOTO_ONLY = "\uD83D\uDCF7"
    }
}

/** A recipe from a friend who shares their cookbook. */
data class FriendRecipe(
    val owner: Profile,
    val localId: Long,
    val title: String,
    val recipe: PostRecipe,
    val photoUrl: String?,
)

/** One of your own recipes, as uploaded while "Friends can see my recipes" is on. */
class RecipeUpload(
    val localId: Long,
    val updatedAt: Long,
    val title: String,
    val recipe: PostRecipe,
    val photo: suspend () -> ByteArray?,
)

@Serializable
internal data class LikeRow(
    @SerialName("post_id") val postId: String,
    @SerialName("user_id") val userId: String,
)

@Serializable
internal data class NewLike(@SerialName("post_id") val postId: String)

@Serializable
internal data class CommentRow(
    val id: String,
    @SerialName("post_id") val postId: String,
    val author: String,
    val body: String = "",
    @SerialName("photo_path") val photoPath: String? = null,
    @SerialName("made_it") val madeIt: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("parent_id") val parentId: String? = null,
)

@Serializable
internal data class NewComment(
    @SerialName("post_id") val postId: String,
    val body: String,
    @SerialName("photo_path") val photoPath: String?,
    @SerialName("made_it") val madeIt: Boolean,
    @SerialName("parent_id") val parentId: String? = null,
)

@Serializable
internal data class CommentLikeRow(
    @SerialName("comment_id") val commentId: String,
    @SerialName("user_id") val userId: String,
)

@Serializable
internal data class NewCommentLike(@SerialName("comment_id") val commentId: String)

@Serializable
internal data class MessageRow(
    val id: String,
    val sender: String,
    val recipient: String,
    val body: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("photo_path") val photoPath: String? = null,
)

@Serializable
internal data class NewMessage(val recipient: String, val body: String)

/** A message with a photo (only sent with a photo, so older servers never see the field otherwise). */
@Serializable
internal data class NewPhotoMessage(val recipient: String, val body: String, @SerialName("photo_path") val photoPath: String)

@Serializable
internal data class SharedRecipeRow(
    val owner: String,
    @SerialName("local_id") val localId: Long,
    val title: String = "",
    val recipe: PostRecipe = PostRecipe(),
    @SerialName("photo_path") val photoPath: String? = null,
    @SerialName("updated_at") val updatedAt: Long = 0,
)

@Serializable
internal data class NotificationRow(
    val id: String,
    val actor: String,
    val kind: String,
    @SerialName("post_id") val postId: String? = null,
    @SerialName("comment_id") val commentId: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("read_at") val readAt: String? = null,
)

/** Something a friend did that concerns you (see the notifications migration for [kind]). */
data class AppNotification(
    val id: String,
    val kind: String,
    val actor: Profile,
    val postId: String?,
    val commentId: String?,
    val createdAt: Long,
    val read: Boolean,
)
