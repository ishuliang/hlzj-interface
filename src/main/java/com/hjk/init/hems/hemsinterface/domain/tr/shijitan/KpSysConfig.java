package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;



import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;

@Table(name = "SysConfig")
public class KpSysConfig {
    @Id
    @Column(name = "ID_Config")
    private Integer idConfig;

    @Column(name = "ConfigName")
    private String configName;

    @Column(name = "ConfigKey")
    private String configKey;

    @Column(name = "configValue")
    private String configValue;

    @Column(name = "CreateBy")
    private Integer createBy;

    @Column(name = "GmtCreate")
    private String gmtCreate;

    @Column(name = "UpdateBy")
    private Integer updateBy;

    @Column(name = "GmtUpdate")
    private String gmtUpdate;

    @Column(name = "Note")
    private String note;

    /**
     * @return ID_KeyValue
     */
    public Integer getIdConfig() {
        return idConfig;
    }

    /**
     * @param idConfig
     */
    public void setIdConfig(Integer idConfig) {
        this.idConfig = idConfig;
    }

    /**
     * @return KeyValueName
     */
    public String getConfigName() {
        return configName;
    }

    /**
     * @param configName
     */
    public void setConfigName(String configName) {
        this.configName = configName == null ? null : configName.trim();
    }

    /**
     * @return ValueName
     */
    public String getConfigKey() {
        return configKey;
    }

    /**
     * @param configKey
     */
    public void setConfigKey(String configKey) {
        this.configKey = configKey == null ? null : configKey.trim();
    }

    /**
     * @return ModularCode
     */
    public String getConfigValue() {
        return configValue;
    }

    /**
     * @param configValue
     */
    public void setConfigValue(String configValue) {
        this.configValue = configValue == null ? null : configValue.trim();
    }

    /**
     * @return ID_Operate
     */
    public Integer getCreateBy() {
        return createBy;
    }

    /**
     * @param createBy
     */
    public void setCreateBy(Integer createBy) {
        this.createBy = createBy;
    }

    /**
     * @return OperateName
     */
    public String getGmtUpdate() {
        return gmtUpdate;
    }

    /**
     * @param gmtUpdate
     */
    public void setGmtUpdate(String gmtUpdate) {
        this.gmtUpdate = gmtUpdate == null ? null : gmtUpdate.trim();
    }

    /**
     * @return GmtCreate
     */
    public String getGmtCreate() {
        return gmtCreate;
    }

    /**
     * @param gmtCreate
     */
    public void setGmtCreate(String gmtCreate) {
        this.gmtCreate = gmtCreate == null ? null : gmtCreate.trim();
    }

    public Integer getUpdateBy() {
        return updateBy;
    }

    public void setUpdateBy(Integer updateBy) {
        this.updateBy = updateBy;
    }

    /**
     * @return Note
     */
    public String getNote() {
        return note;
    }

    /**
     * @param note
     */
    public void setNote(String note) {
        this.note = note == null ? null : note.trim();
    }
}
