package com.hjk.init.hems.hemsinterface.service.donghua.impl;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.domain.tr.DictExamItem;
import com.hjk.init.hems.hemsinterface.domain.tr.DictFeeExam;
import com.hjk.init.hems.hemsinterface.domain.tr.DictFeeItem;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictExamItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictFeeExamMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictFeeItemMapper;
import com.hjk.init.hems.hemsinterface.service.SysConfigService;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import com.hjk.init.hems.hemsinterface.util.DonghuaDictKeyUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 东华字典项复用服务：收费项、检查项、收费项↔检查项关联的「查或建」。
 *
 * <p>身份键：</p>
 * <ul>
 *   <li>收费项：{@code DictFeeItem.InterfaceCode2 = normalize(原子收费项名)}，唯一范围 = 科室</li>
 *   <li>检查项：{@code DictExamItem.InterfaceCode2 = normalize(检查项名)}，唯一范围 = 科室</li>
 * </ul>
 *
 * <p>为什么不用编码：报文编码第一段是申请单号（每次不同），跨报告不可比；
 * 为什么不用组合名：组合名是 HIS 动态拼接的，同一组合每次名称可能不同。</p>
 *
 * <p>现有表不加唯一索引，这里用「应用层查重 + JVM 分段锁」保证同一实例内不会重复建行；
 * 多实例部署时并发窗口极小（同一体检人导入是串行的），配合 {@code INSERT} 失败回查兜底。</p>
 */
@Slf4j
@Service
public class DonghuaDictItemService {

    @Resource
    private DictFeeItemMapper dictFeeItemMapper;

    @Resource
    private DictExamItemMapper dictExamItemMapper;

    @Resource
    private DictFeeExamMapper dictFeeExamMapper;

    @Resource
    private SysConfigService sysConfigService;

    @Value("${hospital.operateName:}")
    private String operateName;

    @Value("${hospital.idOperate:}")
    private Integer operateId;

    /** 分段锁：key = 科室:类型:规范化名称 */
    private final ConcurrentHashMap<String, Object> locks = new ConcurrentHashMap<>();

    private Object lockOf(String key) {
        if (locks.size() > 20000) {
            locks.clear();
        }
        return locks.computeIfAbsent(key, k -> new Object());
    }

    // ---------------------------------------------------------------------
    // 收费项
    // ---------------------------------------------------------------------

    /**
     * 取或建原子收费项。
     *
     * @param departId     科室ID
     * @param atomName     原子收费项名（AI/规则拆出来的）
     * @param srcGroupName 报文原组合名（首次创建时写入 InterfaceCode3 留痕）
     * @param srcCode      报文收费项编码（首次创建时写入 InterfaceCode1 留痕）
     */
    public DictFeeItem getOrCreateFeeItem(Integer departId, String atomName, String srcGroupName, String srcCode) {
        String nameKey = DonghuaDictKeyUtil.normalizeName(atomName);
        if (StrUtil.isBlank(nameKey)) {
            return null;
        }
        synchronized (lockOf(departId + ":fee:" + nameKey)) {
            DictFeeItem item = findFeeByKey(departId, nameKey);
            if (item == null) {
                item = findFeeByName(departId, atomName.trim());
                if (item != null) {
                    // 命中历史行（InterfaceCode2 为空）：补写身份键
                    DictFeeItem patch = new DictFeeItem();
                    patch.setIdFeeItem(item.getIdFeeItem());
                    patch.setInterfaceCode2(StrUtil.maxLength(nameKey, 250));
                    if (StrUtil.isBlank(item.getInterfaceCode3())) {
                        patch.setInterfaceCode3(StrUtil.maxLength(srcGroupName, 250));
                    }
                    dictFeeItemMapper.updateByPrimaryKeySelective(patch);
                    item.setInterfaceCode2(nameKey);
                    return item;
                }
            }
            if (item != null) {
                return item;
            }
            DictFeeItem created = new DictFeeItem();
            created.setFeeItemName(atomName.trim());
            created.setIdDepart(departId);
            created.setBriefCode(safePinyin(atomName));
            created.setIdOperate(operateId);
            created.setOperateName(operateName);
            created.setOperateTime(DateUtil8.getNowTime_EN());
            created.setPrice(new BigDecimal("1.0"));
            created.setLimitDiscount("0");
            created.setIsConsum("0");
            created.setIsState("1");
            created.setInterfaceCode1(StrUtil.maxLength(srcCode, 250));
            created.setInterfaceCode2(StrUtil.maxLength(nameKey, 250));
            created.setInterfaceCode3(StrUtil.maxLength(srcGroupName, 250));
            dictFeeItemMapper.insertSelective(created);
            log.info("字典原子收费项新增：科室={}, 名称={}, 来源组合={}", departId, atomName, StrUtil.maxLength(srcGroupName, 60));
            if (created.getIdFeeItem() == null) {
                return findFeeByName(departId, atomName.trim());
            }
            return created;
        }
    }

    private DictFeeItem findFeeByKey(Integer departId, String nameKey) {
        Example example = new Example(DictFeeItem.class);
        example.createCriteria()
                .andEqualTo("idDepart", departId)
                .andEqualTo("interfaceCode2", nameKey);
        example.setOrderByClause("ID_FeeItem ASC");
        List<DictFeeItem> list = dictFeeItemMapper.selectByExample(example);
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    private DictFeeItem findFeeByName(Integer departId, String name) {
        Example example = new Example(DictFeeItem.class);
        example.createCriteria()
                .andEqualTo("idDepart", departId)
                .andEqualTo("feeItemName", name);
        example.setOrderByClause("ID_FeeItem ASC");
        List<DictFeeItem> list = dictFeeItemMapper.selectByExample(example);
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    // ---------------------------------------------------------------------
    // 检查项
    // ---------------------------------------------------------------------

    /**
     * 取或建检查项。
     *
     * @param departId     科室ID
     * @param detailName   检查项名（报文原始名，含 ★/*）
     * @param srcGroupName 报文原组合名（留痕）
     * @param srcCode      报文检查项编码（留痕）
     * @param departType   科室类型（LIS / PACS / 其它），用于默认基础模板
     * @param displayOrder 展示顺序（可为空）
     */
    public DictExamItem getOrCreateExamItem(Integer departId, String detailName, String srcGroupName,
                                            String srcCode, String departType, String displayOrder,
                                            String examItemValue) {
        String nameKey = DonghuaDictKeyUtil.normalizeName(detailName);
        if (StrUtil.isBlank(nameKey)) {
            return null;
        }
        synchronized (lockOf(departId + ":exam:" + nameKey)) {
            DictExamItem item = findExamByKey(departId, nameKey);
            if (item == null) {
                item = findExamByName(departId, detailName.trim());
                if (item != null) {
                    DictExamItem patch = new DictExamItem();
                    patch.setIdExamItem(item.getIdExamItem());
                    patch.setInterfaceCode2(StrUtil.maxLength(nameKey, 250));
                    if (StrUtil.isBlank(item.getInterfaceCode3())) {
                        patch.setInterfaceCode3(StrUtil.maxLength(srcGroupName, 250));
                    }
                    dictExamItemMapper.updateByPrimaryKeySelective(patch);
                    item.setInterfaceCode2(nameKey);
                    return item;
                }
            }
            if (item != null) {
                return item;
            }
            DictExamItem created = new DictExamItem();
            created.setExamItemName(detailName.trim());
            created.setIdDepart(departId);
            created.setBriefCode(safePinyin(detailName));
            created.setIsState("1");
            created.setIdOperate(operateId);
            created.setOperateName(operateName);
            created.setOperateTime(DateUtil8.getNowTime_EN());
            created.setValuetype(NumberUtil.isNumber(examItemValue) ? "2" : "1");
            created.setDisplayOrder(StrUtil.blankToDefault(displayOrder, null));
            created.setInterfaceCode1(StrUtil.maxLength(srcCode, 250));
            created.setInterfaceCode2(StrUtil.maxLength(nameKey, 250));
            created.setInterfaceCode3(StrUtil.maxLength(srcGroupName, 250));
            if ("LIS".equalsIgnoreCase(departType)) {
                String tpl = sysConfigService.getConfigValue("lisBasisTemplate");
                created.setBasisTemplate(StrUtil.isBlank(tpl) ? "${itemName}：${itemValue}${unit}" : tpl);
            } else {
                String tpl = sysConfigService.getConfigValue("pacsBasisTemplate");
                created.setBasisTemplate(StrUtil.isBlank(tpl) ? "${sourceSummary}" : tpl);
            }
            dictExamItemMapper.insertSelective(created);
            log.info("字典检查项新增：科室={}, 名称={}, 来源组合={}", departId, detailName, StrUtil.maxLength(srcGroupName, 60));
            if (created.getIdExamItem() == null) {
                return findExamByName(departId, detailName.trim());
            }
            return created;
        }
    }

    private DictExamItem findExamByKey(Integer departId, String nameKey) {
        Example example = new Example(DictExamItem.class);
        example.createCriteria()
                .andEqualTo("idDepart", departId)
                .andEqualTo("interfaceCode2", nameKey);
        example.setOrderByClause("ID_ExamItem ASC");
        List<DictExamItem> list = dictExamItemMapper.selectByExample(example);
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    private DictExamItem findExamByName(Integer departId, String name) {
        Example example = new Example(DictExamItem.class);
        example.createCriteria()
                .andEqualTo("idDepart", departId)
                .andEqualTo("examItemName", name);
        example.setOrderByClause("ID_ExamItem ASC");
        List<DictExamItem> list = dictExamItemMapper.selectByExample(example);
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    // ---------------------------------------------------------------------
    // 收费项 ↔ 检查项 关联
    // ---------------------------------------------------------------------

    /**
     * 确保关联存在（多对多：同一检查项可挂多个收费项）。
     */
    public void getOrCreateFeeExam(Integer idFeeItem, Integer idExamItem) {
        Example example = new Example(DictFeeExam.class);
        example.createCriteria()
                .andEqualTo("idFeeItem", idFeeItem)
                .andEqualTo("idExamItem", idExamItem);
        List<DictFeeExam> list = dictFeeExamMapper.selectByExample(example);
        if (list != null && !list.isEmpty()) {
            return;
        }
        DictFeeExam link = new DictFeeExam();
        link.setIdFeeItem(idFeeItem);
        link.setIdExamItem(idExamItem);
        link.setIdOperate(operateId);
        link.setOperateName(operateName);
        link.setOperateTime(DateUtil8.getNowTime_EN());
        dictFeeExamMapper.insertSelective(link);
    }

    private String safePinyin(String name) {
        try {
            return com.hjk.init.hems.hemsinterface.util.Py.codeOf(name);
        } catch (Exception e) {
            return null;
        }
    }
}
