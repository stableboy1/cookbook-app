package io.github.stableboy1.cookbook.social

import kotlin.io.encoding.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/** The email address inside a sign-in token (a JWT), or null. Only reads it: the server checks the token. */
internal fun emailInToken(token: String): String? = runCatching {
    val payload = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL).decode(token.split('.')[1]).decodeToString()
    (Json.parseToJsonElement(payload).jsonObject["email"] as? JsonPrimitive)?.content
}.getOrNull()
