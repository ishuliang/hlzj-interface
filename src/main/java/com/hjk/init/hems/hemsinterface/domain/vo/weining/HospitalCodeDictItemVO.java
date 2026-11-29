package com.hjk.init.hems.hemsinterface.domain.vo.weining;

import lombok.Data;

import java.io.Serializable;

@Data
public class HospitalCodeDictItemVO implements Serializable {

    private static final long serialVersionUID = -5479383664886053689L;

    private String hospitalCode;

    private String hospitalName;

    private String state;

    private String sortNo;
}
