package com.indxff.user

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.indxff.core.data.AuthRepository
import com.indxff.core.data.AuthState
import com.indxff.core.data.Repos
import com.indxff.core.model.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("indxff", Context.MODE_PRIVATE)
    private val refresh = MutableStateFlow(0)
    private val lazily = SharingStarted.WhileSubscribed(5000)

    val auth: StateFlow<AuthState> =
        combine(Repos.auth.state(), refresh) { s, _ -> s.copy(verified = Repos.auth.isVerified()) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, AuthState(loading = true))

    private val uidFlow = auth.map { it.uid }.distinctUntilChanged()

    val profile: StateFlow<UserProfile?> = uidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(null) else Repos.users.observe(uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val settings: StateFlow<AppSettings> = Repos.settings.observe()
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val banners = Repos.catalog.banners().stateIn(viewModelScope, lazily, emptyList())
    val categories = Repos.catalog.categories().stateIn(viewModelScope, lazily, emptyList())
    val homeRules = Repos.catalog.homeRules().stateIn(viewModelScope, lazily, emptyList())
    val matches = Repos.catalog.matches().stateIn(viewModelScope, lazily, emptyList())

    val joinedKeys: StateFlow<Set<String>> = uidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptySet()) else Repos.catalog.joinedMatchKeys(uid) }
        .stateIn(viewModelScope, lazily, emptySet())

    val transactions: StateFlow<List<WalletTransaction>> = uidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else Repos.transactions(uid) }
        .stateIn(viewModelScope, lazily, emptyList())

    val giftCodes: StateFlow<List<GiftCode>> = uidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else Repos.gifts.myCodes(uid) }
        .stateIn(viewModelScope, lazily, emptyList())

    val offerClaims: StateFlow<Set<String>> = uidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptySet()) else Repos.catalog.offerClaims(uid) }
        .stateIn(viewModelScope, lazily, emptySet())

    val notifications: StateFlow<List<AppNotification>> = uidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else Repos.catalog.notifications(uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val seen = MutableStateFlow(prefs.getStringSet("seenNotifs", emptySet()) ?: emptySet())
    val unread: StateFlow<Int> = combine(notifications, seen) { n, s -> n.count { it.id !in s } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun markAllSeen() {
        val merged = seen.value + notifications.value.map { it.id }
        prefs.edit().putStringSet("seenNotifs", merged).apply()
        seen.value = merged
    }

    fun ensureReferralCode() {
        auth.value.uid?.let { uid -> viewModelScope.launch { Repos.users.ensureReferralCode(uid) } }
    }

    // ---- chat ----
    val chatIndex: StateFlow<List<ChatIndexEntry>> = uidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else Repos.chat.index(uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val blocked: StateFlow<Set<String>> = uidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptySet()) else Repos.chat.blocked(uid) }
        .stateIn(viewModelScope, lazily, emptySet())
    val groups = Repos.chat.groups().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val myGroups: StateFlow<Map<String, MyGroup>> = uidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyMap()) else Repos.chat.myGroups(uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val myRequests: StateFlow<Set<String>> = uidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptySet()) else Repos.chat.myRequests(uid) }
        .stateIn(viewModelScope, lazily, emptySet())

    /** Total unread direct messages (muted chats not counted) + groups with new messages: shown on the Chat tab. */
    val chatBadge: StateFlow<Int> = combine(chatIndex, groups, myGroups) { idx, gs, mine ->
        idx.filter { !it.muted }.sumOf { it.unread } +
            gs.count { g -> mine[g.id]?.let { !it.muted && g.ts > it.read && g.lastBy.isNotEmpty() && g.lastBy != auth.value.uid } == true }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _chatUsers = MutableStateFlow<Map<String, ChatUser>>(emptyMap())
    val chatUsers: StateFlow<Map<String, ChatUser>> = _chatUsers
    fun loadUsers(uids: Collection<String>) {
        val missing = uids.filter { it.isNotEmpty() && it !in _chatUsers.value }.distinct()
        missing.forEach { uid ->
            viewModelScope.launch {
                Repos.chat.userOnce(uid)?.let { u -> _chatUsers.value = _chatUsers.value + (uid to u) }
            }
        }
    }

    private var heartbeat: kotlinx.coroutines.Job? = null
    private var visible = false
    /** Online / last seen: on while the app is visible. */
    fun setOnline(on: Boolean) {
        visible = on
        heartbeat?.cancel()
        val uid = auth.value.uid ?: return
        Repos.users.setOnline(uid, on)
        if (on) heartbeat = viewModelScope.launch {
            while (true) { kotlinx.coroutines.delay(120_000); Repos.users.setOnline(uid, true) }
        }
    }

    private val presenceWatcher = viewModelScope.launch { uidFlow.collect { if (it != null && visible) setOnline(true) } }

    private val admobWatcher = viewModelScope.launch {
        uidFlow.collectLatest { uid ->
            if (uid != null) Repos.daily.admob().collect { com.indxff.user.ads.AdManager.setConfig(getApplication<Application>(), it) }
        }
    }

    // ---- local preferences ----
    val lang = MutableStateFlow(prefs.getString("lang", null))
    val introSeen = MutableStateFlow(prefs.getBoolean("introSeen", false))
    val dark = MutableStateFlow(when (prefs.getInt("dark", -1)) { 1 -> true; 0 -> false; else -> null })

    fun setLang(code: String) {
        prefs.edit().putString("lang", code).apply(); lang.value = code
        auth.value.uid?.let { uid -> viewModelScope.launch { Repos.users.setLanguage(uid, code) } }
    }
    fun finishIntro() { prefs.edit().putBoolean("introSeen", true).apply(); introSeen.value = true }
    fun setDark(on: Boolean?) {
        prefs.edit().putInt("dark", when (on) { true -> 1; false -> 0; null -> -1 }).apply(); dark.value = on
    }

    fun participants(key: String) = Repos.catalog.participants(key)

    // ---- auth actions: done(null) = success, otherwise an error message ----
    fun login(email: String, pass: String, done: (String?) -> Unit) = viewModelScope.launch {
        done(Repos.auth.login(email, pass).exceptionOrNull()?.let(AuthRepository::friendly))
    }
    fun register(name: String, email: String, phone: String, pass: String, referral: String, done: (String?) -> Unit) = viewModelScope.launch {
        done(Repos.auth.register(name, email, phone, pass, referral).exceptionOrNull()?.let(AuthRepository::friendly))
    }
    fun resetPassword(email: String, done: (String?) -> Unit) = viewModelScope.launch {
        done(Repos.auth.resetPassword(email).exceptionOrNull()?.let(AuthRepository::friendly))
    }
    fun resendVerification(done: (String?) -> Unit) = viewModelScope.launch {
        done(Repos.auth.resendVerification().exceptionOrNull()?.let(AuthRepository::friendly))
    }
    fun checkVerified(done: (Boolean) -> Unit) = viewModelScope.launch {
        val ok = Repos.auth.reloadVerified()
        refresh.value += 1
        done(ok)
    }
    /** photo: null removes the photo; only used when changePhoto = true. done(null) = saved. */
    fun saveProfile(name: String, phone: String, photo: String?, changePhoto: Boolean, done: (String?) -> Unit) {
        val uid = auth.value.uid ?: return done("Please login again.")
        val old = profile.value?.phone ?: ""
        viewModelScope.launch {
            done(Repos.users.saveProfile(uid, name, phone, photo, changePhoto, old).exceptionOrNull()?.message)
        }
    }
    fun signOut() = Repos.auth.signOut()
}
