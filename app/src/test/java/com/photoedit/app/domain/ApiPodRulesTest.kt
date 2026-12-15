package com.photoedit.app.domain

import org.junit.Assert.*
import org.junit.Test

class ApiPodRulesTest {
    @Test fun routeModelsAndEstimatesMatchOfficialContracts() {
        assertEquals("qwen-image-edit-spicy", ApiPodRules.model(ApiPodImageRoute.Z_IMAGE_QWEN, true))
        assertEquals("qwen-image-edit-spicy", ApiPodRules.model(ApiPodImageRoute.Z_IMAGE_PRO_QWEN, true))
        assertEquals("0.04", ApiPodRules.estimate(ApiPodImageRoute.Z_IMAGE_PRO_QWEN, true))
        assertEquals("z-image-spicy", ApiPodRules.model(ApiPodImageRoute.Z_IMAGE_QWEN, false))
        assertEquals("z-image-spicy-pro", ApiPodRules.model(ApiPodImageRoute.Z_IMAGE_PRO_QWEN, false))
        assertEquals("seedream-5.5-spicy", ApiPodRules.model(ApiPodImageRoute.SEEDREAM_SPICY, false))
        assertEquals("seedream-5.5-spicy-edit", ApiPodRules.model(ApiPodImageRoute.SEEDREAM_SPICY, true))
        assertEquals("0.02", ApiPodRules.estimate(ApiPodImageRoute.SEEDREAM_SPICY, false))
        assertEquals("0.028", ApiPodRules.estimate(ApiPodImageRoute.SEEDREAM_SPICY, true))
        assertEquals(ApiPodImageRoute.Z_IMAGE_PRO_QWEN, ApiPodRules.restoreRoute(null, true))
        assertEquals(ApiPodImageRoute.Z_IMAGE_QWEN, ApiPodRules.restoreRoute("UNKNOWN", false))
    }
    @Test fun ambiguousSubmissionMustRetainOperation() {
        assertFalse(ApiPodRules.definitiveSubmissionFailure(504, ""))
        assertFalse(ApiPodRules.definitiveSubmissionFailure(409, "idempotency_in_progress"))
        assertTrue(ApiPodRules.definitiveSubmissionFailure(402, "insufficient_quota"))
        assertTrue(ApiPodRules.errorMessage(403, "").contains("地区"))
    }
    @Test(expected = IllegalArgumentException::class)
    fun blocksCredentialHeaderInjection() { ApiPodRules.validateKey("key\r\nOther: value") }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsTaskPathTraversal() { ApiPodRules.validateTaskId("../other?key=secret") }
    @Test(expected = IllegalArgumentException::class)
    fun oversizedPromptIsRejectedWithoutTruncatingUserIntent() { ApiPodRules.validatePrompt("a".repeat(2001)) }
}
