package com.indxff.user.vm

import com.indxff.core.model.ChatIndexEntry
import com.indxff.core.model.ChatMessage
import com.indxff.core.model.ChatUser
import com.indxff.core.model.Group
import com.indxff.core.model.GroupMember
import com.indxff.core.model.GroupMsg
import com.indxff.core.model.JoinRequest

data class ChatAndGroupUiState(
    val myChats: List<ChatIndexEntry> = emptyList(),
    val peerProfiles: Map<String, ChatUser> = emptyMap(),
    val activePeerUid: String = "",
    val dmMessages: List<ChatMessage> = emptyList(),
    val peerTyping: Boolean = false,
    val peerBlocked: Boolean = false,
    val groups: List<Group> = emptyList(),
    val myGroupIds: Set<String> = emptySet(),
    val activeGroupId: String = "",
    val groupMessages: List<GroupMsg> = emptyList(),
    val groupMembers: List<GroupMember> = emptyList(),
    val groupRequests: List<JoinRequest> = emptyList(),
    val mediaCache: Map<String, String> = emptyMap(),
    val recordingVoice: Boolean = false,
    val playingMediaId: String? = null,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)
