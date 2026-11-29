package com.hjk.init.hems.hemsinterface.service.donghua.ai;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 拆分出的一个原子收费项：名称 + 归属到它的明细（报文原始明细名）。
 *
 * <p>合管项目下，同一个明细可能出现在多个 {@code FeeSplitAtom} 里。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FeeSplitAtom {

    /** 原子收费项名（如「肝功」） */
    private String name;

    /** 归属到该原子项的明细（报文原始名，含 ★/*） */
    private List<String> items = new ArrayList<>();

    /** 顺序（从 0 开始） */
    private int sortNo;
}
