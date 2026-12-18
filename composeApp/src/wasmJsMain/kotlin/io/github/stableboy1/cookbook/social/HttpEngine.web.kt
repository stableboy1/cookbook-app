package io.github.stableboy1.cookbook.social

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.js.Js

internal actual fun socialHttpEngine(): HttpClientEngine = Js.create()
