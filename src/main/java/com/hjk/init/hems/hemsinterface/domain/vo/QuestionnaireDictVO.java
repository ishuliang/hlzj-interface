package com.hjk.init.hems.hemsinterface.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-07 15:31
 */
@Data
public class QuestionnaireDictVO {

    //问卷id
    private Integer bookingId;

    //问卷名称
    private String bookingName;

    //问题id
    private String questionId;

    //问题内容
    private String questionContent;

    //问题类型 1-单选 2-多选 3-填空
    private String questionType;

    //选项
    private List<String> options;
}
