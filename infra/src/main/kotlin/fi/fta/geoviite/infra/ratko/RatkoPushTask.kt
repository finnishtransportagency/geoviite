package fi.fta.geoviite.infra.ratko

import dev.openfeature.sdk.Client
import fi.fta.geoviite.infra.authorization.UserName
import fi.fta.geoviite.infra.common.LayoutBranch
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import withUser

const val RATKO_PUSH_FEATURE_FLAG = "ratko-push-enabled"

@Component
@ConditionalOnProperty(
    name = ["geoviite.ratko.enabled"],
    havingValue = "true",
    matchIfMissing = false,
)
class RatkoPushTask @Autowired constructor(private val ratkoService: RatkoService, private val featureFlags: Client) {
    companion object {
        private val ratkoPushTaskUserName = UserName.of("RATKO_PUSH")
    }

    @Scheduled(cron = "\${geoviite.ratko.tasks.push.cron}")
    fun scheduledRatkoPush() {
        if (featureFlags.getBooleanValue(RATKO_PUSH_FEATURE_FLAG, true)) {
            withUser(ratkoPushTaskUserName) { ratkoService.pushChangesToRatko(LayoutBranch.main) }
        }
    }
}
