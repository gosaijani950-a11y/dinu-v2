package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AppPrefsState
import com.example.data.model.AiRoutingConfig
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.MainTab
import com.example.data.model.QuizSetupConfig
import com.example.data.model.SubScreen
import com.example.ui.viewmodel.DinuViewModel

@Composable
fun AdminCommandRoute(
    vm: DinuViewModel,
    prefs: AppPrefsState,
    onOpenBackupDialog: () -> Unit
) {
    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
    val adminUserRows by vm.adminUserRows.collectAsStateWithLifecycle()
    val adminTickets by vm.adminTickets.collectAsStateWithLifecycle()
    val adminReports by vm.adminReports.collectAsStateWithLifecycle()
    val appConfig by vm.appConfig.collectAsStateWithLifecycle()
    val headerTapConfig by vm.headerTapConfig.collectAsStateWithLifecycle()
    val subAdminPermissions by vm.subAdminPermissions.collectAsStateWithLifecycle()
    val subAdmins by vm.subAdmins.collectAsStateWithLifecycle()
    val publishedModules by vm.publishedModules.collectAsStateWithLifecycle()
    val squads by vm.squads.collectAsStateWithLifecycle()
    val uploadedModules by vm.uploadedModules.collectAsStateWithLifecycle()
    val studioQuizzes by vm.studioQuizzes.collectAsStateWithLifecycle()
    val cloudTelemetryStats by vm.cloudTelemetryStats.collectAsStateWithLifecycle()
    val studioBulkPreviewQuestions by vm.studioBulkPreviewQuestions.collectAsStateWithLifecycle()
    val strictDocPackage by vm.strictDocPackage.collectAsStateWithLifecycle()
    val polishDiffPreview by vm.polishDiffPreview.collectAsStateWithLifecycle()
    val publishedBatches by vm.publishedBatches.collectAsStateWithLifecycle()
    val uploadStudioWorking by vm.uploadStudioWorking.collectAsStateWithLifecycle()
    val studioGenerating by vm.studioGenerating.collectAsStateWithLifecycle()
    val isPolishRunning by vm.isPolishRunning.collectAsStateWithLifecycle()
    val studioPublishing by vm.studioPublishing.collectAsStateWithLifecycle()
    val studioRegeneratingIndex by vm.studioRegeneratingIndex.collectAsStateWithLifecycle()
    val studyVaultFolders by vm.studyVaultFolders.collectAsStateWithLifecycle()
    val studyVaultLinks by vm.studyVaultLinks.collectAsStateWithLifecycle()
    val customChapters by vm.customChapters.collectAsStateWithLifecycle()
    val studioDraftQuestions by vm.studioDraftQuestions.collectAsStateWithLifecycle()
    val folders by vm.studyFolders.collectAsStateWithLifecycle()
    val vaultEntries by vm.vaultEntries.collectAsStateWithLifecycle()
    val savedQuestionIds by vm.savedQuestionIds.collectAsStateWithLifecycle()
    val privateVaultRefs by vm.privateVaultRefs.collectAsStateWithLifecycle()
    val unifiedCrmStudents by vm.unifiedCrmStudents.collectAsStateWithLifecycle()
    val adminAuditLogs by vm.adminAuditLogs.collectAsStateWithLifecycle()
    val isCrmSyncing by vm.isCrmSyncing.collectAsStateWithLifecycle()

    AdminCommandScreen(
        adminRoleLabel = prefs.activeAdminRoleLabel.ifBlank { "Master Admin" },
        users = adminUsers,
        userRows = adminUserRows,
        tickets = adminTickets,
        reports = adminReports,
        appConfig = appConfig,
        headerTapConfig = headerTapConfig,
        subAdminPermissions = subAdminPermissions,
        subAdmins = subAdmins,
        publishedModulesCount = publishedModules.size,
        publishedModules = publishedModules,
        onlineCount = 142 + (squads.sumOf { it.memberUids.size }),
        totalMcqCount = 150000 + publishedModules.sumOf { it.questionCount.toInt() } +
            uploadedModules.sumOf { it.questionCount } +
            studioQuizzes.sumOf { it.questionCount },
        watermarkEnabled = prefs.watermarkEnabled,
        onToggleWatermark = { vm.setWatermark(it) },
        onOpenBackupDialog = onOpenBackupDialog,
        onOpenPrivateVault = { vm.openSubScreen(SubScreen.PRO_VAULT) },
        onOpenStealthNcert = { vm.openSubScreen(SubScreen.STEALTH_NCERT) },
        onStartSundayMegaCbt = {
            vm.startCustomPaper(null, 25, "Sunday All-India Live CBT")
        },
        onOpenArenaTab = {
            vm.navigateHome()
            vm.selectTab(MainTab.ARENA)
        },
        onDeletePublishedModule = { modId -> vm.adminDeletePublishedModule(modId) },
        onShowToast = { msg -> vm.showToast(msg) },
        onNavigateBack = { vm.navigateBackOneStep() },
        onUpdateSubAdminPermissions = { vm.updateSubAdminPermissions(it) },
        onEditUserCodes = { uid, s1, s2 -> vm.adminEditUserCodes(uid, s1, s2) },
        onDeleteTicket = { vm.adminDeleteTicket(it) },
        onResolveReportWithBounty = { rId, uid -> vm.adminResolveReport(rId, uid) },
        onDeleteReport = { vm.adminDeleteReport(it) },
        onSaveAppConfig = { mode, key, hrs, ann, kType, rem ->
            vm.adminSaveAppConfig(mode, key, hrs, ann, kType, rem)
        },
        onSaveHeaderTapConfig = { vm.saveAdminHeaderTapConfig(it) },
        onResetHeaderTapConfig = { vm.resetAdminHeaderTapConfigToDefaults() },
        onOpenAiStudio = { vm.openSubScreen(SubScreen.AI_QUIZ_STUDIO) },
        onOpenUploadStudio = { vm.openSubScreen(SubScreen.AI_UPLOAD_STUDIO) },
        onOpenStudyVault = { vm.openSubScreen(SubScreen.STUDY_VAULT) },
        onBulkUploadMcqsOrNotes = { t, s, ch, payload, isMcq ->
            vm.adminBulkUploadMcqsOrNotes(t, s, ch, payload, isMcq)
        },
        onAddSubAdmin = { n, h, k, perms -> vm.adminSaveSubAdmin(n, h, k, perms) },
        onToggleSubAdmin = { vm.adminToggleSubAdminPermission(it) },
        onDeleteSubAdmin = { vm.adminDeleteSubAdmin(it) },
        adminGeminiKey = prefs.adminGeminiKey,
        adminBackupGeminiKey = prefs.adminBackupGeminiKey,
        adminReserveGeminiKey = prefs.adminReserveGeminiKey,
        adminGeminiModel = prefs.adminGeminiModel,
        adminAiCapability = prefs.adminAiCapability,
        adminGlobalInBuiltSync = prefs.adminGlobalInBuiltSync,
        adminBatchCooldownSec = prefs.adminBatchCooldownSec,
        cloudflareWorkerUrl = prefs.cloudflareWorkerUrl,
        cloudflareAdminSecret = prefs.cloudflareAdminSecret,
        r2MediaBucket = prefs.r2MediaBucket,
        r2Ephemeral90sAutoPurge = prefs.r2Ephemeral90sAutoPurge,
        supabaseUrl = prefs.supabaseUrl,
        supabaseAnonKey = prefs.supabaseAnonKey,
        aiRoutingConfig = AiRoutingConfig(
            key1RpdUsed = vm.getAiKeyUsageCounts().first,
            key2RpdUsed = vm.getAiKeyUsageCounts().second,
            key3RpdUsed = vm.getAiKeyUsageCounts().third,
            autoSwitchOn429 = prefs.autoSwitchOn429,
            floatingAiDoubtModel = prefs.floatingAiDoubtModel,
            floatingAiDoubtThinking = prefs.floatingAiDoubtThinking,
            mcqBulkStudioModel = prefs.mcqBulkStudioModel,
            mcqBulkStudioThinking = prefs.mcqBulkStudioThinking,
            studyMaterialModel = prefs.studyMaterialModel,
            studyMaterialThinking = prefs.studyMaterialThinking,
            communityDinuModel = prefs.communityDinuModel,
            communityDinuThinking = prefs.communityDinuThinking,
            threeDSimLabModel = prefs.threeDSimLabModel,
            threeDSimLabThinking = prefs.threeDSimLabThinking,
            omrVoiceTutorModel = prefs.omrVoiceTutorModel,
            omrVoiceTutorThinking = prefs.omrVoiceTutorThinking,
            dailyHardStopCap = prefs.dailyHardStopCap
        ),
        featureFlagsConfig = FeatureFlagsConfig(
            floatingDinuAiEnabled = prefs.flagFloatingDinuAi,
            communityChatEnabled = prefs.flagCommunityChat,
            interactive3DLabEnabled = prefs.flagInteractive3DLab,
            sundayMegaCbtModeEnabled = prefs.flagSundayMegaCbt,
            emergencyMaintenanceLockEnabled = prefs.flagEmergencyMaintenanceLock,
            liveBannerMessage = appConfig?.announcement ?: "Sunday Mega CBT starts at 2:00 PM IST!"
        ),
        cloudTelemetryStats = cloudTelemetryStats,
        keyUsageCounts = vm.getAiKeyUsageCounts(),
        onSaveAiRuntimeConfig = { key, worker -> vm.adminSaveAiRuntimeConfig(key, worker) },
        onSaveBackendConfig = { key, worker, secret, supaUrl, supaAnon, model, cap, cb ->
            vm.adminSaveBackendConfig(key, worker, secret, supaUrl, supaAnon, model, cap, cb)
        },
        onSaveFullCloudAndApiConfig = { cfg, cb ->
            vm.adminSaveFullCloudAndApiConfig(cfg, cb)
        },
        onSaveAiRoutingConfig = { cfg, k1, k2, k3 ->
            vm.adminSaveAiRoutingConfig(cfg, k1, k2, k3)
        },
        onSaveFeatureFlags = { flags -> vm.adminSaveFeatureFlags(flags) },
        onPushLiveBannerBroadcast = { text -> vm.adminPushLiveBannerBroadcast(text) },
        onPushLibraryToSupabase = { cb -> vm.adminPushLibraryToSupabase(cb) },
        onPurgeWorkerCache = { cb -> vm.adminPurgeWorkerCache(cb) },
        onReIndexMcqBank = { vm.adminReIndexMcqBank() },
        onCleanOldChatLogs = { vm.adminCleanOldChatLogs() },
        onForceR2MediaPurge = { vm.adminForceR2MediaPurge() },
        studioBulkPreviewQuestions = studioBulkPreviewQuestions,
        strictDocPackage = strictDocPackage,
        polishDiffPreview = polishDiffPreview,
        publishedBatches = publishedBatches,
        isStudioOrUploadWorking = uploadStudioWorking || studioGenerating,
        isPolishRunning = isPolishRunning,
        isStudioPublishing = studioPublishing,
        regeneratingQuestionIndex = studioRegeneratingIndex,
        isQuestionHashUnique = { q -> vm.isQuestionHashUnique(q) },
        onParseVerbatimToPreview = { raw, subj, ch ->
            vm.parseVerbatimQuestionsToPreview(raw, subj, ch)
        },
        onGenerateStrictDocPackage = { docName, rawText, subj, ch, toggles, cnt, shieldOn, bmp, bytes, mime ->
            vm.generateStrictDocOnly4In1Package(
                sourceDocName = docName,
                rawDocText = rawText,
                subject = subj,
                chapter = ch,
                toggles = toggles,
                questionCount = cnt,
                duplicateShieldOn = shieldOn,
                attachedImage = bmp,
                attachmentBytes = bytes,
                attachmentMimeType = mime
            )
        },
        onRequestAiPolishDiff = { raw, subj, ch, opts ->
            vm.requestAiPolishDiffPreview(raw, subj, ch, opts)
        },
        onApplyAiPolish = { vm.applyAiPolishPreviewToDraft() },
        onDiscardAiPolish = { raw, subj, ch ->
            vm.discardAiPolishKeepOriginal(raw, subj, ch)
        },
        onEditInspectedQuestion = { idx, updated ->
            vm.updateStudioBulkPreviewQuestion(idx, updated)
        },
        onRegenerateInspectedQuestion = { idx, subj, ch ->
            vm.regenerateStudioBulkPreviewQuestion(idx, subj, ch)
        },
        onDeleteInspectedQuestion = { idx ->
            vm.deleteStudioBulkPreviewQuestion(idx)
        },
        onGenerate180StudioBatch = { subj, ch, cnt, mix, autoExpl ->
            vm.generate180McqStudioInspectorBatch(subj, ch, cnt, mix, autoExpl)
        },
        onPublishVerifiedBatch = { title, subj, ch, srcMode, cats, rawNotes ->
            vm.publishVerifiedBatchToCloud(
                title = title,
                subject = subj,
                chapter = ch,
                sourceModeLabel = srcMode,
                targetCategories = cats,
                rawVerbatimNotes = rawNotes
            )
        },
        onValidateAndPushBulkBatch = { raw, fName, subj, ch, autoSkip, r2Split ->
            vm.validateAndPushBulkBatch(raw, fName, subj, ch, autoSkip, r2Split)
        },
        onRollbackBatch = { batchId ->
            vm.rollbackPublishedBatch(batchId)
        },
        onTestGeminiKey = { key, model, cap, cb -> vm.adminTestGeminiKey(key, model, cap, cb) },
        onTestWorker = { url, cb -> vm.adminTestCloudflareWorker(url, cb) },
        onTestSupabase = { url, anon, cb -> vm.adminTestSupabase(url, anon, cb) },
        studyVaultFolders = studyVaultFolders,
        studyVaultLinks = studyVaultLinks,
        uploadedModules = uploadedModules,
        customChapters = customChapters,
        customTopicBoxes = prefs.customTopicBoxes,
        offlineLoadedModuleIds = prefs.offlineLoadedModuleIds,
        classicQuizDraftQuestions = studioDraftQuestions,
        liveStudioQuizzes = studioQuizzes,
        vaultFolders = folders,
        vaultEntries = vaultEntries,
        savedQuestionIds = savedQuestionIds,
        privateVaultRefs = privateVaultRefs,
        isClassicUploadWorking = uploadStudioWorking,
        isClassicQuizGenerating = studioGenerating,
        onCreateStudyVaultFolder = { name, desc, parentId, tag ->
            vm.adminCreateStudyVaultFolder(name, desc, parentId, tag)
        },
        onUpdateStudyVaultFolder = { folder, newName, newDesc, newTag ->
            vm.adminUpdateStudyVaultFolder(folder, newName, newDesc, newTag)
        },
        onTogglePinStudyVaultFolder = { folder ->
            vm.adminTogglePinStudyVaultFolder(folder)
        },
        onDeleteStudyVaultFolder = { folderId ->
            vm.adminDeleteStudyVaultFolder(folderId)
        },
        onAddStudyVaultLink = { folderId, title, url, tag ->
            vm.adminAddStudyVaultLink(folderId, title, url, tag)
        },
        onUpdateStudyVaultLink = { link, newTitle, newUrl ->
            vm.adminUpdateStudyVaultLink(link, newTitle, newUrl)
        },
        onDeleteStudyVaultLink = { linkId ->
            vm.adminDeleteStudyVaultLink(linkId)
        },
        onSaveStudyVaultLinkToPersonalVault = { link, folderName ->
            vm.toggleOrSaveToPrivateVault(
                sourceType = "Module",
                sourceRefId = "study_vault_link_${link.id}",
                title = "$folderName • ${link.title}",
                content = "Study Vault Resource Link: ${link.title}\nURL: ${link.url}",
                tags = "$folderName, ${link.subjectTag}, Study Vault",
                mediaType = "LINK",
                externalUrl = link.url
            )
        },
        onAddCustomChapter = { subj, chName -> vm.adminAddCustomChapter(subj, chName) },
        onAddCustomTopicBox = { topic -> vm.addCustomTopicBox(topic) },
        onSaveOrUpdateUploadedModule = { existingId, fName, subj, ch, topic, pages, scans, extText, onSaved ->
            vm.saveOrUpdateUploadedModule(existingId, fName, subj, ch, topic, pages, scans, extText, onSaved)
        },
        onGenerateUploadedModuleMcqs = { modId, fName, subj, ch, topic, pages, scans, extText, cnt, deepNcert, autoPub, previewFirst, bmp, bytes, mime, onUpdated ->
            vm.generateMcqsForUploadedModule(
                moduleId = modId,
                fileName = fName,
                subject = subj,
                chapter = ch,
                customTopic = topic,
                pageCount = pages,
                scanCount = scans,
                extractedText = extText,
                count = cnt,
                deepNcertExpansion = deepNcert,
                autoPublishToGlobalBank = autoPub,
                previewAndAttemptFirst = previewFirst,
                attachedImage = bmp,
                attachmentBytes = bytes,
                attachmentMimeType = mime,
                onModuleUpdated = onUpdated
            )
        },
        onGenerateUploadedModuleHindiMaterial = { modId, mode, fName, subj, ch, topic, pages, scans, extText, deepNcert, bmp, bytes, mime, onGenerated ->
            vm.generateHindiMaterialForUploadedModule(
                moduleId = modId,
                mode = mode,
                fileName = fName,
                subject = subj,
                chapter = ch,
                customTopic = topic,
                pageCount = pages,
                scanCount = scans,
                extractedText = extText,
                deepNcertExpansion = deepNcert,
                attachedImage = bmp,
                attachmentBytes = bytes,
                attachmentMimeType = mime,
                onGenerated = onGenerated
            )
        },
        onRunCustomAiPolish = { secCat, subj, ch, top, pmt, raw, bmp, bytes, mime, cb ->
            vm.runCustomAiPolish(secCat, subj, ch, top, pmt, raw, bmp, bytes, mime, cb)
        },
        onToggleStarUploadedModule = { mod -> vm.toggleStarUploadedModule(mod) },
        onToggleOfflineLoadedModule = { mod -> vm.toggleOfflineLoadedModule(mod) },
        onMarkModuleOfflineLoaded = { modId -> vm.markModuleOfflineLoaded(modId) },
        onDeleteUploadedModule = { modId -> vm.deleteUploadedModule(modId) },
        onAttemptModuleQuestions = { title, subj, ch, qs ->
            vm.startQuizSession(
                title = "$title ($ch)",
                questions = qs,
                config = QuizSetupConfig(subject = subj, chapter = ch, count = qs.size, timerMinutes = qs.size.coerceIn(10, 180))
            )
        },
        onPublishModuleQuestionsToBank = { title, subj, ch, qs ->
            vm.adminPublishStudioQuiz(title, subj, ch, qs)
        },
        onSaveToPrivateVault = { src, refId, title, content, expl, tags ->
            vm.toggleOrSaveToPrivateVault(
                sourceType = src,
                sourceRefId = refId,
                title = title,
                content = content,
                explanation = expl,
                tags = tags
            )
        },
        onGenerateClassicStudioMcqs = { req, bmp, bytes, mime ->
            vm.generateStudioMcqs(req, bmp, bytes, mime)
        },
        onRegenerateClassicStudioQuestion = { idx, req ->
            vm.regenerateStudioQuestion(idx, req)
        },
        onUpdateClassicStudioQuestionInline = { idx, q ->
            vm.updateStudioQuestionInline(idx, q)
        },
        onDeleteClassicStudioQuestionAt = { idx ->
            vm.deleteStudioQuestionAt(idx)
        },
        onToggleSaveQuestion = { q -> vm.toggleSaveQuestion(q) },
        onSaveQuestionToPrivateVault = { q ->
            vm.toggleSaveQuestionToPrivateVault(q, sourceType = "Quiz")
        },
        onSavePublishedModuleToPrivateVault = { mod ->
            vm.toggleOrSaveToPrivateVault(
                sourceType = "Module",
                sourceRefId = "mod_${mod.moduleId}",
                title = "${mod.title} (v${mod.versionNumber})",
                content = "${mod.subject} • ${mod.chapter} • ${mod.questionCount} MCQs",
                explanation = mod.questionsJson.take(1200),
                tags = "${mod.subject}, ${mod.chapter}, Published Module"
            )
        },
        onStartClassicLiveAttempt = { qs, title, mins, subj ->
            vm.startQuizSession(
                title = title,
                questions = qs,
                config = QuizSetupConfig(subject = subj, count = qs.size, timerMinutes = mins)
            )
        },
        onPublishClassicQuizToAllUsers = { title, subj, ch, qs ->
            vm.adminPublishStudioQuiz(title, subj, ch, qs)
        },
        onSaveClassicQuizToVaultFolder = { folderName, qs ->
            vm.saveStudioQuestionsToVaultFolder(folderName, qs)
        },
        onResumeStudioQuiz = { quiz, restart -> vm.resumeStudioQuiz(quiz, restart) },
        onEditStudioQuiz = { quiz -> vm.loadStudioQuizIntoEditor(quiz) },
        onDeleteStudioQuiz = { id -> vm.deleteStudioQuiz(id) },
        onOpenPublishedModule = { mod -> vm.openPublishedModule(mod) },
        onPracticeVaultFolder = { folder -> vm.practiceVaultFolder(folder) },
        onRenameVaultFolder = { folderId, newName -> vm.renameVaultFolder(folderId, newName) },
        onDeleteVaultFolder = { folderId -> vm.deleteVaultFolder(folderId) },
        crmStudents = unifiedCrmStudents,
        adminAuditLogs = adminAuditLogs,
        isCrmSyncing = isCrmSyncing,
        onSyncCrmDirectory = { vm.syncUnifiedCrmDirectory(showFeedback = true) },
        onUpdateStudentCrmProfileAndCodes = { item, fName, uname, mob, secCode, secretCode, shield ->
            vm.adminUpdateStudentCrmProfileAndCodes(item, fName, uname, mob, secCode, secretCode, shield)
        },
        onLockStudentPrimaryDevice = { item -> vm.adminLockStudentPrimaryDevice(item) },
        onKickOtherStudentSessions = { item -> vm.adminKickOtherStudentSessions(item) },
        onSetStudentModerationMode = { item, mode, lockAcc ->
            vm.adminSetStudentModerationMode(item, mode, lockAcc)
        },
        onGiftStudentCredits = { item, delta, reason -> vm.adminGiftStudentCredits(item, delta, reason) },
        onGiftStudentStreakFreeze = { item, fDelta, sDelta -> vm.adminGiftStudentStreakFreeze(item, fDelta, sDelta) },
        onBulkRewardStudents = { uids, cr, freeze, msg ->
            vm.adminBulkRewardStudents(uids, cr, freeze, msg)
        },
        onBuildStudentPreview = { student -> vm.buildStudentPreviewSnapshot(student) },
        onLogoutAdmin = { vm.logoutAdminMode() }
    )
}
