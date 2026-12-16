package org.bxkr.octodiary

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.ResponseBody
import org.bxkr.octodiary.components.settings.CommonPrefs
import org.bxkr.octodiary.models.avatar.Avatar
import org.bxkr.octodiary.models.classmembers.ClassMember
import org.bxkr.octodiary.models.classmembers.OctoClassMembers
import org.bxkr.octodiary.models.classranking.RankingMember
import org.bxkr.octodiary.models.curriculum.ParallelCurriculum
import org.bxkr.octodiary.models.curriculum.SubjectListItem
import org.bxkr.octodiary.models.daysbalanceinfo.DaysBalanceInfo
import org.bxkr.octodiary.models.events.Event
import org.bxkr.octodiary.models.govexams.GovExamsResponse
import org.bxkr.octodiary.models.lesson2.LessonResponse
import org.bxkr.octodiary.models.mark.MarkInfo
import org.bxkr.octodiary.models.marklistdate.MarkListDate
import org.bxkr.octodiary.models.marklistsubject.MarkListSubjectItem
import org.bxkr.octodiary.models.mealbalance.MealBalance
import org.bxkr.octodiary.models.mealsmenucomplexes.MealsMenuComplexes
import org.bxkr.octodiary.models.notifications.NotificationItem
import org.bxkr.octodiary.models.periods.PeriodScheduleItem
import org.bxkr.octodiary.models.persondata.PersonData
import org.bxkr.octodiary.models.profile.ProfileResponse
import org.bxkr.octodiary.models.profilesid.ProfilesId
import org.bxkr.octodiary.models.rankingforsubject.RankingForSubject
import org.bxkr.octodiary.models.schoolinfo.SchoolInfo
import org.bxkr.octodiary.models.sessionuser.SessionUser
import org.bxkr.octodiary.models.subjectranking.SubjectRanking
import org.bxkr.octodiary.models.visits.VisitsResponse
import org.bxkr.octodiary.network.MESLoginService.refreshToken
import org.bxkr.octodiary.network.NetworkService
import org.bxkr.octodiary.network.interfaces.DSchoolAPI
import org.bxkr.octodiary.network.interfaces.MainSchoolAPI
import org.bxkr.octodiary.network.interfaces.SchoolSessionAPI
import org.bxkr.octodiary.network.interfaces.SecondaryAPI
import java.util.Calendar
import java.util.Date

object DataService {
    lateinit var subsystem: Diary
    lateinit var mainSchoolApi: MainSchoolAPI
    lateinit var dSchoolApi: DSchoolAPI
    lateinit var secondaryApi: SecondaryAPI
    lateinit var schoolSessionApi: SchoolSessionAPI

    lateinit var token: String

    lateinit var userId: ProfilesId
    var hasUserId = false

    lateinit var sessionUser: SessionUser
    var hasSessionUser = false

    var eventCalendar: List<Event> = emptyList()
    var hasEventCalendar = false

    var eventsRange: List<Long> = emptyList()

    var ranking: List<RankingMember> = emptyList()
    var hasRanking = false

    var classMembers: List<ClassMember> = emptyList()
    var hasClassMembers = false

    var subjectRanking: List<SubjectRanking> = emptyList()
    var hasSubjectRanking = false

    lateinit var profile: ProfileResponse
    var hasProfile = false

    lateinit var visits: VisitsResponse
    var hasVisits = false

    lateinit var marksDate: MarkListDate
    var hasMarksDate = false

    var marksSubject: List<MarkListSubjectItem> = emptyList()
    var hasMarksSubject = false

    var homeworks: List<org.bxkr.octodiary.models.homeworks2.Homework> = emptyList()
    var hasHomeworks = false

    lateinit var mealBalance: MealBalance
    var hasMealBalance = false

    lateinit var schoolInfo: SchoolInfo
    var hasSchoolInfo = false

    lateinit var personData: PersonData
    var hasPersonData = false

    lateinit var daysBalanceInfo: DaysBalanceInfo
    var hasDaysBalanceInfo = false
    var daysBalanceInfoCompleted = false

    lateinit var mealsMenuComplexes: MealsMenuComplexes
    var hasMealsMenuComplexes = false

    lateinit var govExams: GovExamsResponse
    var hasGovExams = false

    var avatars: List<Avatar> = emptyList()
    var hasAvatars = false

    // Extended MySchool / Gosuslugi features (graceful fallback if unavailable)
    var notifications: List<NotificationItem> = emptyList()
    var hasNotifications = false

    var subjectsList: List<SubjectListItem> = emptyList()
    var hasSubjectsList = false

    var parallelCurriculum: ParallelCurriculum? = null
    var hasParallelCurriculum = false

    var periodsSchedules: List<PeriodScheduleItem> = emptyList()
    var hasPeriodsSchedules = false

    var contractId: Long? = null

    val states
        get() =
            listOfNotNull(
                ::hasUserId,
                ::hasSessionUser,
                ::hasEventCalendar,
                ::hasRanking,
                ::hasClassMembers,
                ::hasProfile,
                ::hasVisits.takeIf { subsystem == Diary.MES },
                ::hasMarksDate,
                ::hasMarksSubject,
                ::hasHomeworks,
                ::hasMealBalance.takeIf { subsystem == Diary.MES },
                ::hasSchoolInfo,
                ::hasPersonData,
                ::hasDaysBalanceInfo.takeIf { subsystem == Diary.MES },
                ::hasMealsMenuComplexes.takeIf { subsystem == Diary.MES },
                ::hasSubjectRanking,
                ::hasGovExams,
                ::hasAvatars,
                ::hasNotifications,
                ::hasSubjectsList,
                ::hasParallelCurriculum,
                ::hasPeriodsSchedules
            )

    val fields
        get() =
            listOfNotNull(
                ::userId,
                ::sessionUser,
                ::eventCalendar,
                ::eventsRange,
                ::ranking,
                ::classMembers,
                ::profile,
                ::visits.takeIf { subsystem == Diary.MES },
                ::marksDate,
                ::marksSubject,
                ::homeworks,
                ::mealBalance.takeIf { subsystem == Diary.MES },
                ::schoolInfo,
                ::personData,
                ::daysBalanceInfo.takeIf { subsystem == Diary.MES },
                ::mealsMenuComplexes.takeIf { subsystem == Diary.MES },
                ::subjectRanking,
                ::govExams,
                ::avatars
            )

    val mapOfDemoResourceIds = mapOf(
        ::userId to R.raw.demo_user_id,
        ::sessionUser to R.raw.demo_session_user,
        ::eventCalendar to R.raw.demo_event_calendar,
        ::eventsRange to R.raw.demo_events_range,
        ::ranking to R.raw.demo_ranking,
        ::classMembers to R.raw.demo_class_members,
        ::profile to R.raw.demo_profile,
        ::visits to R.raw.demo_visits,
        ::marksDate to R.raw.demo_marks_date,
        ::marksSubject to R.raw.demo_marks_subject,
        ::homeworks to R.raw.demo_homeworks,
        ::mealBalance to R.raw.demo_meal_balance,
        ::schoolInfo to R.raw.demo_school_info,
        ::personData to R.raw.demo_person_data,
        ::daysBalanceInfo to R.raw.demo_days_balance_info,
        ::mealsMenuComplexes to R.raw.demo_meals_menu_complexes,
        ::subjectRanking to R.raw.demo_subject_ranking,
        ::govExams to R.raw.demo_gov_exams,
        ::avatars to R.raw.demo_avatars
    ).mapKeys { it.key.name }

    val loadedEverything = mutableStateOf(false)
    val loadError = mutableStateOf<String?>(null)
    val isRefreshing = mutableStateOf(false)
    val refreshGeneration = mutableStateOf(0)
    private var loadSessionId = 0L

    var tokenExpirationHandler: (() -> Unit)? = null

    var onSingleItemInUpdateAllLoadedHandler: ((name: String, progress: Float) -> Unit)? = null

    var loadingStarted = false

    var currentProfile = 0

    fun markLoadFinished() {
        loadingStarted = false
        isRefreshing.value = false
        refreshGeneration.value++
    }

    fun reset() {
        loadSessionId++
        loadingStarted = false
        isRefreshing.value = false
        loadedEverything.value = false
        loadError.value = null
        hasUserId = false
        hasSessionUser = false
        hasEventCalendar = false
        hasRanking = false
        hasClassMembers = false
        hasSubjectRanking = false
        hasProfile = false
        hasVisits = false
        hasMarksDate = false
        hasMarksSubject = false
        hasHomeworks = false
        hasMealBalance = false
        hasSchoolInfo = false
        hasPersonData = false
        hasDaysBalanceInfo = false
        daysBalanceInfoCompleted = false
        hasMealsMenuComplexes = false
        hasGovExams = false
        hasAvatars = false
        hasNotifications = false
        hasSubjectsList = false
        hasParallelCurriculum = false
        hasPeriodsSchedules = false
        notifications = emptyList()
        subjectsList = emptyList()
        parallelCurriculum = null
        periodsSchedules = emptyList()
        contractId = null
        currentProfile = 0
    }

    private fun currentRoleHeader(): String {
        val type = if (hasProfile) {
            runCatching { profile.profile?.type?.lowercase().orEmpty() }.getOrDefault("")
        } else ""
        return if (type.contains("parent") || type.contains("representative")) {
            NetworkService.MESRole.PARENT
        } else {
            NetworkService.MESRole.STUDENT
        }
    }

    fun updateUserId(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        dSchoolApi.profilesId(token)
            .baseEnqueue(::baseErrorFunction, ::baseInternalExceptionFunction) { body ->
                if (body.isEmpty()) {
                    loadingStarted = false
                    loadError.value = "Не найден профиль ученика для этой учётной записи (пустой ответ acl/profile_info)."
                } else {
                    userId = body
                    hasUserId = true
                    onUpdated()
                }
            }
    }

    fun updateSessionUser(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::userId.isInitialized)
        sessionUser = SessionUser("a")
        hasSessionUser = true
        onUpdated()
    }

    fun updateEventCalendar(
        weeksBefore: Int = 0,
        weeksAfter: Int = 0,
        weekStartsAlwaysMonday: Boolean = false,
        onUpdated: () -> Unit
    ) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = if (weekStartsAlwaysMonday) Calendar.MONDAY else cal.firstDayOfWeek
        cal.minimalDaysInFirstWeek = 4

        val startDate = cal.clone() as Calendar
        startDate.add(Calendar.WEEK_OF_YEAR, -weeksBefore)
        startDate.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)

        val endDate = cal.clone() as Calendar
        endDate.add(Calendar.WEEK_OF_YEAR, weeksAfter)
        endDate.set(Calendar.DAY_OF_WEEK, ((cal.firstDayOfWeek + 6 - 1) % 7 + 1))

        secondaryApi.events(
            authHeader = "Bearer $token",
            personIds = profile.children[currentProfile].contingentGuid,
            beginDate = startDate.time.formatToDay(),
            endDate = endDate.time.formatToDay(),
            expandFields = "homework,marks",
            mesRole = currentRoleHeader()
        ).baseEnqueue(::baseErrorFunction, ::baseInternalExceptionFunction) { body ->
            eventCalendar = body.response.orEmpty()
            eventsRange = listOf(startDate.time.time, endDate.time.time)
            hasEventCalendar = true
            onUpdated()
        }
    }

    fun getEventWeek(
        date: Date,
        weekStartsAlwaysMonday: Boolean = false,
        onError: ((String) -> Unit)? = null,
        listener: (events: List<Event>, range: List<Long>) -> Unit
    ) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        val cal = Calendar.getInstance().apply { time = date }
        cal.firstDayOfWeek = if (weekStartsAlwaysMonday) Calendar.MONDAY else cal.firstDayOfWeek
        cal.minimalDaysInFirstWeek = 4

        val startDate = cal.clone() as Calendar
        startDate.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        val endDate = cal.clone() as Calendar
        endDate.set(Calendar.DAY_OF_WEEK, (cal.firstDayOfWeek + 6 - 1) % 7 + 1)

        secondaryApi.events(
            authHeader = "Bearer $token",
            personIds = profile.children[currentProfile].contingentGuid,
            beginDate = startDate.time.formatToDay(),
            endDate = endDate.time.formatToDay(),
            expandFields = "homework,marks",
            mesRole = currentRoleHeader()
        ).baseEnqueue(
            errorFunction = { errorBody, httpCode, className ->
                if (onError != null) {
                    onError("HTTP $httpCode")
                } else {
                    baseErrorFunction(errorBody, httpCode, className)
                }
            },
            noConnectionFunction = { t, className ->
                if (onError != null) {
                    onError(t.localizedMessage ?: "Ошибка сети")
                } else {
                    baseInternalExceptionFunction(t, className)
                }
            }
        ) { body ->
            listener(body.response.orEmpty(), listOf(startDate.time.time, endDate.time.time))
        }
    }

    fun getMarkInfo(markId: Long, errorListener: (String) -> Unit, listener: (MarkInfo) -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)
        mainSchoolApi.markInfo(
            token,
            markId = markId,
            studentId = profile.children[currentProfile].studentId
        ).baseEnqueue(
            errorFunction = errorListenerForMessage(errorListener),
            noConnectionFunction = { t, _ -> errorListener(t.localizedMessage ?: "Ошибка сети") }
        ) { listener(it) }
    }

    fun updateRanking(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        var rankingFinished = false
        var classMembersFinished = false

        secondaryApi.classRanking(
            token,
            personId = profile.children[currentProfile].contingentGuid,
            date = Date().formatToDay()
        ).baseEnqueue({ _, _, _ ->
            // Graceful fallback if ranking is unavailable in this school/class
            ranking = emptyList()
            hasRanking = true
            rankingFinished = true
            if (classMembersFinished) onUpdated()
        }, { _, _ ->
            ranking = emptyList()
            hasRanking = true
            rankingFinished = true
            if (classMembersFinished) onUpdated()
        }) {
            ranking = it
            hasRanking = true
            rankingFinished = true
            if (classMembersFinished) onUpdated()
        }

        // Class members request for matching names (graceful fallback on failure)
        val child = profile.children[currentProfile]
        dSchoolApi.classMembers(
            accessToken = token,
            studentId = child.studentId,
            classUnitId = child.classUnitId
        ).baseEnqueue({ _, _, _ ->
            classMembers = emptyList()
            classMembersFinished = true
            if (rankingFinished) onUpdated()
        }, { _, _ ->
            classMembers = emptyList()
            classMembersFinished = true
            if (rankingFinished) onUpdated()
        }) {
            classMembers = it
            classMembersFinished = true
            if (rankingFinished) onUpdated()
        }
    }

    fun updateCustomClassMembers(onUpdated: () -> Unit) {
        require(this::token.isInitialized)

        mainSchoolApi.pullUserSettingsRaw(token, "od_class_members_assignments")
            .baseEnqueue({ _, _, _ -> onUpdated() }, { _, _ -> onUpdated() }) { unparsed ->
                val parsed = unparsed.fromJson<OctoClassMembers>()
                val assignments = parsed?.assignments
                if (assignments != null) {
                    val assignmentsMap = assignments.associateBy { it.studentId }
                    classMembers = classMembers.map { member ->
                        val assigned = assignmentsMap[member.studentId]
                        if (assigned != null) member.copy(personId = assigned.personId) else member
                    }
                }
                onUpdated()
            }
    }

    fun updateSubjectRanking(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        secondaryApi.subjectRanking(
            token,
            profile.children[currentProfile].contingentGuid,
            Date().formatToDay()
        ).baseEnqueue({ _, _, _ ->
            subjectRanking = emptyList()
            hasSubjectRanking = true
            onUpdated()
        }, { _, _ ->
            subjectRanking = emptyList()
            hasSubjectRanking = true
            onUpdated()
        }) {
            subjectRanking = it
            hasSubjectRanking = true
            onUpdated()
        }
    }

    fun updateProfile(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)

        mainSchoolApi.profile(token)
            .baseEnqueue(::baseErrorFunction, ::baseInternalExceptionFunction) {
                val kids = runCatching { it.children }.getOrNull().orEmpty()
                if (kids.isEmpty()) {
                    loadError.value = "В профиле не найдены привязанные ученики"
                    loadingStarted = false
                } else {
                    profile = it
                    if (currentProfile !in kids.indices) currentProfile = 0
                    hasProfile = true
                    onUpdated()
                }
            }
    }

    fun updateVisits(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        val localContractId = contractId
        if (localContractId != null) {
            mainSchoolApi.visits(
                token,
                localContractId,
                fromDate = Calendar.getInstance().apply {
                    time = Date()
                    add(Calendar.DAY_OF_YEAR, -61)
                }.time.formatToDay(),
                toDate = Date().formatToDay()
            ).baseEnqueue({ _, _, _ ->
                visits = VisitsResponse(emptyList())
                hasVisits = true
                onUpdated()
            }, { _, _ ->
                visits = VisitsResponse(emptyList())
                hasVisits = true
                onUpdated()
            }) { visitsResponse ->
                visits = VisitsResponse(
                    payload = visitsResponse.payload.sortedByDescending {
                        it.date.parseFromDay().toInstant().toEpochMilli()
                    }
                )
                hasVisits = true
                onUpdated()
            }
        } else {
            visits = VisitsResponse(emptyList())
            hasVisits = true
            onUpdated()
        }
    }

    fun updateMarksDate(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        mainSchoolApi.markList(
            token,
            studentId = profile.children[currentProfile].studentId,
            fromDate = Calendar.getInstance().run {
                add(Calendar.WEEK_OF_YEAR, -4)
                time
            }.formatToDay(),
            toDate = Date().formatToDay()
        ).baseEnqueue(::baseErrorFunction, ::baseInternalExceptionFunction) {
            marksDate = MarkListDate(runCatching { it.payload }.getOrNull().orEmpty())
            hasMarksDate = true
            onUpdated()
        }
    }

    fun updateMarksSubject(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        mainSchoolApi.subjectMarks(
            token,
            studentId = profile.children[currentProfile].studentId
        ).baseEnqueue(::baseErrorFunction, ::baseInternalExceptionFunction) {
            marksSubject = runCatching { it.payload }.getOrNull().orEmpty()
            hasMarksSubject = true
            onUpdated()
        }
    }

    fun updateHomeworks(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        mainSchoolApi.homeworks(
            token,
            studentId = profile.children[currentProfile].studentId,
            fromDate = Date().formatToDay(),
            toDate = Calendar.getInstance().run {
                add(Calendar.WEEK_OF_YEAR, 1)
                time
            }.formatToDay()
        ).baseEnqueue(::baseErrorFunction, ::baseInternalExceptionFunction) {
            homeworks = runCatching { it.payload }.getOrNull().orEmpty()
            hasHomeworks = true
            onUpdated()
        }
    }

    fun updateMealBalance(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        mainSchoolApi.mealBalance(
            "Bearer $token",
            token,
            personId = profile.children[currentProfile].contingentGuid
        ).baseEnqueue({ errorBody, httpCode, className ->
            if (httpCode in listOf(401, 403)) {
                baseErrorFunction(errorBody, httpCode, className)
            } else {
                mealBalance = MealBalance(
                    balance = 0,
                    clientId = org.bxkr.octodiary.models.mealbalance.ClientId(
                        contractId = 0L,
                        personId = "",
                        staffId = null
                    ),
                    foodboxAllowed = false,
                    foodboxAvailable = false,
                    organization = org.bxkr.octodiary.models.mealbalance.Organization(
                        address = "",
                        name = "",
                        type = ""
                    ),
                    preorderAllowed = false
                )
                hasMealBalance = true
                onUpdated()
            }
        }, ::baseInternalExceptionFunction) {
            mealBalance = it
            contractId = it.clientId.contractId
            hasMealBalance = true
            onUpdated()
        }
    }

    private fun emptySchoolInfo() = SchoolInfo(
        address = org.bxkr.octodiary.models.schoolinfo.Address(null, null, null),
        branches = emptyList(),
        classroomTeachers = emptyList(),
        email = null,
        id = 0L,
        name = "",
        phone = null,
        principal = null,
        teachers = emptyList(),
        type = null,
        websiteLink = null
    )

    fun updateSchoolInfo(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        val child = runCatching { profile.children.getOrNull(currentProfile) }.getOrNull()
        val schoolId = runCatching { child?.school?.id }.getOrNull()
        if (child == null || schoolId == null) {
            if (!this::schoolInfo.isInitialized) schoolInfo = emptySchoolInfo()
            hasSchoolInfo = true
            onUpdated()
            return
        }

        mainSchoolApi.schoolInfo(
            token,
            schoolId = schoolId,
            classUnitId = child.classUnitId,
            studentId = child.studentId
        ).baseEnqueue({ _, _, _ ->
            if (!this::schoolInfo.isInitialized) schoolInfo = emptySchoolInfo()
            hasSchoolInfo = true
            onUpdated()
        }, { _, _ ->
            if (!this::schoolInfo.isInitialized) schoolInfo = emptySchoolInfo()
            hasSchoolInfo = true
            onUpdated()
        }) {
            schoolInfo = it
            hasSchoolInfo = true
            onUpdated()
        }
    }

    fun updatePersonData(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        val child = profile.children[currentProfile]
        dSchoolApi.personData(
            authHeader = "Bearer $token",
            accessToken = token,
            personId = child.contingentGuid,
            profileId = child.studentId
        ).baseEnqueue({ _, _, _ ->
            personData = PersonData()
            hasPersonData = true
            onUpdated()
        }, { _, _ ->
            personData = PersonData()
            hasPersonData = true
            onUpdated()
        }) {
            personData = it
            hasPersonData = true
            onUpdated()
        }
    }

    fun updateDaysBalanceInfo(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        daysBalanceInfo = DaysBalanceInfo(emptyList(), false)
        hasDaysBalanceInfo = true
        daysBalanceInfoCompleted = false
        onUpdated()

        mainSchoolApi.daysBalanceInfo(
            accessToken = token,
            personId = profile.children[currentProfile].contingentGuid,
            from = "${Date().formatToDay()}T00:00:00.000Z",
            withPayments = false,
            limit = 40
        ).baseEnqueue({ _, _, _ ->
            daysBalanceInfoCompleted = true
        }, { _, _ ->
            daysBalanceInfoCompleted = true
        }) {
            daysBalanceInfo = it
            daysBalanceInfoCompleted = true
        }
    }

    fun updateMealsMenuComplexes(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        mainSchoolApi.mealsMenuComplexes(
            accessToken = token,
            personId = profile.children[currentProfile].contingentGuid,
            onDate = Date().formatToDay()
        ).baseEnqueue({ _, _, _ ->
            mealsMenuComplexes = MealsMenuComplexes()
            hasMealsMenuComplexes = true
            onUpdated()
        }, { _, _ ->
            mealsMenuComplexes = MealsMenuComplexes()
            hasMealsMenuComplexes = true
            onUpdated()
        }) {
            mealsMenuComplexes = it
            hasMealsMenuComplexes = true
            onUpdated()
        }
    }

    fun updateGovExams(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        secondaryApi.govExams(
            "Bearer $token",
            profile.children[currentProfile].contingentGuid
        ).baseEnqueue({ _, _, _ ->
            govExams = GovExamsResponse(emptyList(), "")
            hasGovExams = true
            onUpdated()
        }, { _, _ ->
            govExams = GovExamsResponse(emptyList(), "")
            hasGovExams = true
            onUpdated()
        }) {
            govExams = it
            hasGovExams = true
            onUpdated()
        }
    }

    fun updateAvatars(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        secondaryApi.avatars(
            "Bearer $token",
            profile.children[currentProfile].contingentGuid
        ).baseEnqueue({ _, _, _ ->
            avatars = emptyList()
            hasAvatars = true
            onUpdated()
        }, { _, _ ->
            avatars = emptyList()
            hasAvatars = true
            onUpdated()
        }) {
            avatars = it
            hasAvatars = true
            onUpdated()
        }
    }

    fun updateNotifications(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        val child = profile.children[currentProfile]
        mainSchoolApi.notifications(
            accessToken = token,
            studentId = child.studentId,
            profileId = child.studentId
        ).baseEnqueue({ _, _, _ ->
            notifications = emptyList()
            hasNotifications = true
            onUpdated()
        }, { _, _ ->
            notifications = emptyList()
            hasNotifications = true
            onUpdated()
        }) {
            notifications = it
            hasNotifications = true
            onUpdated()
        }
    }

    fun updateCurriculum(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        val child = profile.children[currentProfile]
        var subjectsDone = false
        var parallelDone = false

        mainSchoolApi.subjectsList(
            accessToken = token,
            studentId = child.studentId,
            profileId = child.studentId
        ).baseEnqueue({ _, _, _ ->
            subjectsList = emptyList()
            hasSubjectsList = true
            subjectsDone = true
            if (parallelDone) onUpdated()
        }, { _, _ ->
            subjectsList = emptyList()
            hasSubjectsList = true
            subjectsDone = true
            if (parallelDone) onUpdated()
        }) { resp ->
            subjectsList = resp.payload.orEmpty()
            hasSubjectsList = true
            subjectsDone = true
            if (parallelDone) onUpdated()
        }

        if (child.parallelCurriculumId > 0) {
            mainSchoolApi.parallelCurriculum(
                accessToken = token,
                programId = child.parallelCurriculumId,
                studentId = child.studentId,
                profileId = child.studentId
            ).baseEnqueue({ _, _, _ ->
                parallelCurriculum = null
                hasParallelCurriculum = true
                parallelDone = true
                if (subjectsDone) onUpdated()
            }, { _, _ ->
                parallelCurriculum = null
                hasParallelCurriculum = true
                parallelDone = true
                if (subjectsDone) onUpdated()
            }) { list ->
                parallelCurriculum = list.firstOrNull()
                hasParallelCurriculum = true
                parallelDone = true
                if (subjectsDone) onUpdated()
            }
        } else {
            parallelCurriculum = null
            hasParallelCurriculum = true
            parallelDone = true
            if (subjectsDone) onUpdated()
        }
    }

    fun updatePeriodsSchedules(onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        val child = profile.children[currentProfile]
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val startYear = if (month >= Calendar.SEPTEMBER) year else year - 1
        val fromDate = "$startYear-09-01"
        val toDate = "${startYear + 1}-06-30"

        mainSchoolApi.periodsSchedules(
            accessToken = token,
            studentId = child.studentId,
            fromDate = fromDate,
            toDate = toDate,
            profileId = child.studentId
        ).baseEnqueue({ _, _, _ ->
            periodsSchedules = emptyList()
            hasPeriodsSchedules = true
            onUpdated()
        }, { _, _ ->
            periodsSchedules = emptyList()
            hasPeriodsSchedules = true
            onUpdated()
        }) {
            periodsSchedules = it
            hasPeriodsSchedules = true
            onUpdated()
        }
    }

    fun getRankingForSubject(
        subjectId: Long,
        errorListener: (String) -> Unit,
        listener: (List<RankingForSubject>) -> Unit,
    ) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        secondaryApi.rankingForSubject(
            token,
            profile.children[currentProfile].contingentGuid,
            profile.children[currentProfile].classUnitId,
            Date().formatToDay(),
            subjectId
        ).baseEnqueue(
            errorFunction = errorListenerForMessage(errorListener),
            noConnectionFunction = { t, _ -> errorListener(t.localizedMessage ?: "Ошибка сети") }
        ) { listener(it) }
    }

    fun refreshToken(context: Context, onUpdated: () -> Unit) {
        assert(this::token.isInitialized)
        val cleanToken = sanitizeHttpHeaderToken(token)
        if (cleanToken.isNotEmpty() && cleanToken != token) {
            token = cleanToken
            context.authPrefs.saveSync("access_token" to cleanToken)
        }

        // Fresh token with more than 6 hours remaining does not need refresh on initial entry
        val remainingSec = token.jwtRemainingSeconds()
        if (remainingSec != null && remainingSec > 6 * 3600L) {
            onUpdated()
            return
        }

        if (subsystem == Diary.MES) {
            context.refreshToken {
                onUpdated()
            }
        } else {
            // Attempt MySchool regional token refresh cleanly and strictly validate JWT output
            secondaryApi.refreshToken("Bearer $token").baseEnqueue(
                errorFunction = { _, _, _ -> onUpdated() },
                noConnectionFunction = { _, _ -> onUpdated() }
            ) { raw ->
                val refreshed = parseRefreshedToken(raw)
                if (!refreshed.isNullOrBlank()) {
                    token = refreshed
                    context.authPrefs.saveSync("access_token" to refreshed)
                }
                onUpdated()
            }
        }
    }

    internal fun parseRefreshedToken(raw: String): String? {
        val trimmed = raw.trim().removeSurrounding("\"")
        if (trimmed.isBlank()) return null
        val extracted = if (trimmed.startsWith("{")) {
            runCatching {
                val obj = Gson().fromJson(trimmed, JsonObject::class.java)
                obj?.get("token")?.asString
                    ?: obj?.get("access_token")?.asString
                    ?: obj?.get("jwt")?.asString
            }.getOrNull()
        } else {
            trimmed
        }
        return extracted?.takeIf { isLikelyJwt(it) }
    }

    fun setHomeworkDoneState(
        homeworkId: Long,
        state: Boolean,
        onError: (String) -> Unit = {},
        listener: () -> Unit,
    ) {
        assert(this::token.isInitialized)

        val call = if (state) {
            mainSchoolApi.doHomework(token, homeworkId)
        } else {
            mainSchoolApi.undoHomework(token, homeworkId)
        }
        call.baseEnqueue(
            errorFunction = { errorBody, httpCode, _ ->
                onError("HTTP $httpCode: ${runCatching { errorBody.string() }.getOrDefault("")}")
            },
            noConnectionFunction = { t, _ ->
                onError(t.localizedMessage ?: "Ошибка сети")
            }
        ) { listener() }
    }

    fun getLessonInfo(
        lessonId: Long,
        errorListener: (String) -> Unit,
        listener: (LessonResponse) -> Unit,
    ) {
        assert(this::token.isInitialized)
        assert(this::profile.isInitialized)

        mainSchoolApi.lessonSchedule(
            token,
            lessonId,
            profile.children[currentProfile].studentId
        ).baseEnqueue(
            errorFunction = errorListenerForMessage(errorListener),
            noConnectionFunction = { t, _ -> errorListener(t.localizedMessage ?: "Ошибка сети") }
        ) {
            listener(it)
        }
    }

    fun getLaunchUrl(
        homeworkId: Long,
        materialId: String,
        onError: (String) -> Unit = {},
        listener: (String) -> Unit,
    ) {
        assert(this::token.isInitialized)

        mainSchoolApi.launchMaterial(token, homeworkId, materialId)
            .baseEnqueue(
                errorFunction = { errorBody, httpCode, _ ->
                    val text = runCatching { errorBody.string() }.getOrDefault("")
                    if (httpCode < 400 && text.isNotBlank()) {
                        listener(text)
                    } else {
                        onError("HTTP $httpCode: $text")
                    }
                },
                noConnectionFunction = { t, _ ->
                    onError(t.localizedMessage ?: "Ошибка сети")
                }
            ) { url ->
                listener(url)
            }
    }

    fun getMealsMenuComplexes(
        date: Date,
        onError: (String) -> Unit = {},
        listener: (MealsMenuComplexes) -> Unit,
    ) {
        require(this::token.isInitialized)
        require(this::profile.isInitialized)

        mainSchoolApi.mealsMenuComplexes(
            accessToken = token,
            personId = profile.children[currentProfile].contingentGuid,
            onDate = date.formatToDay()
        ).baseEnqueue(
            errorFunction = { errorBody, httpCode, _ ->
                onError("HTTP $httpCode: ${runCatching { errorBody.string() }.getOrDefault("")}")
            },
            noConnectionFunction = { t, _ ->
                onError(t.localizedMessage ?: "Ошибка сети")
            }
        ) {
            listener(it)
        }
    }

    fun getBalanceHistory(
        fromDay: String = Date().formatToDay(),
        onError: (String) -> Unit = {},
        listener: (DaysBalanceInfo) -> Unit,
    ) {
        require(this::token.isInitialized)
        require(this::profile.isInitialized)

        mainSchoolApi.daysBalanceInfo(
            accessToken = token,
            personId = profile.children[currentProfile].contingentGuid,
            from = "${fromDay}T00:00:00.000Z",
            withPayments = true,
            limit = Int.MAX_VALUE
        ).baseEnqueue(
            errorFunction = { errorBody, httpCode, _ ->
                onError("HTTP $httpCode: ${runCatching { errorBody.string() }.getOrDefault("")}")
            },
            noConnectionFunction = { t, _ ->
                onError(t.localizedMessage ?: "Ошибка сети")
            }
        ) {
            listener(it)
        }
    }

    fun <Model> pushUserSettings(
        path: String,
        content: Model,
        onError: (String) -> Unit = {},
        onUpdated: () -> Unit,
    ) {
        assert(this::token.isInitialized)

        mainSchoolApi.pushUserSettings(token, path, Gson().toJsonTree(content).asJsonObject)
            .baseEnqueueOrNull(
                { errorBody, _, _ -> onError(runCatching { errorBody.string() }.getOrDefault("")) },
                { throwable, _ -> onError(throwable.message ?: "Network error") }) {
                onUpdated()
            }
    }

    fun updateAll(context: Context? = null) {
        if (loadingStarted) return
        loadingStarted = true
        isRefreshing.value = true
        loadError.value = null
        val sessionId = ++loadSessionId
        val wasAlreadyLoaded = loadedEverything.value
        if (!wasAlreadyLoaded) {
            states.forEach { it.set(false) }
        }
        val expectedKeys = buildSet {
            add(::userId.name)
            add(::sessionUser.name)
            add(::profile.name)
            add(::eventCalendar.name)
            add(::eventsRange.name)
            add(::marksDate.name)
            add(::marksSubject.name)
            add(::homeworks.name)
            add(::ranking.name)
            add(::classMembers.name)
            add(::govExams.name)
            add(::subjectRanking.name)
            if (subsystem == Diary.MES) {
                add(::mealBalance.name)
                add(::visits.name)
                add(::daysBalanceInfo.name)
                add(::mealsMenuComplexes.name)
            }
            add(::schoolInfo.name)
            add(::avatars.name)
            add(::personData.name)
            add(::notifications.name)
            add(::subjectsList.name)
            add(::parallelCurriculum.name)
            add(::periodsSchedules.name)
        }
        val completedKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())

        val onSingleItemLoad = { name: String ->
            if (sessionId == loadSessionId) {
                completedKeys.add(name)
                val progress = (completedKeys.size.toFloat() / expectedKeys.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                onSingleItemInUpdateAllLoadedHandler?.invoke(name, progress)
                if (completedKeys.containsAll(expectedKeys)) {
                    loadedEverything.value = true
                    markLoadFinished()
                }
            }
        }

        val startFetching = {
            if (sessionId == loadSessionId) {
                updateUserId {
                    if (sessionId != loadSessionId) return@updateUserId
                    onSingleItemLoad(::userId.name)
                    updateSessionUser {
                        if (sessionId != loadSessionId) return@updateSessionUser
                        onSingleItemLoad(::sessionUser.name)
                        updateProfile {
                            if (sessionId != loadSessionId) return@updateProfile
                            onSingleItemLoad(::profile.name)
                            updateEventCalendar(
                                weekStartsAlwaysMonday = context?.mainPrefs?.get(CommonPrefs.weekStartsAlwaysMonday.prefKey)
                                    ?: false
                            ) {
                                onSingleItemLoad(::eventCalendar.name)
                                onSingleItemLoad(::eventsRange.name)
                            }
                            updateMarksDate { onSingleItemLoad(::marksDate.name) }
                            updateMarksSubject { onSingleItemLoad(::marksSubject.name) }
                            updateHomeworks { onSingleItemLoad(::homeworks.name) }
                            updateRanking {
                                onSingleItemLoad(::ranking.name)
                                updateCustomClassMembers {
                                    hasClassMembers = true
                                    onSingleItemLoad(::classMembers.name)
                                }
                            }
                            updateGovExams { onSingleItemLoad(::govExams.name) }
                            updateSubjectRanking { onSingleItemLoad(::subjectRanking.name) }
                            if (subsystem == Diary.MES) {
                                updateMealBalance {
                                    updateVisits { onSingleItemLoad(::visits.name) }
                                    onSingleItemLoad(::mealBalance.name)
                                }
                                updateDaysBalanceInfo { onSingleItemLoad(::daysBalanceInfo.name) }
                                updateMealsMenuComplexes { onSingleItemLoad(::mealsMenuComplexes.name) }
                            }
                            updateSchoolInfo { onSingleItemLoad(::schoolInfo.name) }
                            updateAvatars { onSingleItemLoad(::avatars.name) }
                            updatePersonData { onSingleItemLoad(::personData.name) }
                            updateNotifications { onSingleItemLoad(::notifications.name) }
                            updateCurriculum {
                                onSingleItemLoad(::subjectsList.name)
                                onSingleItemLoad(::parallelCurriculum.name)
                            }
                            updatePeriodsSchedules { onSingleItemLoad(::periodsSchedules.name) }
                        }
                    }
                }
            }
        }

        if (context != null) {
            refreshToken(context) { startFetching() }
        } else {
            startFetching()
        }
    }

    private val stateByFieldName
        get() = mapOf(
            ::userId.name to ::hasUserId,
            ::sessionUser.name to ::hasSessionUser,
            ::eventCalendar.name to ::hasEventCalendar,
            ::eventsRange.name to ::hasEventCalendar,
            ::ranking.name to ::hasRanking,
            ::classMembers.name to ::hasClassMembers,
            ::profile.name to ::hasProfile,
            ::visits.name to ::hasVisits,
            ::marksDate.name to ::hasMarksDate,
            ::marksSubject.name to ::hasMarksSubject,
            ::homeworks.name to ::hasHomeworks,
            ::mealBalance.name to ::hasMealBalance,
            ::schoolInfo.name to ::hasSchoolInfo,
            ::personData.name to ::hasPersonData,
            ::daysBalanceInfo.name to ::hasDaysBalanceInfo,
            ::mealsMenuComplexes.name to ::hasMealsMenuComplexes,
            ::subjectRanking.name to ::hasSubjectRanking,
            ::govExams.name to ::hasGovExams,
            ::avatars.name to ::hasAvatars
        )

    fun loadFromCache(get: (String) -> String): Boolean {
        return runCatching {
            val gson = Gson()
            val optionalFields = setOf(
                ::schoolInfo.name,
                ::govExams.name,
                ::avatars.name,
                ::ranking.name,
                ::classMembers.name,
                ::visits.name,
                ::mealBalance.name,
                ::daysBalanceInfo.name,
                ::mealsMenuComplexes.name,
                ::subjectRanking.name,
                ::personData.name
            )
            val parsedValues = mutableListOf<Pair<String, Any>>()
            fields.forEach { field ->
                val raw = get(field.name)
                if (raw.isBlank()) {
                    if (field.name in optionalFields) return@forEach
                    return false
                }
                val javaField = javaClass.getDeclaredField(field.name).apply { isAccessible = true }
                val parsed = gson.fromJson<Any?>(raw, javaField.genericType)
                if (parsed == null) {
                    if (field.name in optionalFields) return@forEach
                    return false
                }
                parsedValues.add(field.name to parsed)
            }
            parsedValues.forEach { (name, value) ->
                javaClass.getDeclaredField(name).apply { isAccessible = true }.set(this, value)
                stateByFieldName[name]?.set(true)
            }
            if (!this::schoolInfo.isInitialized) {
                schoolInfo = emptySchoolInfo()
            }
            // Optional extended fields from cache if available
            get(::notifications.name).takeIf { it.isNotBlank() }?.let {
                notifications = it.fromJson<List<NotificationItem>>().orEmpty()
            }
            hasNotifications = true
            get(::subjectsList.name).takeIf { it.isNotBlank() }?.let {
                subjectsList = it.fromJson<List<SubjectListItem>>().orEmpty()
            }
            hasSubjectsList = true
            get(::parallelCurriculum.name).takeIf { it.isNotBlank() }?.let {
                parallelCurriculum = it.fromJson<ParallelCurriculum>()
            }
            hasParallelCurriculum = true
            get(::periodsSchedules.name).takeIf { it.isNotBlank() }?.let {
                periodsSchedules = it.fromJson<List<PeriodScheduleItem>>().orEmpty()
            }
            hasPeriodsSchedules = true
            true
        }.getOrDefault(false)
    }

    fun Context.loadDemoCache() {
        loadFromCache { key ->
            val resId = mapOfDemoResourceIds[key] ?: return@loadFromCache ""
            resources.openRawResource(resId).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
    }
}
