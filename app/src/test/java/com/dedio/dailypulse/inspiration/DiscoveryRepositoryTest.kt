package com.dedio.dailypulse.inspiration

import com.dedio.dailypulse.network.NetworkFailureKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class DiscoveryRepositoryTest {

    @Test
    fun networkFailures_areMappedToHonestDiscoveryStates() {
        assertEquals(
            NetworkFailureKind.OFFLINE,
            NetworkFailureKind.fromException(UnknownHostException()),
        )
        assertEquals(
            NetworkFailureKind.OFFLINE,
            NetworkFailureKind.fromException(ConnectException()),
        )
        assertEquals(
            NetworkFailureKind.TIMEOUT,
            NetworkFailureKind.fromException(SocketTimeoutException()),
        )
        assertEquals(
            NetworkFailureKind.SERVICE_UNAVAILABLE,
            NetworkFailureKind.fromException(IllegalStateException()),
        )
    }

    @Test
    fun discoveryFailureKinds_mapToDistinctUiStates() {
        assertEquals(
            DiscoveryResult.Offline,
            DiscoveryResult.fromNetworkFailure(NetworkFailureKind.OFFLINE),
        )
        assertEquals(
            DiscoveryResult.Timeout,
            DiscoveryResult.fromNetworkFailure(NetworkFailureKind.TIMEOUT),
        )
        assertEquals(
            DiscoveryResult.ServiceUnavailable,
            DiscoveryResult.fromNetworkFailure(NetworkFailureKind.SERVICE_UNAVAILABLE),
        )
    }
}
