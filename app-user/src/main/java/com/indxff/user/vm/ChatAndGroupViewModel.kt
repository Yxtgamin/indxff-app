package com.indxff.user.vm

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.indxff.core.data.AuthRepository
import com.indxff.core.data.FirebaseClient
import com.indxff.core.data.FirebasePaths
import com.indxff.core.model.Group
import com.indxff.user.data.DirectChatRepository
import com.indxff.user.data.GroupRepository
import com.indxff.user.data.VoiceAudioHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class ChatAndGroupViewModel(application: Application) : AndroidViewModel(application) {
    private val authRepo = AuthRepository()
    private val chatRepo = DirectChatRepository()
    private val groupRepo = GroupRepository()
    private val audio = VoiceAudioHelper(application)

    private val _state = MutableStateFlow(ChatAndGroupUiState())
    val state: StateFlow<ChatAndGroupUiState> = _state.asStateFlow()

    private var chatsJob: Job? = null
    private var dmJob: Job? = null
    private var typingJob: Job? = null
    private var myGroupsJob: Job? = null
    private var groupMsgsJob: Job? = null
    private var groupMembersJob: Job? = null
    private var groupReqsJob: Job? = null

    init {
        viewModelScope.launch {
            audio.playingMid.collectLatest { mid -> _state.update { it.copy(playingMediaId = mid) } }
        }
        viewModelScope.launch {
            groupRepo.observeGroups().collectLatest { list -> _state.update { it.copy(groups = list) } }
        }
        viewModelScope.launch {
            authRepo.observeAuthUser().collectLatest { user ->
                chatsJob?.cancel()
                myGroupsJob?.cancel()
                if (user == null) {
                    _state.update { it.copy(myChats = emptyList(), myGroupIds = emptySet()) }
                } else {
                    chatRepo.updatePresence(user.uid, online = true)
                    chatsJob = viewModelScope.launch {
                        chatRepo.observeMyChats(user.uid).collectLatest { list ->
                            _state.update { it.copy(myChats = list) }
                            list.forEach { ensurePeerProfile(it.uid) }
                        }
                    }
                    myGroupsJob = viewModelScope.launch {
                        groupRepo.observeMyGroupIds(user.uid).collectLatest { ids ->
                            _state.update { it.copy(myGroupIds = ids) }
                        }
                    }
                }
            }
        }
    }

    private fun ensurePeerProfile(peerUid: String) {
        if (peerUid.isBlank() || _state.value.peerProfiles.containsKey(peerUid)) return
        viewModelScope.launch {
            chatRepo.fetchPeerSummary(peerUid)?.let { summary ->
                _state.update { it.copy(peerProfiles = it.peerProfiles + (peerUid to summary)) }
            }
        }
    }

    fun openDirectChat(peerUid: String) {
        val me = authRepo.currentUser?.uid ?: return
        val chatId = chatRepo.chatIdFor(me, peerUid)
        _state.update { it.copy(activePeerUid = peerUid, dmMessages = emptyList(), peerTyping = false) }
        ensurePeerProfile(peerUid)
        viewModelScope.launch {
            chatRepo.markRead(me, peerUid)
            val blocked = chatRepo.isPeerBlockedByMe(me, peerUid)
            _state.update { it.copy(peerBlocked = blocked) }
        }
        dmJob?.cancel()
        typingJob?.cancel()
        dmJob = viewModelScope.launch {
            chatRepo.observeChatMessages(chatId).collectLatest { msgs ->
                _state.update { it.copy(dmMessages = msgs) }
                msgs.filter { it.hasMedia }.forEach { ensureMediaLoaded(it.mid) }
            }
        }
        typingJob = viewModelScope.launch {
            chatRepo.observeTyping(chatId, peerUid).collectLatest { typing ->
                _state.update { it.copy(peerTyping = typing) }
            }
        }
    }

    fun sendTypingPing(typing: Boolean) {
        val me = authRepo.currentUser?.uid ?: return
        val peer = _state.value.activePeerUid.ifBlank { return }
        viewModelScope.launch { chatRepo.setTyping(chatRepo.chatIdFor(me, peer), me, typing) }
    }

    fun sendDirectText(text: String) {
        val me = authRepo.currentUser?.uid ?: return
        val peer = _state.value.activePeerUid.ifBlank { return }
        if (text.isBlank()) return
        viewModelScope.launch {
            val res = chatRepo.sendDirectMessage(me, peer, text)
            if (res.isFailure) _state.update { it.copy(error = res.exceptionOrNull()?.localizedMessage) }
        }
    }

    fun sendDirectImageUri(uri: Uri) {
        val me = authRepo.currentUser?.uid ?: return
        val peer = _state.value.activePeerUid.ifBlank { return }
        viewModelScope.launch {
            val dataUrl = withContext(Dispatchers.IO) { audio.encodeImageUriDataUrl(uri) } ?: return@launch
            chatRepo.sendDirectMessage(me, peer, text = "", kind = "img", mediaDataUrl = dataUrl)
        }
    }

    fun toggleVoiceRecording(isGroup: Boolean, senderName: String) {
        if (!_state.value.recordingVoice) {
            val res = audio.startRecording()
            _state.update { it.copy(recordingVoice = res.isSuccess, error = res.exceptionOrNull()?.localizedMessage) }
        } else {
            val captured = audio.stopRecording(discard = false)
            _state.update { it.copy(recordingVoice = false) }
            if (captured != null) {
                val (dataUrl, durSec) = captured
                val me = authRepo.currentUser?.uid ?: return
                viewModelScope.launch {
                    if (isGroup) {
                        val gid = _state.value.activeGroupId.ifBlank { return@launch }
                        groupRepo.sendGroupMessage(gid, me, senderName, "", kind = "voice", mediaDataUrl = dataUrl, durationSec = durSec)
                    } else {
                        val peer = _state.value.activePeerUid.ifBlank { return@launch }
                        chatRepo.sendDirectMessage(me, peer, "", kind = "voice", mediaDataUrl = dataUrl, durationSec = durSec)
                    }
                }
            }
        }
    }

    fun togglePlayVoice(mid: String) {
        val data = _state.value.mediaCache[mid] ?: return
        audio.togglePlayback(mid, data)
    }

    fun toggleReaction(isGroup: Boolean, msgId: String, emoji: String) {
        val me = authRepo.currentUser?.uid ?: return
        val prefix = if (isGroup) {
            FirebasePaths.groupMessages(_state.value.activeGroupId)
        } else {
            FirebasePaths.chatMessages(chatRepo.chatIdFor(me, _state.value.activePeerUid))
        }
        viewModelScope.launch { chatRepo.toggleReaction(prefix, msgId, me, emoji) }
    }

    fun toggleMuteActivePeer(muted: Boolean) {
        val me = authRepo.currentUser?.uid ?: return
        val peer = _state.value.activePeerUid.ifBlank { return }
        viewModelScope.launch {
            chatRepo.toggleMuteChat(me, peer, muted)
            _state.update { it.copy(message = if (muted) "Chat muted." else "Chat unmuted.") }
        }
    }

    fun toggleBlockActivePeer(block: Boolean) {
        val me = authRepo.currentUser?.uid ?: return
        val peer = _state.value.activePeerUid.ifBlank { return }
        viewModelScope.launch {
            chatRepo.toggleBlockPeer(me, peer, block)
            _state.update { it.copy(peerBlocked = block, message = if (block) "User blocked." else "User unblocked.") }
        }
    }

    fun reportUser(targetUid: String, reason: String) {
        val me = authRepo.currentUser?.uid ?: return
        viewModelScope.launch {
            val res = chatRepo.submitModReport(me, targetUid, reason, context = "Chat/Community")
            _state.update {
                it.copy(
                    message = if (res.isSuccess) "Report submitted to moderators." else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun openGroupRoom(gid: String) {
        _state.update { it.copy(activeGroupId = gid, groupMessages = emptyList()) }
        groupMsgsJob?.cancel()
        groupMembersJob?.cancel()
        groupReqsJob?.cancel()
        groupMsgsJob = viewModelScope.launch {
            groupRepo.observeGroupMessages(gid).collectLatest { msgs ->
                _state.update { it.copy(groupMessages = msgs) }
                msgs.filter { it.hasMedia }.forEach { ensureMediaLoaded(it.mid) }
            }
        }
        groupMembersJob = viewModelScope.launch {
            groupRepo.observeGroupMembers(gid).collectLatest { list -> _state.update { it.copy(groupMembers = list) } }
        }
        groupReqsJob = viewModelScope.launch {
            groupRepo.observeGroupRequests(gid).collectLatest { list -> _state.update { it.copy(groupRequests = list) } }
        }
    }

    fun createGroup(name: String, desc: String, type: String, vis: String) {
        val me = authRepo.currentUser?.uid ?: return
        if (name.trim().length < 2) {
            _state.update { it.copy(error = "Enter a valid group/channel name.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = groupRepo.createGroup(me, name, desc, type, vis)
            _state.update {
                it.copy(
                    busy = false,
                    message = if (res.isSuccess) "Created $name." else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun joinGroup(group: Group, displayName: String) {
        val me = authRepo.currentUser?.uid ?: return
        viewModelScope.launch {
            val res = groupRepo.joinOrRequestGroup(group, me, displayName)
            _state.update { it.copy(message = res.getOrNull(), error = res.exceptionOrNull()?.localizedMessage) }
        }
    }

    fun resolveJoinRequest(uid: String, accept: Boolean) {
        val gid = _state.value.activeGroupId.ifBlank { return }
        viewModelScope.launch { groupRepo.resolveGroupRequest(gid, uid, accept) }
    }

    fun applyGroupWelcomeDesign(gid: String, designId: String) {
        viewModelScope.launch {
            groupRepo.applyWelcomeDesign(gid, designId)
            _state.update { it.copy(message = "Welcome card style applied to group.") }
        }
    }

    fun sendGroupText(text: String, senderName: String) {
        val me = authRepo.currentUser?.uid ?: return
        val gid = _state.value.activeGroupId.ifBlank { return }
        if (text.isBlank()) return
        viewModelScope.launch {
            val res = groupRepo.sendGroupMessage(gid, me, senderName, text)
            if (res.isFailure) _state.update { it.copy(error = res.exceptionOrNull()?.localizedMessage) }
        }
    }

    fun sendGroupImageUri(uri: Uri, senderName: String) {
        val me = authRepo.currentUser?.uid ?: return
        val gid = _state.value.activeGroupId.ifBlank { return }
        viewModelScope.launch {
            val dataUrl = withContext(Dispatchers.IO) { audio.encodeImageUriDataUrl(uri) } ?: return@launch
            groupRepo.sendGroupMessage(gid, me, senderName, "", kind = "img", mediaDataUrl = dataUrl)
        }
    }

    fun clearNotices() = _state.update { it.copy(error = null, message = null) }

    private fun ensureMediaLoaded(mid: String) {
        if (mid.isBlank() || _state.value.mediaCache.containsKey(mid)) return
        viewModelScope.launch {
            runCatching {
                FirebaseClient.ref("${FirebasePaths.CHAT_MEDIA}/$mid/d").get().await().getValue(String::class.java)
            }.getOrNull()?.let { dataUrl ->
                _state.update { it.copy(mediaCache = it.mediaCache + (mid to dataUrl)) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audio.stopRecording(discard = true)
        audio.stopPlayback()
    }
}
