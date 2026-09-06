package com.deskforest.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.deskforest.app.audio.SoundManager
import com.deskforest.app.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random
import android.os.SystemClock

enum class Phase { IDLE, FOCUS, BREAK }
enum class StudyMode { SOLO, COMPANION }

data class TimerState(
    val phase: Phase = Phase.IDLE,
    val remainingSec: Int = 0,
    val cycle: Int = 0,          // 当前第几轮
    val totalCycles: Int = 1,    // 0=无限
    val focusMin: Int = 25,
    val breakMin: Int = 5,
    val category: String = "其他",
    val mode: StudyMode = StudyMode.SOLO,
    val roomName: String = "",
    val focusedMinutesThisSession: Int = 0,
    val startedAt: Long = 0L
)

data class CompanionUiState(
    val roomName: String = "",
    val participants: List<RoomParticipant> = emptyList(),
    val noiseOn: Boolean = false
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repository(app)

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state

    private val _timer = MutableStateFlow(TimerState())
    val timer: StateFlow<TimerState> = _timer

    private val _companion = MutableStateFlow(CompanionUiState())
    val companion: StateFlow<CompanionUiState> = _companion

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events

    private var tickJob: Job? = null
    private var sessionElapsedBase = 0L   // 当前阶段开始的 elapsedRealtime
    private var leftAppAt = 0L
    private var rnd = Random(System.currentTimeMillis())

    init {
        viewModelScope.launch {
            val loaded = repo.loadOnce()
            _state.value = resetIfNeeded(loaded)
            // 离线枯萎：跨天未浇水则口渴
            decayThirst()
            // 首次进入赠送道具
            save()
        }
        // 无人互动时也定期保存
        viewModelScope.launch {
            while (true) {
                delay(60_000)
                if (_timer.value.phase != Phase.IDLE) persistQuiet()
            }
        }
    }

    private suspend fun persistQuiet() = repo.save(_state.value)

    private fun save() = viewModelScope.launch { repo.save(_state.value) }

    private fun emit(msg: String) { _events.tryEmit(msg) }

    // ==================== 每日/每周/每季重置 & 枯萎 ====================

    private fun resetIfNeeded(s: AppState): AppState {
        var st = s
        val today = todayString()
        if (st.dailyResetDate != today) {
            st = st.copy(
                todayFocusMinutes = 0,
                dailyProgress = emptyMap(),
                claimedDaily = emptySet(),
                dailyResetDate = today
            )
        }
        val wk = weekKey()
        if (st.weeklyResetKey != wk) {
            st = st.copy(weeklyProgress = emptyMap(), claimedWeekly = emptySet(), weeklyResetKey = wk)
        }
        val sk = seasonKey()
        if (st.seasonResetKey != sk) {
            st = st.copy(seasonProgress = emptyMap(), claimedSeason = emptySet(), seasonResetKey = sk, plantCountThisSeason = 0)
        }
        return st
    }

    private fun decayThirst() {
        val today = todayString()
        var changed = false
        val plots = _state.value.plots.map { p ->
            val t = p.tree
            if (t != null && t.lastWaterDay != today && t.thirst > 10) {
                changed = true
                p.copy(tree = t.copy(thirst = (t.thirst - 30).coerceAtLeast(0)))
            } else p
        }
        if (changed) _state.value = _state.value.copy(plots = plots)
    }

    // ==================== 生命周期（防作弊） ====================

    fun onAppPause() {
        if (_timer.value.phase == Phase.FOCUS) leftAppAt = SystemClock.elapsedRealtime()
    }

    fun onAppResume() {
        if (_timer.value.phase == Phase.FOCUS && leftAppAt > 0) {
            val away = SystemClock.elapsedRealtime() - leftAppAt
            if (away > 4000) {
                // 中途退出超过4秒：本次专注作废，不计时长、不发奖励
                tickJob?.cancel()
                _timer.value = TimerState()
                _companion.value = CompanionUiState()
                SoundManager.stopWhiteNoise()
                emit("⏸ 中途离开，本次专注已作废：不计入有效时长，不发放道具奖励")
            }
            leftAppAt = 0L
        }
    }

    // ==================== 番茄钟 ====================

    fun startSession(focusMin: Int, breakMin: Int, cycles: Int, category: String, mode: StudyMode, roomName: String = "") {
        _timer.value = TimerState(
            phase = Phase.FOCUS, remainingSec = focusMin * 60,
            cycle = 1, totalCycles = cycles, focusMin = focusMin, breakMin = breakMin,
            category = category, mode = mode, roomName = roomName, startedAt = System.currentTimeMillis()
        )
        sessionElapsedBase = SystemClock.elapsedRealtime()
        startTick()
        if (mode == StudyMode.COMPANION) initCompanion(roomName)
        emit("专注开始，加油！$category 模式")
    }

    private fun initCompanion(roomName: String) {
        val room = Bots.defaultRooms().firstOrNull { it.name == roomName }
        val online = room?.online ?: 4
        _companion.value = CompanionUiState(
            roomName = roomName,
            participants = Bots.roomParticipants(room?.id ?: "rx", roomName, online)
        )
    }

    private fun startTick() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val t = _timer.value
                if (t.phase == Phase.IDLE) break
                val elapsed = ((SystemClock.elapsedRealtime() - sessionElapsedBase) / 1000).toInt()
                val targetSec = if (t.phase == Phase.FOCUS) t.focusMin * 60 else t.breakMin * 60
                val remain = (targetSec - elapsed).coerceAtLeast(0)
                _timer.value = t.copy(remainingSec = remain)
                // 结伴房间内模拟其他同学状态变化
                if (t.mode == StudyMode.COMPANION && elapsed % 20 == 0 && elapsed > 0) simulateBots()
                if (remain <= 0) {
                    if (t.phase == Phase.FOCUS) onFocusSegmentDone() else onBreakDone()
                    if (_timer.value.phase == Phase.IDLE) break
                }
            }
        }
    }

    private fun simulateBots() {
        val ps = _companion.value.participants.map {
            if (Random.nextFloat() < 0.25f) it.copy(focusing = !it.focusing, focusMinutes = it.focusMinutes + Random.nextInt(0, 2))
            else it.copy(focusMinutes = it.focusMinutes + if (it.focusing) 1 else 0)
        }
        _companion.value = _companion.value.copy(participants = ps)
    }

    private fun onFocusSegmentDone() {
        SoundManager.playChime(_state.value.settings.chimeVolume)
        val t = _timer.value
        val mins = t.focusMin
        val nt = t.copy(focusedMinutesThisSession = t.focusedMinutesThisSession + mins)
        // 结伴奖励判定
        if (t.mode == StudyMode.COMPANION) {
            val others = _companion.value.participants.count { it.focusing }
            if (others > 0) grantCompanionBonus(others)
        }
        if (t.totalCycles == 0 || t.cycle < t.totalCycles) {
            _timer.value = nt.copy(phase = Phase.BREAK, remainingSec = t.breakMin * 60)
            sessionElapsedBase = SystemClock.elapsedRealtime()
            emit("🎯 完成一轮专注！休息一下，喝口水吧～")
        } else {
            finishSession(nt, completed = true)
        }
    }

    private fun onBreakDone() {
        SoundManager.playChime(_state.value.settings.chimeVolume)
        val t = _timer.value
        val nextCycle = t.cycle + 1
        _timer.value = t.copy(phase = Phase.FOCUS, cycle = nextCycle, remainingSec = t.focusMin * 60)
        sessionElapsedBase = SystemClock.elapsedRealtime()
        emit("休息结束，开始第 $nextCycle 轮专注！")
    }

    fun abandonSession() {
        tickJob?.cancel()
        _timer.value = TimerState()
        _companion.value = CompanionUiState()
        SoundManager.stopWhiteNoise()
        emit("已放弃本次专注，时长与奖励未计入")
    }

    private fun finishSession(t: TimerState, completed: Boolean) {
        tickJob?.cancel()
        val mins = t.focusedMinutesThisSession
        if (mins > 0) applyFocusResult(mins, t.category, t.mode, t.startedAt)
        _timer.value = TimerState()
        _companion.value = CompanionUiState()
        SoundManager.stopWhiteNoise()
        if (completed) emit("🎉 专注完成！共 $mins 分钟，道具已发放，去看看你的森林吧")
    }

    // 有效专注结算
    private fun applyFocusResult(mins: Int, category: String, mode: StudyMode, startedAt: Long) {
        val s = _state.value
        val today = todayString()
        val inv = s.inventory.copy(
            water = s.inventory.water + mins / 10,
            fertilizer = s.inventory.fertilizer + mins / 30,
            premiumFertilizer = s.inventory.premiumFertilizer + if (mins >= 60) 1 else 0
        )
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        var st = s.copy(
            totalFocusMinutes = s.totalFocusMinutes + mins,
            todayFocusMinutes = s.todayFocusMinutes + mins,
            focusByDate = s.focusByDate + (today to (s.focusByDate[today] ?: 0) + mins),
            focusByCategory = s.focusByCategory + (category to (s.focusByCategory[category] ?: 0) + mins),
            categoriesUsed = s.categoriesUsed + category,
            inventory = inv,
            marathonDone = s.marathonDone || mins >= 60,
            nightFocusDone = s.nightFocusDone || hour >= 22,
            companionSessions = s.companionSessions + if (mode == StudyMode.COMPANION) 1 else 0
        )
        // 连续打卡
        if (st.lastStudyDate != today) {
            val yesterday = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA)
                .format(java.util.Date(System.currentTimeMillis() - 86400_000L))
            st = st.copy(
                streakDays = if (st.lastStudyDate == yesterday) st.streakDays + 1 else 1,
                lastStudyDate = today
            )
        }
        // 稀有树苗解锁（累计5小时）
        if (st.totalFocusMinutes >= 300) {
            val rare = setOf("sakura", "maple", "peach")
            if (!st.unlockedSaplings.containsAll(rare)) {
                st = st.copy(unlockedSaplings = st.unlockedSaplings + rare)
                emit("🌟 累计专注满5小时，解锁稀有树苗：樱花、枫树、桃树！")
            }
        }
        // 结伴限定树苗
        val limited = mutableSetOf<String>()
        if (st.companionSessions >= 1) limited.add("star")
        if (st.companionSessions >= 3) limited.add("rainbow")
        if (st.companionSessions >= 5) limited.add("nightbush")
        if (limited.any { it !in st.unlockedSaplings }) {
            st = st.copy(unlockedSaplings = st.unlockedSaplings + limited)
            emit("✨ 结伴自习达成，解锁限定树苗！")
        }
        // 班级总时长累加
        if (st.classes.isNotEmpty()) {
            st = st.copy(classes = st.classes.map { it })
        }
        // 任务进度
        st = addProgress(st, TaskMetric.FOCUS_SESSIONS, 1)
        st = addProgress(st, TaskMetric.FOCUS_MINUTES, mins)
        st = checkBadges(st)
        st = checkDecos(st)
        _state.value = st
        save()
    }

    private fun grantCompanionBonus(others: Int) {
        val s = _state.value
        val extraWater = others.coerceAtMost(5)
        val bonus = s.inventory.copy(
            water = s.inventory.water + extraWater,
            fertilizer = s.inventory.fertilizer + 1,
            premiumFertilizer = s.inventory.premiumFertilizer + if (Random.nextFloat() < 0.4f) 1 else 0,
            points = s.inventory.points + 10
        )
        _state.value = s.copy(inventory = bonus)
        emit("👥 结伴专注加成：清水×$extraWater、肥料×1，全员专属奖励！")
    }

    // ==================== 森林 ====================

    fun plantCount(st: AppState) = st.plots.count { it.tree != null }

    fun canUnlockMorePlots(s: AppState) = (3 + (s.totalFocusMinutes / 120)).coerceAtMost(20)

    fun plantingEnabled(s: AppState) = s.totalFocusMinutes >= 30

    fun plant(plotIndex: Int, speciesId: String) {
        val s = _state.value
        if (!plantingEnabled(s)) { emit("累计有效专注满30分钟后解锁种树功能"); return }
        val plots = s.plots.toMutableList()
        val p = plots[plotIndex]
        if (!p.unlocked || p.tree != null) return
        plots[plotIndex] = p.copy(tree = Tree(speciesId, thirst = 80, lastWaterDay = todayString()))
        _state.value = s.copy(
            plots = plots,
            plantCount = s.plantCount + 1,
            plantCountThisSeason = s.plantCountThisSeason + 1,
            plantedSpecies = s.plantedSpecies + speciesId
        )
        val name = Saplings.byId(speciesId).name
        emit("🌱 已种下「$name」，记得常来浇水哦")
        var st = _state.value
        st = addProgress(st, TaskMetric.PLANT_COUNT, 1)
        st = checkBadges(st)
        st = checkDecos(st)
        _state.value = st
        save()
    }

    fun waterPlot(plotIndex: Int) {
        val s = _state.value
        if (s.inventory.water <= 0) { emit("清水不足啦，去专注计时赚道具吧"); return }
        val plots = s.plots.toMutableList()
        val p = plots[plotIndex] ?: return
        val t = p.tree ?: return
        val nt = t.copy(
            thirst = 100,
            lastWaterDay = todayString(),
            growth = if (t.thirst < 20) t.growth else t.growth + 1
        )
        plots[plotIndex] = p.copy(tree = growStage(nt))
        var st = s.copy(plots = plots, inventory = s.inventory.copy(water = s.inventory.water - 1), waterCount = s.waterCount + 1)
        st = addProgress(st, TaskMetric.WATER_COUNT, 1)
        st = checkBadges(st)
        _state.value = st
        save()
    }

    fun fertilize(plotIndex: Int, premium: Boolean) {
        val s = _state.value
        if (premium && s.inventory.premiumFertilizer <= 0) { emit("暂无高级肥料"); return }
        if (!premium && s.inventory.fertilizer <= 0) { emit("暂无普通肥料"); return }
        val plots = s.plots.toMutableList()
        val p = plots[plotIndex] ?: return
        val t = p.tree ?: return
        if (t.thirst < 20) { emit("树木缺水枯萎中，先浇水才能施肥"); return }
        val gain = if (premium) 5 else 2
        var nt = t.copy(growth = t.growth + gain)
        if (premium && nt.stage >= 4) nt = nt.copy(effectUnlocked = true)
        plots[plotIndex] = p.copy(tree = growStage(nt))
        val inv = if (premium)
            s.inventory.copy(premiumFertilizer = s.inventory.premiumFertilizer - 1)
        else s.inventory.copy(fertilizer = s.inventory.fertilizer - 1)
        _state.value = s.copy(plots = plots, inventory = inv)
        emit(if (premium) "✨ 高级肥料已使用，大幅提速！" else "🌿 已施肥，加速成长")
        var st = _state.value
        st = checkBadges(st)
        _state.value = st
        save()
    }

    private fun growStage(t: Tree): Tree {
        var stage = 0
        for (i in STAGE_THRESHOLDS.indices) if (t.growth >= STAGE_THRESHOLDS[i]) stage = i
        return t.copy(stage = stage)
    }

    // ==================== 好友 ====================

    fun addFriendById(id: String) {
        val s = _state.value
        val clean = id.trim().uppercase()
        if (clean == s.userId) { emit("不能添加自己哦"); return }
        if (s.friends.any { it.id == clean }) { emit("已经是好友啦"); return }
        if (s.blacklist.contains(clean)) { emit("该用户已被拉黑"); return }
        // 模拟：随机匹配一个新机器人好友
        val pool = Bots.recommendedFriends(exclude = s.friends.map { it.id }.toSet() + clean)
        val base = pool.firstOrNull() ?: Bots.makeFriend(Random.nextInt(100), 888)
        val friend = base.copy(id = clean, board = listOf(BoardMessage(base.name, "很高兴认识你，一起加油自习吧！", timeString())))
        var st = s.copy(friends = s.friends + friend)
        emit("🤝 好友申请已通过，${friend.name} 已加入你的好友列表")
        st = addProgress(st, TaskMetric.HELP_COUNT, 0) // 触发刷新
        st = checkBadges(st)
        _state.value = st
        save()
    }

    fun addRecommendedFriend(friend: Friend) {
        val s = _state.value
        if (s.friends.any { it.id == friend.id }) return
        _state.value = s.copy(friends = s.friends + friend)
        emit("🤝 已添加好友 ${friend.name}")
        var st = _state.value
        st = checkBadges(st)
        _state.value = st
        save()
    }

    fun blacklistFriend(id: String) {
        val s = _state.value
        _state.value = s.copy(
            friends = s.friends.filterNot { it.id == id },
            blacklist = s.blacklist + id
        )
        emit("已拉黑并移除该好友")
        save()
    }

    fun helpFriend(friendId: String, plotIndex: Int, water: Boolean) {
        val s = _state.value
        if (water && s.inventory.water <= 0) { emit("清水不足"); return }
        if (!water && s.inventory.fertilizer <= 0) { emit("肥料不足"); return }
        var rewardProp = ""
        var st = s.copy(
            friends = s.friends.map { f ->
                if (f.id != friendId) f else {
                    val plots = f.forest.toMutableList()
                    val p = plots[plotIndex]
                    val t = p.tree
                    if (t == null) { f } else {
                        plots[plotIndex] = if (water)
                            p.copy(tree = t.copy(thirst = 100, lastWaterDay = todayString()))
                        else p.copy(tree = t.copy(growth = t.growth + 2))
                        f.copy(forest = plots, mutualCount = f.mutualCount + 1)
                    }
                }
            },
            inventory = if (water) s.inventory.copy(water = s.inventory.water - 1)
            else s.inventory.copy(fertilizer = s.inventory.fertilizer - 1),
            helpCount = s.helpCount + 1
        )
        st = st.copy(inventory = st.inventory.copy(points = st.inventory.points + 5))
        // 互助随机道具奖励
        when (Random.nextInt(3)) {
            0 -> { st = st.copy(inventory = st.inventory.copy(water = st.inventory.water + 1)); rewardProp = "清水×1" }
            1 -> { st = st.copy(inventory = st.inventory.copy(fertilizer = st.inventory.fertilizer + 1)); rewardProp = "普通肥料×1" }
            else -> { rewardProp = "积分+5" }
        }
        st = addProgress(st, TaskMetric.HELP_COUNT, 1)
        st = checkBadges(st)
        st = checkDecos(st)
        _state.value = st
        emit("💗 互助成功！获得积分与随机道具（$rewardProp）")
        save()
    }

    fun postToBoard(friendId: String, text: String) {
        val s = _state.value
        _state.value = s.copy(friends = s.friends.map { f ->
            if (f.id != friendId) f else {
                val replies = listOf("谢谢你的鼓励，一起加油！", "你也要天天开心呀 (๑•̀ㅂ•́)و", "收到！今晚一起自习吧", "友谊的小树苗咔咔长大～")
                f.copy(board = f.board + BoardMessage(s.nickname, text, timeString(), mine = true)
                        + BoardMessage(f.name, replies[Random.nextInt(replies.size)], timeString()))
            }
        })
        save()
    }

    // ==================== 结伴房间 ====================

    fun toggleNoise(on: Boolean) {
        _companion.value = _companion.value.copy(noiseOn = on)
        if (on) {
            SoundManager.startWhiteNoise(_state.value.settings.chimeVolume)
            emit("🎧 静音连麦中：可听到轻微白噪音（雨声、翻书声）")
        } else SoundManager.stopWhiteNoise()
    }

    fun raiseHand() {
        emit("✋ 已举手，请简短发言（发言后将自动恢复静音）")
        viewModelScope.launch {
            delay(3000)
            emit("🔇 已恢复全员静音状态")
        }
    }

    // ==================== 班级 ====================

    fun createClass(name: String): String {
        val code = (100000..999999).random().toString()
        val cls = ClassInfo(
            id = "c$code", name = name, code = code, isOwner = true,
            members = Bots.classMembers(code, name),
            publicForest = Bots.classForest(code)
        )
        var st = _state.value.copy(classes = _state.value.classes + cls)
        emit("🏫 班级「$name」创建成功！班级码：$code")
        st = checkBadges(st)
        _state.value = st
        save()
        return code
    }

    fun joinClass(code: String): Boolean {
        val s = _state.value
        if (s.classes.any { it.code == code }) { emit("已加入该班级"); return true }
        if (code.length < 4) { emit("请输入正确的班级码"); return false }
        // 模拟：任意合法码都能匹配到一个班级
        val cls = ClassInfo(
            id = "c$code", name = "自律 ${code.takeLast(2)} 班", code = code, isOwner = false,
            members = Bots.classMembers(code, "自律班"),
            publicForest = Bots.classForest(code)
        )
        var st = s.copy(classes = s.classes + cls)
        emit("🏫 已加入班级「${cls.name}」，快和大家一起自习吧！")
        st = checkBadges(st)
        _state.value = st
        save()
        return true
    }

    fun plantClassTree(classId: Int, plotIndex: Int, speciesId: String) {
        val s = _state.value
        if (s.inventory.fertilizer < 1) { emit("为班级森林种树需要消耗普通肥料×1"); return }
        _state.value = s.copy(
            classes = s.classes.mapIndexed { i, c ->
                if (i != classId) c else {
                    val plots = c.publicForest.toMutableList()
                    val p = plots[plotIndex]
                    if (p.unlocked && p.tree == null)
                        plots[plotIndex] = p.copy(tree = Tree(speciesId, stage = 1, growth = 6, thirst = 90, lastWaterDay = todayString()))
                    c.copy(publicForest = plots)
                }
            },
            inventory = s.inventory.copy(fertilizer = s.inventory.fertilizer - 1)
        )
        emit("🌳 已种入班级公共森林，全班共同养护！")
        save()
    }

    fun waterClassTree(classId: Int, plotIndex: Int) {
        val s = _state.value
        if (s.inventory.water <= 0) { emit("清水不足"); return }
        _state.value = s.copy(
            classes = s.classes.mapIndexed { i, c ->
                if (i != classId) c else {
                    val plots = c.publicForest.toMutableList()
                    val p = plots[plotIndex]
                    val t = p.tree
                    if (t != null) plots[plotIndex] = p.copy(tree = t.copy(thirst = 100, lastWaterDay = todayString(), growth = t.growth + 1))
                    c.copy(publicForest = plots)
                }
            },
            inventory = s.inventory.copy(water = s.inventory.water - 1)
        )
        emit("💧 已为班级树木浇水")
        save()
    }

    // ==================== 任务 ====================

    private fun addProgress(st: AppState, metric: TaskMetric, amount: Int): AppState {
        if (amount <= 0 && metric != TaskMetric.HELP_COUNT) return st
        fun bump(map: Map<String, Int>, defs: List<TaskDef>) = map.toMutableMap().also { m ->
            defs.filter { it.metric == metric }.forEach { m[it.id] = (m[it.id] ?: 0) + amount }
        }
        return st.copy(
            dailyProgress = bump(st.dailyProgress, TaskDefs.daily),
            weeklyProgress = bump(st.weeklyProgress, TaskDefs.weekly),
            seasonProgress = bump(st.seasonProgress, TaskDefs.season)
        )
    }

    fun claimTask(id: String) {
        val s = _state.value
        val def = TaskDefs.daily.firstOrNull { it.id == id }
            ?: TaskDefs.weekly.firstOrNull { it.id == id }
            ?: TaskDefs.season.firstOrNull { it.id == id } ?: return
        val progress = s.dailyProgress[id] ?: s.weeklyProgress[id] ?: s.seasonProgress[id] ?: 0
        val already = id in s.claimedDaily || id in s.claimedWeekly || id in s.claimedSeason
        if (already || progress < def.target) return
        var st = s.copy(
            inventory = s.inventory.copy(
                water = s.inventory.water + def.rewardWater,
                fertilizer = s.inventory.fertilizer + def.rewardFert,
                premiumFertilizer = s.inventory.premiumFertilizer + def.rewardPremium,
                points = s.inventory.points + def.rewardPoints
            ),
            claimedDaily = if (TaskDefs.daily.any { it.id == id }) s.claimedDaily + id else s.claimedDaily,
            claimedWeekly = if (TaskDefs.weekly.any { it.id == id }) s.claimedWeekly + id else s.claimedWeekly,
            claimedSeason = if (TaskDefs.season.any { it.id == id }) s.claimedSeason + id else s.claimedSeason
        )
        // 季节任务奖励：解锁当季限定树
        if (TaskDefs.season.any { it.id == id }) {
            val seasonTree = Saplings.all.firstOrNull { it.rarity == Rarity.SEASON && it.season == currentSeason() }
            if (seasonTree != null && seasonTree.id !in st.unlockedSaplings) {
                st = st.copy(unlockedSaplings = st.unlockedSaplings + seasonTree.id)
                emit("🌸 季节任务达成！解锁当季限定树苗：${seasonTree.name}")
            }
        }
        emit("🎁 任务奖励已领取")
        st = checkBadges(st)
        _state.value = st
        save()
    }

    // ==================== 勋章 & 装扮解锁 ====================

    private fun checkBadges(s: AppState): AppState {
        val matureCount = s.plots.count { it.tree?.stage == 4 }
        val earned = mutableSetOf<String>()
        fun cond(id: String, c: Boolean) { if (c) earned.add(id) }
        cond("b_new", s.totalFocusMinutes > 0)
        cond("b_focus10", s.totalFocusMinutes >= 600)
        cond("b_focus50", s.totalFocusMinutes >= 3000)
        cond("b_focus100", s.totalFocusMinutes >= 6000)
        cond("b_streak3", s.streakDays >= 3)
        cond("b_streak7", s.streakDays >= 7)
        cond("b_streak30", s.streakDays >= 30)
        cond("b_gardener", s.plantCount >= 10)
        cond("b_forest20", matureCount >= 15)
        cond("b_water100", s.waterCount >= 100)
        cond("b_friend1", s.friends.isNotEmpty())
        cond("b_help10", s.helpCount >= 10)
        cond("b_help50", s.helpCount >= 50)
        cond("b_companion1", s.companionSessions >= 1)
        cond("b_companion10", s.companionSessions >= 10)
        cond("b_class", s.classes.isNotEmpty())
        cond("b_diary10", s.diary.size >= 10)
        cond("b_season1", s.plantedSpecies.any { sp -> Saplings.byId(sp).rarity == Rarity.SEASON })
        cond("b_limited", listOf("star", "rainbow", "nightbush").all { it in s.unlockedSaplings })
        cond("b_rare", s.plantedSpecies.any { sp -> Saplings.byId(sp).rarity == Rarity.RARE })
        cond("b_night", s.nightFocusDone)
        cond("b_marathon", s.marathonDone)
        cond("b_points", s.inventory.points >= 200)
        cond("b_all", s.categoriesUsed.size >= 7)
        val new = earned - s.badges
        return if (new.isEmpty()) s else {
            for (b in new) {
                val def = BadgeDefs.all.firstOrNull { it.id == b }
                if (def != null) emit("🏅 获得新勋章「${def.name}」${def.emoji}")
            }
            s.copy(badges = s.badges + earned)
        }
    }

    private fun checkDecos(s: AppState): AppState {
        val unlock = mutableSetOf("bg_classic", "desk_wood", "outfit_blue", "skin_grass")
        if (s.nightFocusDone) unlock.add("bg_night")
        if ("sakura" in s.plantedSpecies) unlock.add("bg_sakura")
        if (currentSeason() == Season.WINTER) unlock.add("bg_winter")
        if (s.streakDays >= 3) unlock.add("desk_rainbow")
        if (s.totalFocusMinutes >= 600) unlock.add("desk_star")
        if (s.companionSessions >= 1) unlock.add("outfit_pink")
        if (s.plantCount >= 5) unlock.add("outfit_green")
        if (currentSeason() == Season.SPRING) unlock.add("skin_sakura")
        if (s.totalFocusMinutes >= 1800) unlock.add("skin_star")
        val new = unlock - s.unlockedDecos
        return if (new.isEmpty()) s else {
            for (d in new) {
                val def = DecoDefs.all.firstOrNull { it.id == d }
                if (def != null) emit("🎀 解锁新装扮「${def.name}」")
            }
            s.copy(unlockedDecos = s.unlockedDecos + unlock)
        }
    }

    fun equipDeco(kind: String, id: String) {
        val s = _state.value
        _state.value = when (kind) {
            "bg" -> s.copy(equippedBg = id)
            "desk" -> s.copy(equippedDesk = id)
            "outfit" -> s.copy(equippedOutfit = id)
            "skin" -> s.copy(equippedSkin = id)
            else -> s
        }
        save()
    }

    // ==================== 日记 ====================

    fun addDiary(text: String, mood: String) {
        val s = _state.value
        val entry = DiaryEntry(todayString(), text, mood, s.plots.count { it.tree != null })
        var st = s.copy(diary = listOf(entry) + s.diary.filter { it.date != todayString() })
        st = addProgress(st, TaskMetric.DIARY_COUNT, 1)
        st = checkBadges(st)
        _state.value = st
        emit("📖 今日森林日记已保存")
        save()
    }

    // ==================== 设置 ====================

    fun updateSettings(transform: (Settings) -> Settings) {
        _state.value = _state.value.copy(settings = transform(_state.value.settings))
        save()
    }

    fun rename(name: String) {
        _state.value = _state.value.copy(nickname = name.ifBlank { "小小森林家" })
        save()
    }

    fun toggleForestPublic() {
        val s = _state.value
        _state.value = s.copy(settings = s.settings.copy(forestPublic = !s.settings.forestPublic))
        save()
    }

    // ==================== 备份 ====================

    fun exportBackup(): String =
        kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToString(AppState.serializer(), _state.value)

    fun importBackup(text: String) {
        viewModelScope.launch {
            val st = repo.importJson(text)
            if (st != null) {
                _state.value = resetIfNeeded(st)
                emit("✅ 备份恢复成功")
                save()
            } else emit("❌ 备份文件无效")
        }
    }

    fun resetAll() {
        viewModelScope.launch {
            _state.value = resetIfNeeded(Repository.defaultState())
            save()
            emit("已重置全部数据（演示用）")
        }
    }
}
