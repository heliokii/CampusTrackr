package io.github.heliokii.campustrackr

import io.github.heliokii.campustrackr.data.AuthValidation
import io.github.heliokii.campustrackr.navigation.AppRoute
import io.github.heliokii.campustrackr.navigation.routeFromPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthAndRoutesTest {
    @Test
    fun safeNextAllowsInAppPathsOnly() {
        assertEquals("/report", AuthValidation.safeNext("/report"))
        assertEquals("/item/abc", AuthValidation.safeNext("/item/abc"))
        assertEquals("/browse", AuthValidation.safeNext("https://evil.com"))
        assertEquals("/browse", AuthValidation.safeNext("//evil.com"))
        assertEquals("/browse", AuthValidation.safeNext("/\\evil.com"))
        assertEquals("/browse", AuthValidation.safeNext(null))
    }

    @Test
    fun validateSignUpChecksAllFields() {
        val errs = AuthValidation.validateSignUp(name = " ", email = "bad", password = "short", consent = false)
        assertTrue(errs.containsKey("name"))
        assertTrue(errs.containsKey("email"))
        assertTrue(errs.containsKey("password"))
        assertTrue(errs.containsKey("consent"))

        val ok = AuthValidation.validateSignUp(name = "Ana", email = "ana@g.batstate-u.edu.ph", password = "password1", consent = true)
        assertTrue(ok.isEmpty())
    }

    @Test
    fun validateCodeRequiresSixDigits() {
        assertNull(AuthValidation.validateCode("123456"))
        assertTrue(AuthValidation.validateCode("12345") != null)
        assertTrue(AuthValidation.validateCode("12ab56") != null)
    }

    @Test
    fun routeFromPathMapsKnownRoutesAndQueryParams() {
        assertEquals(AppRoute.Browse(building = "cics", floor = "3"), routeFromPath("/browse?building=cics&floor=3"))
        assertEquals(AppRoute.ItemDetail("sample-01"), routeFromPath("/item/sample-01"))
        assertEquals(AppRoute.ChatThread("claim-9"), routeFromPath("/chat/claim-9"))
        assertEquals(AppRoute.Report(type = "lost", name = "umbrella"), routeFromPath("/report?type=lost&name=umbrella"))
        assertEquals(AppRoute.NotFound, routeFromPath("/unknown/path"))
    }
}
