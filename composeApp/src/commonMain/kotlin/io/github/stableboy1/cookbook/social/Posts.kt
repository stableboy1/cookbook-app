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
)
