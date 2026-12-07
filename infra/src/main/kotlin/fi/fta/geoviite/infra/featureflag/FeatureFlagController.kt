package fi.fta.geoviite.infra.featureflag

import fi.fta.geoviite.infra.aspects.GeoviiteController
import fi.fta.geoviite.infra.authorization.AUTH_BASIC
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping

@GeoviiteController("/feature-flags")
class FeatureFlagController(private val provider: GeoviiteFeatureFlagProvider) {
    @PreAuthorize(AUTH_BASIC) @GetMapping fun getFeatureFlags(): Map<String, Boolean> = provider.uiFlags()
}
