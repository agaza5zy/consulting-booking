# Đối chiếu nghiệp vụ và kiểm thử

Mỗi mã BR trong đặc tả có ít nhất một ca kiểm thử. Chạy `mvn verify` trong `backend` để chạy cả JUnit và IT/MySQL. Bảng này thể hiện ca phủ cho từng mã, không tuyên bố mọi nhánh đều có coverage 100%.

| BR | Test | Tệp |
|---|---|---|
| BR-A1 | `BR_A1_registrationForcesStudentAndRejectsDuplicates`<br>`BR_A1_passwordAcceptsVietnameseUpperAndLowercase` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java)<br>[`SecurityTest.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/SecurityTest.java) |
| BR-A2 | `BR_A2_fiveFailuresPersistAndUnlockAfterFifteenMinutes` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-A3 | `BR_A3_jwtExpiresAtEightHoursAndRejectsTampering`<br>`BR_A3_longVietnamesePasswordsRemainDistinctBeyondBcryptLimit` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java)<br>[`SecurityTest.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/SecurityTest.java) |
| BR-A4 | `BR_A4_resetStoresOnlyHashIsSingleUseAndExpires` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-A5 | `BR_A5_temporaryPasswordAllowsOnlyPasswordChange` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-A6 | `BR_A6_profileUpdatesOnlyPermittedFields` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-B1 | `BR_B1_checksAvailabilityBeforeBlockAndRollsBack`<br>`BR_B1_enforcesLeadTimeMaximumAndOverlapInOrder`<br>`BR_B1_validatesModeTopicAndActiveFieldAfterPolicyChecks`<br>`BR_B1_concurrentDifferentSlotsCannotExceedStudentLimit`<br>`BR_B1_paginatedListHasBoundedQueriesAndCorrectOwnership` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-B2 | `BR_B2_createsPendingHeldCodeAndLecturerNotice` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-B3 | `BR_B3_validatesMagicAndRestrictsDownloadToParticipants`<br>`BR_B3_rejectsMismatchedMimeAndOversizedAttachments` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java)<br>[`SecurityTest.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/SecurityTest.java) |
| BR-B4 | `BR_B4_concurrentSameSlotHasExactlyOneWinner`<br>`BR_B4_databaseUniqueGeneratedColumnBlocksBypass` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-C1 | `BR_C1_cancellationAllowsExactBoundaryButRejectsOneSecondLate` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-C2 | `BR_C2_lockingLecturerCancelsNearFutureAndClosesSlot` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-D1 | `BR_D1_acceptRejectAndOwnershipAreEnforced` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-D2 | `BR_D2_cancelledRequestCanNoLongerBeAccepted` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-D3 | `BR_D3_expirationIsPerAppointmentAndIdempotent`<br>`BR_D3_pendingAtStartExpiresEvenBeforeRespondWindow` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-E1 | `BR_E1_reminderWindowsSendOnceAndOneHourMarksBothFlags`<br>`BR_E1_twentyFourHourReminderThenOneHourReminder` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-E2 | `BR_E2_confirmedTransitionsAtStartAndDoesNotRepeat` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-E3 | `BR_E3_resultRequiresStartOwnerAndNotesAndTerminalIsFinal` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-E4 | `BR_E4_noShowThresholdBlocksAndAdminCanUnblock`<br>`BR_E4_adminCanResetCounterWithoutRemovingBookingBlock` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-E5 | `BR_E5_completedOnlyUniqueAndSevenDayBoundary` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-L1 | `BR_L1_auditsLoginAppointmentAndConfigurationChangesWithoutSecrets` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-M1 | `BR_M1_excelCommitsValidRowsAndReportsInvalidRows`<br>`BR_M1_adminCanEditStudentEmailAndCodeAndDuplicatesRollback` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-M2 | `BR_M2_adminCannotSelfLockAndLockedLecturerIsHidden` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-M3 | `BR_M3_departmentInUseCannotDeleteAndUsedFieldIsHidden` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-M4 | `BR_M4_rejectsInvalidConfiguration`<br>`BR_M4_newConfigDoesNotChangeExistingCancellationPolicy` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-M5 | `BR_M5_aggregateRatesAndExcelReflectDatabase` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-N1 | `BR_N1_emailOnlyAfterCommitAndFailureCannotRollbackNotifications` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-S1 | `BR_S1_splitsRangeAndDiscardsRemainder` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-S2 | `BR_S2_rejectsPastAndOverlappingSlotsButAllowsAdjacent` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-S3 | `BR_S3_weeklyRepeatReportsSkippedAndEnforcesTwelveWeeks` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-S4 | `BR_S4_heldCannotCloseAndHistoricalSlotCannotDelete` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |
| BR-S5 | `BR_S5_onlyOpenWithinBookingWindowAndActiveLecturerAreVisible` | [`BusinessRulesIT.java`](../backend/src/test/java/vn/edu/ptithcm/consulting/BusinessRulesIT.java) |

Test bổ sung: `RBAC_andOwnershipReturnCorrectHttpStatuses` (401/403/quyền sở hữu) và `HTTP_contract_handlesMissingPathsPartsAndDateFilters` (404 đường dẫn, 400 thiếu file, bộ lọc ngày ISO của thống kê).

Ca đồng thời: BR-B4 dùng 8 sinh viên và một slot thật: 1 thành công, 7 lỗi SLOT_NOT_AVAILABLE. BR-B1 dùng 8 slot cho một sinh viên: 3 thành công, 5 lỗi MAX_ACTIVE_EXCEEDED. Kiểm tra UNIQUE bằng INSERT trực tiếp, và kiểm tra ngân sách tối đa 2 SQL cho trang danh sách.

Mốc biên: 24 giờ để đặt, 12 giờ để hủy và quá hạn một giây, 7 ngày để đánh giá, khóa 15 phút, JWT 8 giờ, scheduler gọi lại và cửa sổ nhắc lịch.

## Buổi theo chủ đề

| Quy tắc | Ca kiểm thử trong BusinessRulesIT |
|---|---|
| BR-T1, BR-T10, BR-T11 | `BR_T1_T10_T11_topicOwnershipDiscoveryAndAudit` |
| BR-T2 | `BR_T2_checksOtherAppointmentsAndBookingLimitInBothDirections`, `BR_T2_simultaneousTopicAndBookingRespectStudentLimitAndTimeConflict` |
| BR-T3 | `BR_T3_tenStudentsCompeteForThreePlaces` |
| BR-T4, BR-T5 | `BR_T4_T5_deadlinesUseExactBoundaryAndSchedulerCancelsOnce` |
| BR-T6 | `BR_T4_T6_cancelBoundaryAndLecturerLock` |
| BR-T7, BR-T8, BR-T9 | `BR_T7_T8_T9_remindersAttendanceNoShowAndReview` |

`ConfigPolicyTest.readsLegacySnapshotWithNewDefaults` kiểm tra JSON từ lịch cũ và vòng ghi/đọc lại.

## Lịch nhóm và dữ liệu mẫu

| Quy tắc | Ca kiểm thử trong BusinessRulesIT |
|---|---|
| BR-N1, BR-N2, BR-N3 | `BR_N1_N2_N3_invitationDeadlineResponsesAndCancellation` |
| BR-N4, BR-N5 | `BR_N4_N5_groupAccessFilesResultAndLeaderReview`, `BR_N4_groupNoShowAppliesOnlyToLeader` |
| BR-N6 | `BR_N6_twoConcurrentAcceptancesAtSameTimeHaveOneWinner` |
| Nạp mẫu | `demoSeederCanBeDisabledRejectsProdAndIsIdempotent` |

`topicAndGroupRoutesEnforceRoleAndMissingIds` kiểm tra 401, 403 và 404 theo tuyến. `migrationsPreserveExistingV2BookingAndSlotConstraint` kiểm tra nâng cấp MySQL V2 có lịch và giữ ràng buộc slot.

| Quy tắc dọn khung giờ | Ca kiểm thử |
|---|---|
| BR-K1, K2, K6, K7 – bảo vệ lịch sử, mốc cắt, audit, thống kê | BR_K1_K2_K6_K7_keepHistoryAndStrictCutoff |
| BR-K3 – khóa và kiểm tra lại | BR_K3_bookingCommitSurvivesConcurrentCleanup |
| BR-K4 – lô độc lập, thử lại sau rollback | BR_K4_batchRollbackContinuesAndNextRunRetries |
| BR-K5 – bật/tắt và giới hạn | BR_K5_cleanupConfiguration, SlotSchedulerTest |
| BR-K8 – danh sách phân trang | BR_K8_lecturerListsPastOnRequestInTwoQueries |
