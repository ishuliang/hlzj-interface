package com.hjk.init.hems.hemsinterface.domain.bo;



import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName KpExamItemCheckUrl.java
 * @Description TODO
 * @createTime 2024年03月13日 17:55:00
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class KpExamItemCheckUrl implements Serializable {

    private String examCheckFileUrl;

    private String examCheckFileName;

    private String examCheckFileType;
}
