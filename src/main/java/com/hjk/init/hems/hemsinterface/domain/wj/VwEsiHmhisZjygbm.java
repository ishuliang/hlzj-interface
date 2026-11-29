package com.hjk.init.hems.hemsinterface.domain.wj;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Table;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName VwEsiHmhisZjygbm.java
 * @Description 第三方人员视图信息
 * @createTime 2024年05月29日 08:08:00
 */
@Table(name = "VW_ESI_HMHIS_ZJYGBM")
@Data
public class VwEsiHmhisZjygbm {

    /**
     * 人员编号
     */
    @Column(name = "YGBH00")
    private String ygbh00;

    /**
     * 人员姓名
     */
    @Column(name = "YGXM00")
    private String ygxm00;

    /**
     * 人员有效标志 有效标志, 0:无效 1:有效
     */
    @Column(name = "YXBZ00")
    private String yxbz00;
}
