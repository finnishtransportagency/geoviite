package fi.fta.geoviite.infra.configuration

import com.github.benmanes.caffeine.cache.stats.CacheStats
import fi.fta.geoviite.infra.error.getCauseChain
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.boot.health.contributor.Health
import org.springframework.boot.health.contributor.HealthIndicator
import org.springframework.cache.CacheManager
import org.springframework.cache.caffeine.CaffeineCache
import org.springframework.cache.support.NoOpCacheManager
import org.springframework.stereotype.Component

@Component
class CacheHealthIndicator(
    private val cacheManager: CacheManager,
    private val manualCacheStatsProviders: List<ManualCacheStatsProvider>,
) : HealthIndicator {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    // Some stats providers are @Transactional DAOs, so this fails when the DB is unreachable.
    // Report DOWN (503) instead of letting the exception become a generic 500.
    @Suppress("TooGenericExceptionCaught")
    override fun health(): Health =
        try {
            cacheHealth()
        } catch (e: Exception) {
            // No stack trace: the load balancer polls this often, and the cause chain names the failure.
            logger.error("Health check failed: ${getCauseChain(e).joinToString(" <- ") { c -> c.toString() }}")
            Health.down().build()
        }

    private fun cacheHealth(): Health {
        if (cacheManager is NoOpCacheManager) {
            return Health.up().withDetail("caching", "disabled").build()
        }

        val details = buildMap {
            cacheManager.cacheNames.forEach { name ->
                val nativeCache = (cacheManager.getCache(name) as? CaffeineCache)?.nativeCache
                put(
                    name,
                    if (nativeCache != null) nativeCache.stats().toDetailMap() else mapOf("stats" to "unavailable"),
                )
            }
            manualCacheStatsProviders
                .flatMap { it.cacheStats().entries }
                .forEach { (name, stats) -> put(name, stats.toDetailMap()) }
        }

        return Health.up().withDetails(details).build()
    }
}

private fun CacheStats.toDetailMap() =
    mapOf("hitRate" to hitRate(), "loadCount" to loadCount(), "evictionCount" to evictionCount())
