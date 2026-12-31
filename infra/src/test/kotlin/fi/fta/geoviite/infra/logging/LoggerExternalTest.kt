package fi.fta.geoviite.infra.logging

import java.time.Duration
import java.time.Instant
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.slf4j.Logger
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse

class LoggerExternalTest {

    private val request = MockHttpServletRequest("GET", "/actuator/health")
    private val response = MockHttpServletResponse()

    private fun infoEnabledLogger(): Logger =
        mock(Logger::class.java).also { log -> `when`(log.isInfoEnabled).thenReturn(true) }

    @Test
    fun `apiResponse logs at info when logInfo is true`() {
        val log = infoEnabledLogger()
        log.apiResponse(request, response, "1.2.3.4", Instant.now(), Duration.ofSeconds(5), logInfo = true)
        verify(log).info(anyString())
    }

    @Test
    fun `apiResponse skips info when logInfo is false`() {
        val log = infoEnabledLogger()
        log.apiResponse(request, response, "1.2.3.4", Instant.now(), Duration.ofSeconds(5), logInfo = false)
        verify(log, never()).info(anyString())
        verify(log, never()).warn(anyString())
    }

    @Test
    fun `apiResponse warns about slow response even when logInfo is false`() {
        val log = infoEnabledLogger()
        log.apiResponse(
            request,
            response,
            "1.2.3.4",
            Instant.now().minusSeconds(10),
            Duration.ofSeconds(5),
            logInfo = false,
        )
        verify(log).warn(anyString())
    }
}
