package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * @author zlp
 * @description
 * @since 2025/6/12
 */
@Data
@Table(name = "PrintTemplateConfig")
public class PrintTemplateConfig {
    @Id
    @Column(name = "Id", insertable = false)
    private Integer id;
    @Column(name = "reportType")
    private String reportType;
    @Column(name = "reportName")
    private String reportName;
    @Column(name = "reportSn")
    private String reportSn;
    @Column(name = "itemSn")
    private String itemSn;
    @Column(name = "itemName")
    private String itemName;
    @Column(name = "itemId")
    private String itemId;
}
