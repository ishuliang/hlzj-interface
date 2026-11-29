package com.hjk.init.hems.hemsinterface.service.tianfangda.impl;


import com.alibaba.fastjson.TypeReference;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaApiProperties;
import com.hjk.init.hems.hemsinterface.domain.tr.QuestionnaireDict;
import com.hjk.init.hems.hemsinterface.domain.tr.QuestionnaireProblemChoiceDict;
import com.hjk.init.hems.hemsinterface.domain.tr.QuestionnaireProblemDict;
import com.hjk.init.hems.hemsinterface.domain.vo.QuestionnaireDictRspVO;
import com.hjk.init.hems.hemsinterface.domain.vo.QuestionnaireDictVO;
import com.hjk.init.hems.hemsinterface.mapper.tr.QuestionnaireDictMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.QuestionnaireProblemChoiceDictMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.QuestionnaireProblemDictMapper;
import com.hjk.init.hems.hemsinterface.service.tianfangda.QuestionnaireDictService;
import com.hjk.init.hems.hemsinterface.util.HttpRequestUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author zlp
 * @description
 * @since 2025/5/16
 */
@Slf4j
@Service("tianfangdaQuestionnaireDictService")
public class QuestionnaireDictServiceImpl implements QuestionnaireDictService {
    @Resource
    private HttpRequestUtil httpRequestUtil;
    @Resource
    private TianfangdaApiProperties tianfangdaApiProperties;
    @Resource
    private QuestionnaireDictMapper questionnaireDictMapper;

    @Resource
    private QuestionnaireProblemDictMapper questionnaireProblemDictMapper;

    @Resource
    private QuestionnaireProblemChoiceDictMapper questionnaireProblemChoiceDictMapper;

    @Override
    public void questionnaireDictSync() {
        int pageNum = 1;
        int pageSize = 100;
        do {
            ThirdApiResponse<QuestionnaireDictRspVO> resp = getQuestionnaireDict(pageNum, pageSize);
            if (resp == null || CollectionUtils.isEmpty(resp.getRsp().getRows())){
                break;
            }else {
                pageNum++;
            }
        }while (true);

    }

    private ThirdApiResponse<QuestionnaireDictRspVO> getQuestionnaireDict(Integer pageNum, Integer pageSize) {
        Map<String, Integer> param = new HashMap<>();
        param.put("pageNum", pageNum);
        param.put("pageSize", pageSize);
        ThirdApiResponse<QuestionnaireDictRspVO> response = null;
        try {
            String url = tianfangdaApiProperties.getApiHost() + ThirdConstant.API_DICT_QUESTION;
            response = httpRequestUtil.sendPost(url, param, new TypeReference<ThirdApiResponse<QuestionnaireDictRspVO>>(){}, "查询问卷", tianfangdaApiProperties.isIgnoreSslVerify());
            if (!Objects.equals(response.getCode(), 200)){
                throw new RuntimeException("查询问卷失败");
            }
        }catch (Exception e){
            log.info("查询问卷异常");
            throw new RuntimeException("查询问卷异常");
        }

        QuestionnaireDictRspVO rsp = response.getRsp();
        if (rsp == null || CollectionUtils.isEmpty(rsp.getRows())){
            log.info("问卷数据空");
            return null;
        }

        Map<Integer, List<QuestionnaireDictVO>> map = rsp.getRows().stream().collect(Collectors.groupingBy(QuestionnaireDictVO::getBookingId));
        //遍历
        for (Map.Entry<Integer, List<QuestionnaireDictVO>> entry : map.entrySet()) {
            Integer key = entry.getKey();
            List<QuestionnaireDictVO> value = entry.getValue();
            String bookingName = value.get(0).getBookingName();
            QuestionnaireDict questionnaireDict = new QuestionnaireDict();
            questionnaireDict.setThirdIdPro(key);
            QuestionnaireDict result = questionnaireDictMapper.selectOne(questionnaireDict);
            Date currentDate = new Date();
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String formattedDate = dateFormat.format(currentDate);
            Integer idPro;
            if (result == null) {
                questionnaireDict.setIsDescription(0);
                questionnaireDict.setIsState(1);
                questionnaireDict.setFirstTitle(bookingName);
                questionnaireDict.setCreateTime(formattedDate);
                questionnaireDict.setOperateTime(formattedDate);
                questionnaireDictMapper.insert(questionnaireDict);
                idPro = questionnaireDict.getIdPro();
            }else {
                idPro = result.getIdPro();
            }

            for (QuestionnaireDictVO dictVO : value) {
                QuestionnaireProblemDict problemDict = new QuestionnaireProblemDict();
                problemDict.setThirdIdSub(Integer.parseInt(dictVO.getQuestionId()));
                problemDict.setThirdIdPro(key);
                QuestionnaireProblemDict item = questionnaireProblemDictMapper.selectOne(problemDict);
                problemDict.setIdPro(idPro);
                Integer idSub = null;
                if (item == null) {
                    problemDict.setSubName(dictVO.getQuestionContent());
                    problemDict.setIsNecessary(1);
                    problemDict.setAnsType(Integer.parseInt(dictVO.getQuestionType()));
                    problemDict.setCreateTime(formattedDate);
                    problemDict.setOperateTime(formattedDate);
                    questionnaireProblemDictMapper.insert(problemDict);
                    idSub = problemDict.getIdSub();
                }else {
                    idSub = item.getIdSub();
                }
                List<String> options = dictVO.getOptions();
                for (String option : options) {
                    QuestionnaireProblemChoiceDict choiceDict = new QuestionnaireProblemChoiceDict();
                    choiceDict.setThirdIdSub(Integer.parseInt(dictVO.getQuestionId()));
                    choiceDict.setChoiceName(option);
                    QuestionnaireProblemChoiceDict target = questionnaireProblemChoiceDictMapper.selectOne(choiceDict);
                    choiceDict.setIdSub(idSub);
                    if (target == null) {
                        choiceDict.setIsDefault(0);
                        choiceDict.setIsSupplement(0);
                        choiceDict.setOperateTime(formattedDate);
                        questionnaireProblemChoiceDictMapper.insert(choiceDict);
                    }
                }
            }
        }
        return response;
    }
}
