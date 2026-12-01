package com.aistudy.aistudy.ask

import org.junit.Assert.assertEquals
import org.junit.Test

class AiUnavailableExceptionTest {
    @Test
    fun creditAndRateLimitMapToQuota() {
        assertEquals(AiUnavailableException.Kind.QUOTA, AiUnavailableException.kindForHttp(402))
        assertEquals(AiUnavailableException.Kind.QUOTA, AiUnavailableException.kindForHttp(429))
    }

    @Test
    fun rejectedKeyMapsToKey() {
        assertEquals(AiUnavailableException.Kind.KEY, AiUnavailableException.kindForHttp(400))
        assertEquals(AiUnavailableException.Kind.KEY, AiUnavailableException.kindForHttp(403))
    }

    @Test
    fun serverErrorsMapToService() {
        assertEquals(AiUnavailableException.Kind.SERVICE, AiUnavailableException.kindForHttp(500))
        assertEquals(AiUnavailableException.Kind.SERVICE, AiUnavailableException.kindForHttp(503))
    }
}
