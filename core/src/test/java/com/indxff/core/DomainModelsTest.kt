package com.indxff.core

import com.indxff.core.model.Match
import com.indxff.core.model.MatchPhase
import com.indxff.core.model.Offer
import com.indxff.core.model.RemoteAppConfig
import com.indxff.core.model.UserProfile
import com.indxff.core.nav.AdminRoutes
import com.indxff.core.nav.UserRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainModelsTest {

    @Test
    fun userProfileVirtualBalancePrefersDepositOrBalanceFallback() {
        val u1 = UserProfile(uid = "u1", username = "Ace", deposit = 120.0, balance = 10.0, winning = 40.0)
        assertEquals("Ace", u1.displayName)
        assertEquals(120.0, u1.mainVirtualPoints, 0.001)

        val u2 = UserProfile(uid = "u2", name = "FallbackName", deposit = 0.0, balance = 75.0)
        assertEquals("FallbackName", u2.displayName)
        assertEquals(75.0, u2.mainVirtualPoints, 0.001)
    }

    @Test
    fun matchPhaseAndTeamSizeMapCorrectly() {
        assertEquals(MatchPhase.UPCOMING, Match(status = "Upcoming", type = "Solo").phase)
        assertEquals(MatchPhase.LIVE, Match(status = "Ongoing", type = "Duo").phase)
        assertEquals(MatchPhase.COMPLETED, Match(status = "Completed", type = "Squad").phase)
        assertEquals(MatchPhase.CANCELLED, Match(status = "Cancelled").phase)
        assertEquals(1, Match(type = "Solo").teamSize)
        assertEquals(2, Match(type = "Duo").teamSize)
        assertEquals(4, Match(type = "Squad").teamSize)
    }

    @Test
    fun offerLiveAndClaimKeyCheckExpirationAndRevision() {
        val now = 1_700_000_000_000L
        val activeOffer = Offer(id = "o1", active = true, link = "https://example.com", expiresAt = now + 60_000L, rev = "v2")
        val expiredOffer = Offer(id = "o2", active = true, link = "https://example.com", expiresAt = now - 1000L)

        assertTrue(activeOffer.isLive(now))
        assertEquals("o1_v2", activeOffer.claimKey)
        assertFalse(expiredOffer.isLive(now))
    }

    @Test
    fun remoteConfigAndRoutesDefaultsAreValid() {
        val rc = RemoteAppConfig()
        assertTrue(rc.features.dailyTasksEnabled)
        assertTrue(rc.homeSectionOrder.contains("matches"))
        assertTrue(UserRoutes.DAILY_TASKS.startsWith("user/"))
        assertTrue(AdminRoutes.DAILY_TASKS_MANAGER.startsWith("admin/"))
    }
}
