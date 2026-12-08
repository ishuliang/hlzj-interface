package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName PushReportFailLog.java
 * @Description
 * CREATE TABLE [dbo].[PushReportFailLog](
 *     [Id] [int] IDENTITY(1,1) NOT NULL,
 *     [patientCode] [nvarchar(16)] NOT NULL,
 *     [failReason] [nvarchar](max) NOT NULL,
 *     -- 删除标记
 *     [deleted] [int] NOT NULL,
 *     [createTime] [datetime] NOT NULL,
 *  CONSTRAINT [PK_PushReportFailLog] PRIMARY KEY CLUSTERED
 * (
 *     [Id] ASC
 * )WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON) ON [PRIMARY]
 * ) ON [PRIMARY] TEXTIMAGE_ON [PRIMARY]
 *
 * -- 添加索引
 * CREATE NONCLUSTERED INDEX [IX_PushReportFailLog_patientCode] ON [dbo].[PushReportFailLog]
 * (
 *     [patientCode] ASC
 * )WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON) ON [PRIMARY]
 * GO
 *
 * -- 添加注释
 * EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'患者编码' , @level0type=N'SCHEMA',@level0name=N'dbo', @level1type=N'TABLE',@level1name=N'PushReportFailLog', @level2type=N'COLUMN',@level2name=N'patientCode'
 * GO
 * EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'失败原因' , @level0type=N'SCHEMA',@level0name=N'dbo', @level1type=N'TABLE',@level1name=N'PushReportFailLog', @level2type=N'COLUMN',@level2name=N'failReason'
 * GO
 * EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除标记' , @level0type=N'SCHEMA',@level0name=N'dbo', @level1type=N'TABLE',@level1name=N'PushReportFailLog', @level2type=N'COLUMN',@level2name=N'deleted'
 * GO
 * EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间' , @level0type=N'SCHEMA',@level0name=N'dbo', @level1type=N'TABLE',@level1name=N'PushReportFailLog', @level2type=N'COLUMN',@level2name=N'createTime'
 * GO
 * @createTime 2024年09月29日 13:10:00
 */
@Data
@Table(name = "PushReportFailLog")
public class PushReportFailLog {

    @Id
    @Column(name = "id", insertable = false)
    private Integer id;

    /**
     * 患者编码
     */
    @Column(name = "patientCode")
    private String patientCode;

    /**
     * 失败原因
     */
    @Column(name = "failReason")
    private String failReason;

    /**
     * 删除标记 1=已删除 0=未删除
     */
    @Column(name = "deleted")
    private Integer deleted;

    /**
     * 创建时间
     */
    @Column(name = "createTime")
    private String createTime;

}
