package io.github.stableboy1.cookbook.social

import io.ktor.client.engine.HttpClientEngine

/** The platform's HTTP engine, set explicitly (the automatic lookup doesn't survive R8 shrinking). */
internal expect fun socialHttpEngine(): HttpClientEngine
