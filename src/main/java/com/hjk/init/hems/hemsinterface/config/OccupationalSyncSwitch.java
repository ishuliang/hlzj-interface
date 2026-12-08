package com.hjk.init.hems.hemsinterface.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 职业健康（职业病）数据同步总开关。
 *
 * <p>对应配置项 {@code occupational.enabled}，默认关闭（false）。关闭时：
 * <ul>
 *     <li>定时字典同步任务直接跳过，不访问体软 wj 库；</li>
 *     <li>嵌入在现有分科数据同步流程中的体检人职业检数据同步（人员职业资料、电测听）直接跳过。</li>
 * </ul>
 * </p>
 *
 * <p>说明：本开关按“配置项 + 逻辑层运行时判断”两层生效。职业健康同步 Service 的 Bean 创建条件
 * 只保留 {@code spring.datasource.wj.enabled}（与 {@code SyncUserDict}/{@code SyncConclusionDict} 一致），
 * 避免把开关写进 {@code @ConditionalOnExpression} 后，开关关闭时 Bean 不存在导致 {@code @Resource} 注入失败。
 * 因此所有同步入口方法都必须先调用本类判断开关。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Slf4j
@Component
public class OccupationalSyncSwitch {

    /**
     * 职业健康（职业病）数据同步总开关；true=启用，false=关闭（默认）
     */
    @Value("${occupational.enabled:false}")
    private boolean enabled;

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 开关关闭时返回 true，便于调用方写成
     * {@code if (switch.isDisabled("xxx")) { return; }}。
     *
     * <p>日志用 debug 级别：该判断会被嵌入在每分钟执行的分科同步流程中，开关关闭时按批次输出
     * info 日志会污染生产日志。需要确认开关状态时请查配置项或开启 debug。</p>
     *
     * @param scene 业务场景描述，用于日志定位
     */
    public boolean isDisabled(String scene) {
        if (enabled) {
            return false;
        }
        log.debug("职业健康数据同步开关[occupational.enabled]未开启，跳过：{}", scene);
        return true;
    }
}
