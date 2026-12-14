package ts.fortitalk.engine.permission

import ts.fortitalk.engine.model.ChannelId
import ts.fortitalk.engine.model.MemberId

enum class Perm { MOVE, KICK, BAN, EDIT_CHANNEL, CREATE_CHANNEL, UPLOAD, DELETE_FILE, MANAGE_GROUPS }

@JvmInline value class Permissions(private val perms: Set<Perm>) {
    fun canMove(): Boolean = Perm.MOVE in perms
    fun canKick(): Boolean = Perm.KICK in perms
    fun canBan(): Boolean = Perm.BAN in perms
    fun canEditChannel(id: ChannelId): Boolean = Perm.EDIT_CHANNEL in perms
    fun canCreateChannel(parent: ChannelId): Boolean = Perm.CREATE_CHANNEL in perms
    fun canUploadTo(id: ChannelId): Boolean = Perm.UPLOAD in perms
    fun canDeleteFile(id: ChannelId): Boolean = Perm.DELETE_FILE in perms
    fun canManageGroups(): Boolean = Perm.MANAGE_GROUPS in perms
}