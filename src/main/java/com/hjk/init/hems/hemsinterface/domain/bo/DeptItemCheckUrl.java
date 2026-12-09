package com.hjk.init.hems.hemsinterface.domain.bo;
import java.io.Serializable;
import lombok.Data;

@Data
public class DeptItemCheckUrl implements Serializable {

    private String deptCheckFileUrl;

    private String deptCheckFileType;

    private String deptCheckFileName;
}
