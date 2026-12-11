package com.example

import com.example.domain.model.AiActionProposal
import com.example.domain.model.AssetRecord
import com.example.domain.model.CompanyProgressSummary
import com.example.domain.model.CompanyRecord
import com.example.domain.model.InspectionRequestRecord
import com.example.domain.model.OverlapConflict
import com.example.domain.model.ProjectRecord
import com.example.domain.model.ProjectRole
import com.example.domain.model.WorkItemSpec
import com.example.domain.model.WorkSectionRecord
import com.example.domain.security.AiContextBuilder
import com.example.domain.security.InviteCodeAttemptLimiter
import com.example.domain.security.Permission
import com.example.domain.security.Permissions
import com.example.services.MapTilerStyle
import com.example.services.MapTilerTileEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionsAndIsolationTest {

    @Test
    fun superAdmin_and_ownerEngineer_permissions_behaveAsExpected() {
        assertTrue(Permissions.isSuperAdmin("amerhussine9@gmail.com"))
        assertTrue(Permissions.isSuperAdmin("  AMERHUSSINE9@GMAIL.COM  "))
        assertFalse(Permissions.isSuperAdmin("other@gmail.com"))
        assertFalse(Permissions.ALLOW_ANON_CODE_LOGIN)

        assertEquals(ProjectRole.OWNER, Permissions.effectiveRole(ProjectRole.CONTRACTOR, "amerhussine9@gmail.com"))
        assertEquals(ProjectRole.OWNER_ENGINEER, Permissions.effectiveRole(ProjectRole.OWNER_ENGINEER, "eng@example.com"))

        // Owner's Engineer can manage projects, review visual, access chat, edit sections — cannot administer system branding/invites
        assertTrue(Permissions.canManageProjects(ProjectRole.OWNER_ENGINEER, "eng@example.com"))
        assertTrue(Permissions.canReviewVisual(ProjectRole.OWNER_ENGINEER, "eng@example.com"))
        assertTrue(Permissions.canAccessConsultantChat(ProjectRole.OWNER_ENGINEER, "eng@example.com"))
        assertFalse(Permissions.canManageAdminSettings(ProjectRole.OWNER_ENGINEER, "eng@example.com"))
        assertFalse(Permissions.canManageAccessAndInvites(ProjectRole.OWNER_ENGINEER, "eng@example.com"))

        // Contractor cannot access consultant chat, survey points, AI proposals, or section edits
        assertFalse(Permissions.canAccessConsultantChat(ProjectRole.CONTRACTOR, "co@example.com"))
        assertFalse(Permissions.canViewSurveyPoints(ProjectRole.CONTRACTOR, "co@example.com"))
        assertFalse(Permissions.canUseAiActionProposals(ProjectRole.CONTRACTOR, "co@example.com"))
        assertFalse(Permissions.canEditSections(ProjectRole.CONTRACTOR, "co@example.com"))
        assertTrue(Permissions.canSubmitRequest(ProjectRole.CONTRACTOR, "co@example.com"))

        // Unified Permission enum matrix
        assertTrue(Permissions.can(ProjectRole.OWNER, Permission.MANAGE_ADMIN_SETTINGS, "amerhussine9@gmail.com"))
        assertTrue(Permissions.can(ProjectRole.CONSULTANT, Permission.REVIEW_VISUAL, "con@example.com"))
        assertFalse(Permissions.can(ProjectRole.CONSULTANT, Permission.REVIEW_ELEVATION, "con@example.com"))
        assertTrue(Permissions.can(ProjectRole.SURVEYOR, Permission.REVIEW_ELEVATION, "sur@example.com"))
        assertTrue(Permissions.can(ProjectRole.CONTRACTOR, Permission.VIEW_COMPANY_DATA, "c@example.com", "co_A", "co_A"))
        assertFalse(Permissions.can(ProjectRole.CONTRACTOR, Permission.VIEW_COMPANY_DATA, "c@example.com", "co_A", "co_B"))
    }

    @Test
    fun contractorIsolation_filtersCompaniesSectionsRequestsAssetsSummariesAndAiContext() {
        val companies = listOf(
            CompanyRecord(id = "co_alpha", projectId = "p1", canonicalName = "شركة ألفا"),
            CompanyRecord(id = "co_beta", projectId = "p1", canonicalName = "شركة بيتا")
        )
        val assets = listOf(
            AssetRecord(id = "a1", projectId = "p1", companyId = "co_alpha", code = "MR1", assetKind = "road", targetLengthM = 1000L),
            AssetRecord(id = "a2", projectId = "p1", companyId = "co_beta", code = "SR2", assetKind = "road", targetLengthM = 2000L)
        )
        val sections = listOf(
            WorkSectionRecord(
                id = "s1",
                projectId = "p1",
                companyId = "co_alpha",
                assetId = "a1",
                assetCode = "MR1",
                companyName = "شركة ألفا",
                workItemKey = "form",
                fromM = 0L,
                toM = 500L,
                status = "done",
                workDate = "2026-11-01",
                dedupHash = "h1",
                updatedBy = "u1"
            ),
            WorkSectionRecord(
                id = "s2",
                projectId = "p1",
                companyId = "co_beta",
                assetId = "a2",
                assetCode = "SR2",
                companyName = "شركة بيتا",
                workItemKey = "form",
                fromM = 0L,
                toM = 600L,
                status = "done",
                workDate = "2026-11-01",
                dedupHash = "h2",
                updatedBy = "u1"
            )
        )
        val requests = listOf(
            InspectionRequestRecord(
                id = "r1",
                projectId = "p1",
                companyId = "co_alpha",
                assetId = "a1",
                assetCode = "MR1",
                companyName = "شركة ألفا",
                workItemKey = "form",
                fromM = 500L,
                toM = 700L,
                status = "pending",
                requestedBy = "u_alpha"
            ),
            InspectionRequestRecord(
                id = "r2",
                projectId = "p1",
                companyId = "co_beta",
                assetId = "a2",
                assetCode = "SR2",
                companyName = "شركة بيتا",
                workItemKey = "form",
                fromM = 600L,
                toM = 800L,
                status = "pending",
                requestedBy = "u_beta"
            )
        )
        val summaries = listOf(
            CompanyProgressSummary(
                companyName = "شركة ألفا",
                assetCount = 1,
                totalTargetMeters = 1000L,
                coveredByWorkItemMeters = mapOf("form" to 500L),
                weightedPercent = 50.0
            ),
            CompanyProgressSummary(
                companyName = "شركة بيتا",
                assetCount = 1,
                totalTargetMeters = 2000L,
                coveredByWorkItemMeters = mapOf("form" to 600L),
                weightedPercent = 30.0
            )
        )

        val fCo = Permissions.filterCompaniesForUser(companies, ProjectRole.CONTRACTOR, "c@alpha.com", "co_alpha")
        val fSec = Permissions.filterSectionsForUser(sections, ProjectRole.CONTRACTOR, "c@alpha.com", "co_alpha", "شركة ألفا")
        val fReq = Permissions.filterRequestsForUser(requests, ProjectRole.CONTRACTOR, "c@alpha.com", "co_alpha", "شركة ألفا")
        val fAst = Permissions.filterAssetsForUser(assets, fSec, fReq, ProjectRole.CONTRACTOR, "c@alpha.com", "co_alpha")
        val fSum = Permissions.filterSummariesForUser(summaries, ProjectRole.CONTRACTOR, "c@alpha.com", "co_alpha", "شركة ألفا")

        assertEquals(listOf("co_alpha"), fCo.map { it.id })
        assertEquals(listOf("s1"), fSec.map { it.id })
        assertEquals(listOf("r1"), fReq.map { it.id })
        assertEquals(listOf("a1"), fAst.map { it.id })
        assertEquals(listOf("شركة ألفا"), fSum.map { it.companyName })

        // Super admin with contractor role param still bypasses scope
        assertEquals(2, Permissions.filterSectionsForUser(sections, ProjectRole.CONTRACTOR, "amerhussine9@gmail.com", "co_alpha", "شركة ألفا").size)

        // AI context snapshot and proposal lock for Contractor
        val snap = AiContextBuilder.buildSnapshot(
            activeProject = ProjectRecord(id = "p1", name = "مشروع 1"),
            assets = assets,
            sections = sections,
            requests = requests,
            overlaps = listOf(
                OverlapConflict("MR1", "شركة ألفا", "form", sections[0], sections[0], 100L),
                OverlapConflict("SR2", "شركة بيتا", "form", sections[1], sections[1], 100L)
            ),
            companySummaries = summaries,
            overallWeightedPercent = 40.0,
            workItems = listOf(WorkItemSpec(key = "form", labelAr = "فرمة", weightPercent = 20.0)),
            allProjectsCount = 1,
            role = ProjectRole.CONTRACTOR,
            email = "c@alpha.com",
            scopedCompanyId = "co_alpha",
            scopedCompanyName = "شركة ألفا"
        )
        assertEquals(1, snap.sections.size)
        assertEquals(1, snap.companySummaries.size)
        assertEquals(50.0, snap.overallWeightedPercent, 0.001)
        assertFalse(snap.allowActionProposals)

        val lockedProposal = AiContextBuilder.sanitizeProposalForRole(
            AiActionProposal(
                answerArabic = "ok",
                actionType = "add_section",
                impactLevel = "minor",
                assetCode = "MR1"
            ),
            ProjectRole.CONTRACTOR,
            "c@alpha.com"
        )
        assertEquals("none", lockedProposal.actionType)
    }

    @Test
    fun inviteCodeAttemptLimiter_locksAfter5FailuresAndUnlocksAfter60s() {
        var now = 1_000_000L
        val limiter = InviteCodeAttemptLimiter(maxAttempts = 5, lockoutDurationMs = 60_000L) { now }

        repeat(4) {
            assertEquals(0, limiter.recordFailure())
            assertFalse(limiter.isLockedOut())
        }
        val lockedSec = limiter.recordFailure()
        assertEquals(60, lockedSec)
        assertTrue(limiter.isLockedOut())

        now += 30_000L
        assertEquals(30, limiter.remainingLockoutSeconds())
        assertTrue(limiter.isLockedOut())

        now += 31_000L
        assertEquals(0, limiter.remainingLockoutSeconds())
        assertFalse(limiter.isLockedOut())

        limiter.recordFailure()
        limiter.recordSuccess()
        assertEquals(0, limiter.currentFailedAttempts())
    }

    @Test
    fun membershipCache_validWithin14DaysAndExpiredAfter() {
        val now = 2_000_000_000L
        assertTrue(Permissions.isCachedMembershipValid("uid_1", "uid_1", now - 10_000L, now))
        assertTrue(Permissions.isCachedMembershipValid("uid_1", "uid_1", now - Permissions.MEMBERSHIP_CACHE_TTL_MS, now))
        assertFalse(Permissions.isCachedMembershipValid("uid_1", "uid_1", now - Permissions.MEMBERSHIP_CACHE_TTL_MS - 1L, now))
        assertFalse(Permissions.isCachedMembershipValid("uid_1", "uid_2", now - 10_000L, now))
        assertFalse(Permissions.isCachedMembershipValid("", "", now - 10_000L, now))
    }

    @Test
    fun ownerOnlyFileImports_consultantLivePhoto_and_contractorEngineerIsolation() {
        // File imports allowed ONLY for Owner / Super Admin
        assertTrue(Permissions.canImportFiles(ProjectRole.OWNER, "amerhussine9@gmail.com"))
        assertFalse(Permissions.canImportFiles(ProjectRole.OWNER_ENGINEER, "oe@example.com"))
        assertFalse(Permissions.canImportFiles(ProjectRole.CONSULTANT, "con@example.com"))
        assertFalse(Permissions.canImportFiles(ProjectRole.SURVEYOR, "sur@example.com"))
        assertFalse(Permissions.canImportFiles(ProjectRole.CONTRACTOR, "c@example.com"))
        assertFalse(Permissions.canImportFiles(ProjectRole.CONTRACTOR_ENGINEER, "ce@example.com"))

        // Consultant visual approval requires live road photo first
        assertTrue(Permissions.requiresVisualApprovalLivePhoto(ProjectRole.CONSULTANT, "con@example.com"))
        assertFalse(Permissions.requiresVisualApprovalLivePhoto(ProjectRole.OWNER, "amerhussine9@gmail.com"))
        assertFalse(Permissions.requiresVisualApprovalLivePhoto(ProjectRole.OWNER_ENGINEER, "oe@example.com"))

        // Contractor Engineer matches Contractor restrictions identically
        assertTrue(Permissions.isContractorScoped(ProjectRole.CONTRACTOR_ENGINEER, "ce@example.com"))
        assertFalse(Permissions.canAccessConsultantChat(ProjectRole.CONTRACTOR_ENGINEER, "ce@example.com"))
        assertFalse(Permissions.canViewSurveyPoints(ProjectRole.CONTRACTOR_ENGINEER, "ce@example.com"))
        assertFalse(Permissions.canUseAiActionProposals(ProjectRole.CONTRACTOR_ENGINEER, "ce@example.com"))
        assertFalse(Permissions.canEditSections(ProjectRole.CONTRACTOR_ENGINEER, "ce@example.com"))
        assertFalse(Permissions.canReviewVisual(ProjectRole.CONTRACTOR_ENGINEER, "ce@example.com"))
        assertFalse(Permissions.canReviewElevation(ProjectRole.CONTRACTOR_ENGINEER, "ce@example.com"))
        assertTrue(Permissions.canSubmitRequest(ProjectRole.CONTRACTOR_ENGINEER, "ce@example.com"))
    }

    @Test
    fun mapTilerTileEngine_mercatorProjectionAndUrlsAreValid() {
        assertNull(MapTilerTileEngine.configuredApiKey(""))
        assertNull(MapTilerTileEngine.configuredApiKey("UNSET"))
        assertNull(MapTilerTileEngine.configuredApiKey("MAPTILER_API_KEY_DEFAULT_VALUE"))
        assertEquals("demoKey123", MapTilerTileEngine.configuredApiKey(" demoKey123 "))

        val hybridUrl = MapTilerTileEngine.tileUrl(MapTilerStyle.HYBRID, 12, 2398, 1712, "demoKey123")
        assertEquals("https://api.maptiler.com/maps/hybrid/256/12/2398/1712.jpg?key=demoKey123", hybridUrl)

        val streetsUrl = MapTilerTileEngine.tileUrl(MapTilerStyle.STREETS, 12, 2398, 1712, "demoKey123")
        assertEquals("https://api.maptiler.com/maps/streets-v2/256/12/2398/1712.png?key=demoKey123", streetsUrl)

        val lat = 28.1099
        val lng = 30.7503
        val (px, py) = MapTilerTileEngine.latLngToWorldPixel(lat, lng, 13.0)
        val (roundLat, roundLng) = MapTilerTileEngine.worldPixelToLatLng(px, py, 13.0)
        assertEquals(lat, roundLat, 0.0001)
        assertEquals(lng, roundLng, 0.0001)
    }
}
