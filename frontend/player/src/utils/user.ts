/**
 * 用户展示信息兼容层。
 *
 * 后端不同模块的 VO 对用户字段命名不统一：
 *   - 拼局成员 GroupMemberVO：nickname / avatar
 *   - 评论 ReviewVO、拼车 CarpoolPostVO：userNickname / userAvatar
 * 前端此前只读 nickname / avatar，导致社区与评论区的昵称、头像一直是兜底值。
 */

export interface UserLike {
  nickname?: string | null
  userNickname?: string | null
  avatar?: string | null
  userAvatar?: string | null
  userId?: number | null
  id?: number | null
}

export function userNameOf(user?: UserLike | null, fallback = '匿名玩家'): string {
  if (!user) return fallback
  const name = user.userNickname ?? user.nickname
  return (name && String(name).trim()) || fallback
}

export function userAvatarOf(user?: UserLike | null): string | null {
  if (!user) return null
  const avatar = user.userAvatar ?? user.avatar
  return avatar && String(avatar).trim() ? String(avatar) : null
}

/** 供 AvatarStack 使用的结构 */
export function toAvatarItem(user?: UserLike | null) {
  return {
    name: userNameOf(user),
    seed: user?.userId ?? user?.id ?? userNameOf(user),
    src: userAvatarOf(user)
  }
}
