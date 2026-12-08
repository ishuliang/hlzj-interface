CREATE TABLE IF NOT EXISTS PatientDeptItemCheckUrl (
    ID_PatientDeptItemCheckUrl BIGINT NOT NULL AUTO_INCREMENT,
    ID_PatientDepart INT NOT NULL,
    DeptCheckFileUrl TEXT NOT NULL COMMENT '科室结果文件链接',
    DeptCheckFileType VARCHAR(64) COMMENT '科室结果文件类型',
    DeptCheckFileName VARCHAR(255) COMMENT '科室结果文件名称',
    PRIMARY KEY (ID_PatientDeptItemCheckUrl),
    KEY idx_check_url_patient_depart (ID_PatientDepart),
    CONSTRAINT fk_check_url_patient_depart FOREIGN KEY (ID_PatientDepart)
        REFERENCES vocapatientdepart (ID_PatientDepart)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
