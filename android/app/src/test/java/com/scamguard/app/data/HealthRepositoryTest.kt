package com.scamguard.app.data

import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response

class HealthRepositoryTest {
    private fun repository(reply: () -> Response<HealthResponse>) = HealthRepository(object : HealthApi {
        override suspend fun health() = reply()
    })

    @Test fun recognizesHealthyService() = runBlocking {
        val actual = repository { Response.success(HealthResponse("scamguard", "ok")) }.check()
        assertEquals(ServiceStatus.Connected, actual)
    }

    @Test fun rejectsUnrelatedService() = runBlocking {
        val actual = repository { Response.success(HealthResponse("other", "ok")) }.check()
        assertEquals(ServiceStatus.Unavailable, actual)
    }

    @Test fun handlesMissingEndpoint() = runBlocking {
        assertEquals(ServiceStatus.Unconfigured, HealthRepository(null).check())
    }

    @Test fun handlesConnectionFailure() = runBlocking {
        val actual = repository { throw IOException("offline") }.check()
        assertEquals(ServiceStatus.Unavailable, actual)
    }
}
