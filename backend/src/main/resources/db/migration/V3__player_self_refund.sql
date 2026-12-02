-- =============================================================================
-- V3: 玩家自助退款权限
--   背景：退款接口原先只认 order:refund（门店/客服），PLAYER 角色没有该权限，
--         导致玩家在订单详情点「申请退款」被 403 拦截。
--   方案：新增 order:refund:apply（只能退本人订单、只能全额、开场后不可退），
--         与门店的 order:refund（可指定金额、可部分退）区分开，
--         避免把「任意订单退款」的能力直接发给玩家角色。
-- =============================================================================
INSERT INTO sys_permission (parent_id, code, name, type, module, path, sort, deleted)
VALUES (30, 'order:refund:apply', '申请退款', 3, 'order', '/api/v1/orders/*/refund', 5, 0);

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
         JOIN sys_permission p ON p.code = 'order:refund:apply' AND p.deleted = 0
WHERE r.code = 'PLAYER'
  AND r.deleted = 0;
