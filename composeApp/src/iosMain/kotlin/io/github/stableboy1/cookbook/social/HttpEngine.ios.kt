package io.github.stableboy1.cookbook.social

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin

internal actual fun socialHttpEngine(): HttpClientEngine = Darwin.create()
