package com.hjk.init.hems.hemsinterface.mapper.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 *    id bigint NOT NULL PRIMARY KEY IDENTITY(220000,1),
 *                                             conclusionName nvarchar(256) NOT NULL,
 *                                             creator int NOT NULL,
 *                                             createTime varchar(128) NOT NULL,
 *                                             updater int NULL,
 *                                             updateTime varchar(128) NULL,
 *                                             isDeleted tinyint DEFAULT 0 NOT NULL
 * @author ggBall
 * @version 1.0.0
 * @ClassName DictTempThirdConclusion.java
 * @Description 第三方结论临时字典表
 * @createTime 2024年05月30日 06:02:00
 */
@Data
@Table(name = "DictTempThirdConclusion")
public class DictTempThirdConclusion {

    @Id
    @Column(name = "id", insertable = false)
    private Integer id;

    /**
     * 结论名称
     */
    @Column(name = "conclusionName")
    private String conclusionName;

    /**
     * 创建人
     */
    @Column(name = "creator")
    private Integer creator;

    /**
     * 创建时间
     */
    @Column(name = "createTime")
    private String createTime;

    /**
     * 更新人
     */
    @Column(name = "updater")
    private Integer updater;

    /**
     * 更新时间
     */
    @Column(name = "updateTime")
    private String updateTime;

    /**
     * 是否删除 0未删除 1已删除
     */
    @Column(name = "isDeleted")
    private Integer isDeleted;

    /**
     * 是否是合并结论 1=是 0=否
     */
    @Column(name = "isMerge")
    private Integer isMerge;




}
