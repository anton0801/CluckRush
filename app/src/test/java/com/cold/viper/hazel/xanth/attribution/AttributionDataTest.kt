package com.cold.viper.hazel.xanth.attribution

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttributionDataTest {
    @Test
    fun fullNamingFillsSub1ToSub7() {
        assertEquals(
            mapOf(
                "sub1" to "xm", "sub2" to "alex", "sub3" to "de", "sub4" to "cr12",
                "sub5" to "v3", "sub6" to "fb1", "sub7" to "test",
            ),
            AttributionData.parseSubs("xm_alex_de_cr12_v3_fb1_test"),
        )
    }

    @Test
    fun namingCanCarrySub8() {
        assertEquals("g", AttributionData.parseSubs("xm_a_b_c_d_e_f_g")["sub8"])
    }

    @Test
    fun emptyAndMissingPartsAreLeftOut() {
        assertEquals(
            mapOf("sub1" to "xm", "sub2" to "alex", "sub4" to "cr12"),
            AttributionData.parseSubs("xm_alex__cr12"),
        )
    }

    @Test
    fun partsPastSub8AreDropped() {
        assertEquals("g", AttributionData.parseSubs("xm_a_b_c_d_e_f_g_h")["sub8"])
        assertEquals(8, AttributionData.parseSubs("xm_a_b_c_d_e_f_g_h").size)
    }

    @Test
    fun theBarePrefixGivesOnlySub1() {
        assertEquals(mapOf("sub1" to "xm"), AttributionData.parseSubs("xm"))
    }

    @Test
    fun otherFormatsGiveNoSubs() {
        assertTrue(AttributionData.parseSubs("summer_sale_de").isEmpty())
        assertTrue(AttributionData.parseSubs(null).isEmpty())
    }

    @Test
    fun prefixIgnoresCase() {
        assertEquals("alex", AttributionData.parseSubs("XM_alex")["sub2"])
    }

    @Test
    fun conversionDataGivesNamingSubsAndTrackerParams() {
        val data = AttributionData.from(
            raw = mapOf(
                "af_status" to "Non-organic",
                "media_source" to "Facebook Ads",
                "campaign" to "xm_alex_de",
                "campaign_id" to "123",
                "af_siteid" to "None",
            ),
            error = null,
            appsFlyerId = "af-1",
            googleAdId = null,
            bundle = "com.example",
        )
        assertEquals("xm_alex_de", data.naming)
        assertEquals("alex", data.sub2)
        assertEquals("123", data.campaignId)
        assertNull(data.siteId)
        assertEquals(
            "https://policyapp.art/alex?sub1=&sub3=de&sub4=&sub5=&sub6=&sub7=&sub8=" +
                "&external_id=af-1&google_adid=&bundle=com.example",
            data.trackerUrl(),
        )
    }

    @Test
    fun trackerUrlCarriesEverySubInTheCampaignsOrder() {
        val data = nonOrganic("xm_jSbw8KLf_de_cr12_v3_fb1_test_s8")
        assertEquals(
            "https://policyapp.art/jSbw8KLf?sub1=&sub3=de&sub4=cr12&sub5=v3&sub6=fb1&sub7=test&sub8=s8" +
                "&external_id=af-1&google_adid=gaid-1&bundle=com.example",
            data.trackerUrl(),
        )
    }

    @Test
    fun trackerUrlCarriesTheFcmTokenInSub1() {
        val data = nonOrganic("xm_jSbw8KLf_de")
        assertEquals(
            "https://policyapp.art/jSbw8KLf?sub1=tok-123&sub3=de&sub4=&sub5=&sub6=&sub7=&sub8=" +
                "&external_id=af-1&google_adid=gaid-1&bundle=com.example",
            data.trackerUrl(fcmToken = "tok-123"),
        )
    }

    @Test
    fun trackerUrlEncodesValues() {
        val url = nonOrganic("xm_camp_a b_c&d_e+f").trackerUrl()!!
        assertTrue(url, url.startsWith("https://policyapp.art/camp?sub1=&sub3=a%20b&sub4=c%26d&sub5=e%2Bf&"))
    }

    @Test
    fun noSub2MeansNoTrackerUrl() {
        assertNull(nonOrganic("summer_sale_de").trackerUrl())
        assertNull(nonOrganic(null).trackerUrl())
    }

    private fun nonOrganic(naming: String?) = AttributionData.from(
        raw = buildMap {
            put("af_status", "Non-organic")
            if (naming != null) put("campaign", naming)
        },
        error = null,
        appsFlyerId = "af-1",
        googleAdId = "gaid-1",
        bundle = "com.example",
    )

    @Test
    fun organicInstallHasNoNamingOrSubs() {
        val data = AttributionData.from(
            raw = mapOf("af_status" to "Organic", "campaign" to "None"),
            error = null,
            appsFlyerId = null,
            googleAdId = null,
            bundle = "com.example",
        )
        assertTrue(data.isOrganic)
        assertNull(data.naming)
        assertNull(data.sub2)
    }
}
