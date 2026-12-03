package com.jubensha.store.system.controller;

import com.jubensha.store.common.result.Result;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.common.annotation.CurrentUser;
import com.jubensha.store.common.security.LoginUser;
import com.jubensha.store.common.annotation.Idempotent;
import com.jubensha.store.common.annotation.OperLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.jubensha.store.marketing.enums.CouponType;
import com.jubensha.store.order.enums.OrderStatus;
import com.jubensha.store.order.enums.PayChannel;
import com.jubensha.store.script.enums.ScriptCategory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统管理接口：参数配置、操作日志、字典。
 */
@Tag(name = "系统管理", description = "系统配置、操作日志、枚举字典")
@RestController
@RequestMapping("/api/v1/system")
@RequiredArgsConstructor
public class SystemController {

    private final com.jubensha.store.system.service.SystemConfigService configService;
    private final com.jubensha.store.system.service.OperLogService operLogService;

    @Operation(summary = "配置列表", description = "权限 system:config；按 group 分组筛选")
    @GetMapping("/configs")
    @PreAuthorize("hasAuthority('system:config')")
    public Result<List<com.jubensha.store.system.vo.ConfigVO>> configs(
            @RequestParam(required = false) String group) {
        return Result.success(configService.list(group));
    }

    @Operation(summary = "批量保存配置", description = "权限 system:config；保存后自动失效缓存")
    @PutMapping("/configs")
    @PreAuthorize("hasAuthority('system:config')")
    @OperLog(module = "系统设置", operation = "保存系统配置")
    public Result<Integer> saveConfigs(@Valid @RequestBody com.jubensha.store.system.dto.ConfigSaveDTO dto) {
        return Result.success("保存成功", configService.save(dto));
    }

    @Operation(summary = "操作日志分页", description = "权限 system:log；支持 traceId 检索")
    @GetMapping("/logs")
    @PreAuthorize("hasAuthority('system:log')")
    public Result<PageResult<com.jubensha.store.system.vo.OperLogVO>> logs(
            @Valid com.jubensha.store.system.dto.OperLogQueryDTO query) {
        return Result.success(operLogService.page(query));
    }

    @Operation(summary = "联系方式", description = "门店与客服联系方式，取自系统配置")
    @GetMapping("/contact")
    public Result<com.jubensha.store.system.vo.ContactVO> contact() {
        com.jubensha.store.system.vo.ContactVO vo = new com.jubensha.store.system.vo.ContactVO();
        vo.setStoreName(configService.getString("contact.store.name", "谜局剧本杀"));
        vo.setStorePhone(configService.getString("contact.store.phone", "023-6688 1234"));
        vo.setStoreAddress(configService.getString("contact.store.address", "江北区观音桥步行街 8 号"));
        vo.setStoreHours(configService.getString("contact.store.hours", "10:00 - 次日 02:00"));
        vo.setServicePhone(configService.getString("contact.service.phone", "400-800-1234"));
        vo.setServiceWechat(configService.getString("contact.service.wechat", "miju_service"));
        vo.setServiceHours(configService.getString("contact.service.hours", "每日 10:00 - 22:00"));
        return Result.success(vo);
    }

    @Operation(summary = "枚举字典", description = "公开接口；前端下拉框与状态映射统一取此数据")
    @GetMapping("/enums")
    public Result<Map<String, Object>> enums() {
        Map<String, Object> dict = new LinkedHashMap<>();
        dict.put("scriptCategories", toOptions(java.util.Arrays.stream(ScriptCategory.values())
                .map(c -> Map.of("code", c.getCode(), "label", c.getLabel())).toList()));
        dict.put("orderStatuses", toOptions(java.util.Arrays.stream(OrderStatus.values())
                .map(c -> Map.of("code", c.getCode(), "label", c.getLabel())).toList()));
        dict.put("payChannels", toOptions(java.util.Arrays.stream(PayChannel.values())
                .map(c -> Map.of("code", c.getCode(), "label", c.getLabel())).toList()));
        dict.put("couponTypes", toOptions(java.util.Arrays.stream(CouponType.values())
                .map(c -> Map.of("code", c.getCode(), "label", c.getLabel())).toList()));
        dict.put("groupStatuses", toOptions(java.util.Arrays.stream(
                        com.jubensha.store.group.enums.GroupStatus.values())
                .map(c -> Map.of("code", c.getCode(), "label", c.getLabel())).toList()));
        dict.put("sessionStatuses", toOptions(java.util.Arrays.stream(
                        com.jubensha.store.session.enums.SessionStatus.values())
                .map(c -> Map.of("code", c.getCode(), "label", c.getLabel())).toList()));
        dict.put("dmLevels", toOptions(java.util.Arrays.stream(com.jubensha.store.dm.enums.DmLevel.values())
                .map(c -> Map.of("code", c.getCode(), "label", c.getLabel())).toList()));
        dict.put("dmWorkStatuses", toOptions(java.util.Arrays.stream(com.jubensha.store.dm.enums.DmWorkStatus.values())
                .map(c -> Map.of("code", c.getCode(), "label", c.getLabel())).toList()));
        dict.put("reviewStatuses", toOptions(java.util.Arrays.stream(
                        com.jubensha.store.community.enums.ReviewStatus.values())
                .map(c -> Map.of("code", c.getCode(), "label", c.getLabel())).toList()));
        dict.put("carpoolStatuses", toOptions(java.util.Arrays.stream(
                        com.jubensha.store.community.enums.CarpoolStatus.values())
                .map(c -> Map.of("code", c.getCode(), "label", c.getLabel())).toList()));
        dict.put("memberCouponStatuses", toOptions(java.util.Arrays.stream(
                        com.jubensha.store.marketing.enums.MemberCouponStatus.values())
                .map(c -> Map.of("code", c.getCode(), "label", c.getLabel())).toList()));
        dict.put("scriptStatuses", toOptions(java.util.Arrays.stream(
                        com.jubensha.store.script.enums.ScriptStatus.values())
                .map(c -> Map.of("code", c.getCode(), "label", c.getLabel())).toList()));
        return Result.success(dict);
    }

    private List<Map<String, String>> toOptions(List<Map<String, String>> list) {
        return list;
    }
}
