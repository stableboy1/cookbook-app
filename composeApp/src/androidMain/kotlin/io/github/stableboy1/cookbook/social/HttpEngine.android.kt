package io.github.stableboy1.cookbook.social

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp

internal actual fun socialHttpEngine(): HttpClientEngine = OkHttp.create()
