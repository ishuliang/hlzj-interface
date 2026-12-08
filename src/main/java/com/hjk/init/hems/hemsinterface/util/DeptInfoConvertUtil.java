package com.hjk.init.hems.hemsinterface.util;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.CollectionUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 处理deptInfos节点下非LIS类的科室小结（summary）和检查项的名称（examItemName）以及检查项的结果（examItemValue）
 * 2、将科室下所有检查项的小结（examItemSummary）进行拼接赋给summary，以换行符（\n）的形式。如果examItemSummary的值为"无"、"常年运动"、"常年老动"、"一般情况好"、"未见明显异常"、"职员"、"本科"、"未查"、"-"、包含"正常"或为数字等这类的无需进行拼接。如果examItemSummary有\r\n这种符号将其去掉
 * 3、examItemValue的值目前是空的，将检查所见（examItemView）的值赋给examItemValue，如果examItemView中包含\r\n这种符号去掉，examItemValue也是如此
 * 4、检查项名称（examItemName）如果为"超声"，将其值改为收费项名称（feeItemName）+'超声'，其中收费项名称只取部位，例如feeItemName为"上腹部彩超（空腹）"，examItemName为"上腹部超声"。这种数据一般deptName为"超声"
 * 5、检查项名称（examItemName）如果为"CT"，将其值改为收费项名称（feeItemName）+'CT'，其中收费项名称只取部位，例如feeItemName为"胸部CT平扫"，examItemName则为"胸部CT"。这种数据一般deptName为"CT"
 * 6、以上所述只针对科室类型（departType）为非检验（LIS）类的
 */
public class DeptInfoConvertUtil {

    public static void resetNonLisDeptData(DeptInfoRequest deptInfo) {
        if ("LIS".equals(deptInfo.getDepartType())) {
            return;
        }
        StringBuilder summary = new StringBuilder();
        List<FeeItemInfoRequest> feeItemInfos = deptInfo.getFeeItemInfos();
        if (CollectionUtils.isEmpty(feeItemInfos)) {
            return;
        }
        Set<String> summarySet = new HashSet<>();
        for (FeeItemInfoRequest feeItemInfo : feeItemInfos) {
            if (StrUtil.isNotBlank(feeItemInfo.getSummary())) {
                String feeItemSummary = feeItemInfo.getSummary();
                feeItemSummary = feeItemSummary.replace("\r\n", "\n");
                feeItemInfo.setSummary(feeItemSummary);
                if (!summarySet.contains(feeItemSummary)) {
                    summarySet.add(feeItemSummary);
                }
            }
            List<ExamItemInfoRequest> examItemInfos = feeItemInfo.getExamItemInfos();
            if (CollectionUtils.isEmpty(examItemInfos)) {
                continue;
            }
            for (ExamItemInfoRequest examItemInfo : examItemInfos) {
                //科室下所有检查项的小结（examItemSummary）进行拼接赋给summary
                if (StringUtils.isNotEmpty(examItemInfo.getExamItemSummary())
                        || examItemInfo.getExamItemName().contains("补充意见")
                        || examItemInfo.getExamItemName().contains("诊断")) {
                    //如果检查项是心电图，将检查所见作为小结
                    if ("心电图".equals(examItemInfo.getExamItemName())
                            || "既往史".equals(examItemInfo.getExamItemName())) {
                        examItemInfo.setExamItemSummary(examItemInfo.getExamItemView().replaceAll("\\\\r\\\\n", ""));
                    } else if (examItemInfo.getExamItemName().contains("补充意见") || examItemInfo.getExamItemName().contains("诊断")) {
                        examItemInfo.setExamItemSummary(examItemInfo.getExamItemValue().replaceAll("\\\\r\\\\n",""));
                    } else {
                        examItemInfo.setExamItemSummary(examItemInfo.getExamItemSummary().replaceAll("\\\\r\\\\n", ""));
                    }
                }
                //examItemValue 处理
                if (StringUtils.isNotEmpty(examItemInfo.getExamItemValue())) {
                    examItemInfo.setExamItemValue(examItemInfo.getExamItemValue().replaceAll("\\\\r\\\\n", "\n"));
                }
                if (StringUtils.isNotEmpty(examItemInfo.getExamItemView())) {
                    examItemInfo.setExamItemView(examItemInfo.getExamItemView().replaceAll("\\\\r\\\\n", "\n"));
                }
                if (StringUtils.isEmpty(examItemInfo.getExamItemValue()) && StringUtils.isNotEmpty(examItemInfo.getExamItemView())) {
                    examItemInfo.setExamItemValue(examItemInfo.getExamItemView());
                }
            }
        }
        for (String item : summarySet) {
            summary.append(item).append("\n");
        }
        if (summary.toString().endsWith("\n")) {
            deptInfo.setSummary(summary.substring(0, summary.length() - 1));
        } else {
            deptInfo.setSummary(summary.toString());
        }
    }

    private static String getPart(String feeItemName) {
        if (feeItemName.contains("部")) {
            return feeItemName.substring(0, feeItemName.indexOf("部")) + "部";
        }
        if (feeItemName.contains("彩超")) {
            return feeItemName.substring(0, feeItemName.indexOf("彩超"));
        }
        return feeItemName;
    }

    public static void main(String[] args) {
//        System.out.println(getPart("上腹部彩超（空腹）"));
//        System.out.println(getPart("胸部CT平扫"));
//        System.out.println(getPart("颈动脉彩超"));
//        System.out.println(getPart("CT平扫检查"));

        String json = "[\n" +
                "  {\n" +
                "    \"departType\": \"\",\n" +
                "    \"deptCode\": \"K71\",\n" +
                "    \"deptId\": \"K71\",\n" +
                "    \"deptName\": \"C13呼气试验\",\n" +
                "    \"summary\": \"\",\n" +
                "    \"summaryTime\": \"\",\n" +
                "    \"state\": \"1\",\n" +
                "    \"feeItemInfos\": [\n" +
                "      {\n" +
                "        \"feeItemCode\": \"40401\",\n" +
                "        \"feeItemId\": \"40401\",\n" +
                "        \"feeItemName\": \"C13呼气试验（空腹）\",\n" +
                "        \"gender\": \"2\",\n" +
                "        \"isState\": \"1\",\n" +
                "        \"sortNo\": \"1\",\n" +
                "        \"describe\": \"\",\n" +
                "        \"examItemInfos\": [\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100035\",\n" +
                "            \"examItemId\": \"90230\",\n" +
                "            \"examItemName\": \"13碳呼气试验\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"碳13-幽门螺杆菌检测尿素呼气试验,阴性-Δ(‰):1.3‰（参考范围：Δ(‰):<4‰）\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"碳13-幽门螺杆菌检测尿素呼气试验,阴性-Δ(‰):1.3‰（参考范围：Δ(‰):<4‰）\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"李英杰\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 10:01:00\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"李英杰\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          }\n" +
                "        ]\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"departType\": \"\",\n" +
                "    \"deptCode\": \"K101\",\n" +
                "    \"deptId\": \"K101\",\n" +
                "    \"deptName\": \"妇科门诊\",\n" +
                "    \"summary\": \"\",\n" +
                "    \"summaryTime\": \"\",\n" +
                "    \"state\": \"1\",\n" +
                "    \"feeItemInfos\": [\n" +
                "      {\n" +
                "        \"feeItemCode\": \"J0216\",\n" +
                "        \"feeItemId\": \"J0216\",\n" +
                "        \"feeItemName\": \"液基薄层细胞学技术\",\n" +
                "        \"gender\": \"2\",\n" +
                "        \"isState\": \"1\",\n" +
                "        \"sortNo\": \"2\",\n" +
                "        \"describe\": \"\",\n" +
                "        \"examItemInfos\": [\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100038\",\n" +
                "            \"examItemId\": \"98472\",\n" +
                "            \"examItemName\": \"标本满意度\",\n" +
                "            \"examItemValue\": \"满意\",\n" +
                "            \"examItemSummary\": \"\",\n" +
                "            \"unit\": null,\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": \"\",\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"王建丽\",\n" +
                "            \"examItemOperateTime\": \"2025-03-21 16:05:09\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"王建丽\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100038\",\n" +
                "            \"examItemId\": \"98475\",\n" +
                "            \"examItemName\": \"补充意见1\",\n" +
                "            \"examItemValue\": \"建议HPV检测。\",\n" +
                "            \"examItemSummary\": \"\",\n" +
                "            \"unit\": null,\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": \"\",\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"王建丽\",\n" +
                "            \"examItemOperateTime\": \"2025-03-21 16:05:09\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"王建丽\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100038\",\n" +
                "            \"examItemId\": \"98476\",\n" +
                "            \"examItemName\": \"补充意见2\",\n" +
                "            \"examItemValue\": \"无\",\n" +
                "            \"examItemSummary\": \"\",\n" +
                "            \"unit\": null,\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": \"\",\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"王建丽\",\n" +
                "            \"examItemOperateTime\": \"2025-03-21 16:05:09\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"王建丽\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100038\",\n" +
                "            \"examItemId\": \"98478\",\n" +
                "            \"examItemName\": \"滴虫感染\",\n" +
                "            \"examItemValue\": \"无\",\n" +
                "            \"examItemSummary\": \"\",\n" +
                "            \"unit\": null,\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": \"\",\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"王建丽\",\n" +
                "            \"examItemOperateTime\": \"2025-03-21 16:05:09\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"王建丽\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100038\",\n" +
                "            \"examItemId\": \"98490\",\n" +
                "            \"examItemName\": \"化生细胞\",\n" +
                "            \"examItemValue\": \"有\",\n" +
                "            \"examItemSummary\": \"\",\n" +
                "            \"unit\": null,\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": \"\",\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"王建丽\",\n" +
                "            \"examItemOperateTime\": \"2025-03-21 16:05:09\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"王建丽\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100038\",\n" +
                "            \"examItemId\": \"98495\",\n" +
                "            \"examItemName\": \"颈管细胞\",\n" +
                "            \"examItemValue\": \"有\",\n" +
                "            \"examItemSummary\": \"\",\n" +
                "            \"unit\": null,\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": \"\",\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"王建丽\",\n" +
                "            \"examItemOperateTime\": \"2025-03-21 16:05:09\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"王建丽\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100038\",\n" +
                "            \"examItemId\": \"98496\",\n" +
                "            \"examItemName\": \"巨细胞病毒\",\n" +
                "            \"examItemValue\": \"无\",\n" +
                "            \"examItemSummary\": \"\",\n" +
                "            \"unit\": null,\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": \"\",\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"王建丽\",\n" +
                "            \"examItemOperateTime\": \"2025-03-21 16:05:09\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"王建丽\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100038\",\n" +
                "            \"examItemId\": \"98503\",\n" +
                "            \"examItemName\": \"鳞状细胞数量\",\n" +
                "            \"examItemValue\": \">40%\",\n" +
                "            \"examItemSummary\": \"\",\n" +
                "            \"unit\": null,\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": \"\",\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"王建丽\",\n" +
                "            \"examItemOperateTime\": \"2025-03-21 16:05:09\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"王建丽\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100038\",\n" +
                "            \"examItemId\": \"98506\",\n" +
                "            \"examItemName\": \"霉菌感染\",\n" +
                "            \"examItemValue\": \"无\",\n" +
                "            \"examItemSummary\": \"\",\n" +
                "            \"unit\": null,\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": \"\",\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"王建丽\",\n" +
                "            \"examItemOperateTime\": \"2025-03-21 16:05:09\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"王建丽\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100038\",\n" +
                "            \"examItemId\": \"98513\",\n" +
                "            \"examItemName\": \"疱疹感染\",\n" +
                "            \"examItemValue\": \"无\",\n" +
                "            \"examItemSummary\": \"\",\n" +
                "            \"unit\": null,\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": \"\",\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"王建丽\",\n" +
                "            \"examItemOperateTime\": \"2025-03-21 16:05:09\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"王建丽\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100038\",\n" +
                "            \"examItemId\": \"98563\",\n" +
                "            \"examItemName\": \"诊断\",\n" +
                "            \"examItemValue\": \"非典型鳞状细胞,不能明确意义\",\n" +
                "            \"examItemSummary\": \"\",\n" +
                "            \"unit\": null,\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": \"\",\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"王建丽\",\n" +
                "            \"examItemOperateTime\": \"2025-03-21 16:05:09\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"王建丽\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          }\n" +
                "        ]\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"departType\": \"\",\n" +
                "    \"deptCode\": \"K2\",\n" +
                "    \"deptId\": \"K2\",\n" +
                "    \"deptName\": \"一般检查\",\n" +
                "    \"summary\": \"\",\n" +
                "    \"summaryTime\": \"\",\n" +
                "    \"state\": \"1\",\n" +
                "    \"feeItemInfos\": [\n" +
                "      {\n" +
                "        \"feeItemCode\": \"10001\",\n" +
                "        \"feeItemId\": \"10001\",\n" +
                "        \"feeItemName\": \"体格检查\",\n" +
                "        \"gender\": \"2\",\n" +
                "        \"isState\": \"1\",\n" +
                "        \"sortNo\": \"3\",\n" +
                "        \"describe\": \"\",\n" +
                "        \"examItemInfos\": [\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000001\",\n" +
                "            \"examItemId\": \"90002\",\n" +
                "            \"examItemName\": \"收缩压\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"104\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"104\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0047\",\n" +
                "            \"examItemOperateName\": \"汤霞\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:20:00\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"汤霞\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000001\",\n" +
                "            \"examItemId\": \"90003\",\n" +
                "            \"examItemName\": \"舒张压\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"67\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"67\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0047\",\n" +
                "            \"examItemOperateName\": \"汤霞\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:20:00\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"汤霞\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000001\",\n" +
                "            \"examItemId\": \"90004\",\n" +
                "            \"examItemName\": \"身高\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"161.3\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"161.3\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0047\",\n" +
                "            \"examItemOperateName\": \"汤霞\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:20:00\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"汤霞\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000001\",\n" +
                "            \"examItemId\": \"90005\",\n" +
                "            \"examItemName\": \"体重\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"58.4\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"58.4\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0047\",\n" +
                "            \"examItemOperateName\": \"汤霞\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:20:00\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"汤霞\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000001\",\n" +
                "            \"examItemId\": \"90006\",\n" +
                "            \"examItemName\": \"体重指数\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"22.4\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"22.4\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0047\",\n" +
                "            \"examItemOperateName\": \"汤霞\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:20:00\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"汤霞\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000001\",\n" +
                "            \"examItemId\": \"97278\",\n" +
                "            \"examItemName\": \"脉搏\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"76\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"76\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0047\",\n" +
                "            \"examItemOperateName\": \"汤霞\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:20:00\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"汤霞\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          }\n" +
                "        ]\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"departType\": \"\",\n" +
                "    \"deptCode\": \"K3\",\n" +
                "    \"deptId\": \"K3\",\n" +
                "    \"deptName\": \"内科检查\",\n" +
                "    \"summary\": \"\",\n" +
                "    \"summaryTime\": \"\",\n" +
                "    \"state\": \"1\",\n" +
                "    \"feeItemInfos\": [\n" +
                "      {\n" +
                "        \"feeItemCode\": \"10003\",\n" +
                "        \"feeItemId\": \"10003\",\n" +
                "        \"feeItemName\": \"内科检查\",\n" +
                "        \"gender\": \"2\",\n" +
                "        \"isState\": \"1\",\n" +
                "        \"sortNo\": \"4\",\n" +
                "        \"describe\": \"\",\n" +
                "        \"examItemInfos\": [\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"90012\",\n" +
                "            \"examItemName\": \"心率\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"心率正常\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"心率正常\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"90013\",\n" +
                "            \"examItemName\": \"心律\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"心律规整，心音有力\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"心律规整，心音有力\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"97607\",\n" +
                "            \"examItemName\": \"既往史\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"无\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"无\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"98572\",\n" +
                "            \"examItemName\": \"药物过敏史\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"无\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"无\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"G0017\",\n" +
                "            \"examItemName\": \"腹部\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"全腹未见异常\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"全腹未见异常\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"QLXZ18\",\n" +
                "            \"examItemName\": \"烟酒嗜好\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"不吸烟，不饮酒\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"不吸烟，不饮酒\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"QLXZ19\",\n" +
                "            \"examItemName\": \"体育运动\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"常年运动\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"常年运动\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"QLXZ20\",\n" +
                "            \"examItemName\": \"家务劳动\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"常年劳动\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"常年劳动\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"QLXZ21\",\n" +
                "            \"examItemName\": \"是否怀孕\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"否\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"否\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"QLXZ22\",\n" +
                "            \"examItemName\": \"肺呼吸音\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"双肺呼吸音清，未闻及干湿性啰音\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"双肺呼吸音清，未闻及干湿性啰音\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"QLXZ23\",\n" +
                "            \"examItemName\": \"心脏杂音\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"各瓣膜听诊区未闻及病理性杂音\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"各瓣膜听诊区未闻及病理性杂音\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"QLXZ24\",\n" +
                "            \"examItemName\": \"一般情况\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"一般情况好\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"一般情况好\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"QLXZ25\",\n" +
                "            \"examItemName\": \"胸廓\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"未见明显异常\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"未见明显异常\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"QLXZ32\",\n" +
                "            \"examItemName\": \"职业\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"职员\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"职员\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000002\",\n" +
                "            \"examItemId\": \"QLXZ33\",\n" +
                "            \"examItemName\": \"文化程度\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"本科\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"本科\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"NK002\",\n" +
                "            \"examItemOperateName\": \"孙明慧\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:22:35\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"孙明慧\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          }\n" +
                "        ]\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"departType\": \"\",\n" +
                "    \"deptCode\": \"K9\",\n" +
                "    \"deptId\": \"K9\",\n" +
                "    \"deptName\": \"妇科检查\",\n" +
                "    \"summary\": \"\",\n" +
                "    \"summaryTime\": \"\",\n" +
                "    \"state\": \"1\",\n" +
                "    \"feeItemInfos\": [\n" +
                "      {\n" +
                "        \"feeItemCode\": \"10019\",\n" +
                "        \"feeItemId\": \"10019\",\n" +
                "        \"feeItemName\": \"妇科检查\",\n" +
                "        \"gender\": \"2\",\n" +
                "        \"isState\": \"1\",\n" +
                "        \"sortNo\": \"5\",\n" +
                "        \"describe\": \"\",\n" +
                "        \"examItemInfos\": [\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000007\",\n" +
                "            \"examItemId\": \"90059\",\n" +
                "            \"examItemName\": \"外阴\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"未见明显异常\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"未见明显异常\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0005\",\n" +
                "            \"examItemOperateName\": \"付伟\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 10:36:12\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"付伟\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000007\",\n" +
                "            \"examItemId\": \"90060\",\n" +
                "            \"examItemName\": \"阴道\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"未见明显异常\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"未见明显异常\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0005\",\n" +
                "            \"examItemOperateName\": \"付伟\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 10:36:12\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"付伟\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000007\",\n" +
                "            \"examItemId\": \"90061\",\n" +
                "            \"examItemName\": \"宫颈\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"光滑，触血（+）\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"光滑，触血（+）\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0005\",\n" +
                "            \"examItemOperateName\": \"付伟\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 10:36:12\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"付伟\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000007\",\n" +
                "            \"examItemId\": \"90062\",\n" +
                "            \"examItemName\": \"子宫\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"未查\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"未查\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0005\",\n" +
                "            \"examItemOperateName\": \"付伟\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 10:36:12\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"付伟\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000007\",\n" +
                "            \"examItemId\": \"90063\",\n" +
                "            \"examItemName\": \"附件\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"未查\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"未查\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0005\",\n" +
                "            \"examItemOperateName\": \"付伟\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 10:36:12\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"付伟\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000007\",\n" +
                "            \"examItemId\": \"98442\",\n" +
                "            \"examItemName\": \"既往史(妇)\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"无\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"无\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0005\",\n" +
                "            \"examItemOperateName\": \"付伟\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 10:36:12\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"付伟\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000007\",\n" +
                "            \"examItemId\": \"QLXZ06\",\n" +
                "            \"examItemName\": \"分泌物\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"未见明显异常\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"未见明显异常\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0005\",\n" +
                "            \"examItemOperateName\": \"付伟\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 10:36:12\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"付伟\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000007\",\n" +
                "            \"examItemId\": \"QLXZ07\",\n" +
                "            \"examItemName\": \"月经及婚育史\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"停经2年；\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"停经2年；\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0005\",\n" +
                "            \"examItemOperateName\": \"付伟\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 10:36:12\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"付伟\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          },\n" +
                "          {\n" +
                "            \"rptItemCode\": \"000007\",\n" +
                "            \"examItemId\": \"QLXZ12\",\n" +
                "            \"examItemName\": \"检查结论\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"随诊\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"随诊\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0005\",\n" +
                "            \"examItemOperateName\": \"付伟\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 10:36:12\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"付伟\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          }\n" +
                "        ]\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"departType\": \"PACS\",\n" +
                "    \"deptCode\": \"K11\",\n" +
                "    \"deptId\": \"K11\",\n" +
                "    \"deptName\": \"心电图\",\n" +
                "    \"summary\": \"\",\n" +
                "    \"summaryTime\": \"\",\n" +
                "    \"state\": \"1\",\n" +
                "    \"feeItemInfos\": [\n" +
                "      {\n" +
                "        \"feeItemCode\": \"40403\",\n" +
                "        \"feeItemId\": \"40403\",\n" +
                "        \"feeItemName\": \"心电图\",\n" +
                "        \"gender\": \"2\",\n" +
                "        \"isState\": \"1\",\n" +
                "        \"sortNo\": \"16\",\n" +
                "        \"describe\": \"\",\n" +
                "        \"examItemInfos\": [\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100321\",\n" +
                "            \"examItemId\": \"97017\",\n" +
                "            \"examItemName\": \"心电图\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"大致正常范围心电图；\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"大致正常范围心电图；\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U1334\",\n" +
                "            \"examItemOperateName\": \"王梦莹\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 10:40:27\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"王梦莹\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": [\n" +
                "              {\n" +
                "                \"examCheckFileUrl\": \"http://192.168.1.237:8001\\\\wwwroot\\\\uploads\\\\images\\\\6395eda7-8658-4670-97db-fcd70430c277.jpg\",\n" +
                "                \"examCheckFileType\": \"1\",\n" +
                "                \"examCheckFileName\": \"\"\n" +
                "              }\n" +
                "            ]\n" +
                "          }\n" +
                "        ]\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"departType\": \"PACS\",\n" +
                "    \"deptCode\": \"K12\",\n" +
                "    \"deptId\": \"K12\",\n" +
                "    \"deptName\": \"超声\",\n" +
                "    \"summary\": \"\",\n" +
                "    \"summaryTime\": \"\",\n" +
                "    \"state\": \"1\",\n" +
                "    \"feeItemInfos\": [\n" +
                "      {\n" +
                "        \"feeItemCode\": \"40411\",\n" +
                "        \"feeItemId\": \"40411\",\n" +
                "        \"feeItemName\": \"上腹部彩超（空腹）\",\n" +
                "        \"gender\": \"2\",\n" +
                "        \"isState\": \"1\",\n" +
                "        \"sortNo\": \"17\",\n" +
                "        \"describe\": \"\",\n" +
                "        \"examItemInfos\": [\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100344\",\n" +
                "            \"examItemId\": \"97013\",\n" +
                "            \"examItemName\": \"超声\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"肝囊肿（多发）\\r\\n气体干扰，各脏器显示欠清晰，建议必要时进一步检查\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"肝脏左叶厚：正常;肝脏右叶厚：正常;肝脏形态：规整;肝实质回声：肝内探及多个囊性暗区，大者约2.0*1.3cm，边界清，内透声可，后方伴增强效应;肝内胆道：无扩张;CBD：正常无扩张;PV：无扩张。\\r\\n胆囊大小：正常;形态：规则;胆囊壁：不厚;腔内：透声好。\\r\\n胰腺头体尾厚度：正常;回声：均匀;主胰管：无扩张。\\r\\n脾厚：正常;回声：均匀。\\r\\n左肾大小：正常;右肾大小：正常;形态：规则;实质结构回声：正常;集合系统回声：无扩张分离。\\r\\n气体干扰，各脏器显示欠清晰，大致观察。\\r\\n\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"李晓梅\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:55:27\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"李晓梅\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": [\n" +
                "              {\n" +
                "                \"examCheckFileUrl\": \"http://192.168.1.237:8001\\\\wwwroot\\\\MDK\\\\ItemImages\\\\2025032012\\\\c0e3eae6-3e70-410b-9d60-f349c5570bdd_1.jpg\",\n" +
                "                \"examCheckFileType\": \"1\",\n" +
                "                \"examCheckFileName\": \"\"\n" +
                "              }\n" +
                "            ]\n" +
                "          }\n" +
                "        ]\n" +
                "      },\n" +
                "      {\n" +
                "        \"feeItemCode\": \"40410\",\n" +
                "        \"feeItemId\": \"40410\",\n" +
                "        \"feeItemName\": \"甲状腺彩超\",\n" +
                "        \"gender\": \"2\",\n" +
                "        \"isState\": \"1\",\n" +
                "        \"sortNo\": \"18\",\n" +
                "        \"describe\": \"\",\n" +
                "        \"examItemInfos\": [\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100344\",\n" +
                "            \"examItemId\": \"97013\",\n" +
                "            \"examItemName\": \"超声\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"甲状腺结节（C-TIRADS分类：2类）\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"甲状腺大小形态可;\\r\\n甲状腺实质回声：不均质，实质内探及数个囊性及囊实性结节，大者左侧叶下段约0.4*0.3cm，边界清，部分内见点状强回声，后伴彗星尾征;CDFI示实质内血流信号未见明显异常。\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"李晓梅\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:55:27\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"李晓梅\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": [\n" +
                "              {\n" +
                "                \"examCheckFileUrl\": \"http://192.168.1.237:8001\\\\wwwroot\\\\MDK\\\\ItemImages\\\\2025032012\\\\a8130080-8223-4216-83d3-58eec7291a5d_1.jpg\",\n" +
                "                \"examCheckFileType\": \"1\",\n" +
                "                \"examCheckFileName\": \"\"\n" +
                "              }\n" +
                "            ]\n" +
                "          }\n" +
                "        ]\n" +
                "      },\n" +
                "      {\n" +
                "        \"feeItemCode\": \"40416\",\n" +
                "        \"feeItemId\": \"40416\",\n" +
                "        \"feeItemName\": \"妇科彩超\",\n" +
                "        \"gender\": \"2\",\n" +
                "        \"isState\": \"1\",\n" +
                "        \"sortNo\": \"19\",\n" +
                "        \"describe\": \"\",\n" +
                "        \"examItemInfos\": [\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100344\",\n" +
                "            \"examItemId\": \"97013\",\n" +
                "            \"examItemName\": \"超声\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"子宫未见明显异常\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"子宫：后位;体积小;形态规则;宫壁回声欠均质;\\r\\n内膜：居中，厚约0.4cm;\\r\\n双侧附件区：气体干扰，显示不清;\\r\\n膀胱：充盈可，内壁光滑，内透声可。\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"李英杰/邓洁\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 13:18:21\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"李英杰/邓洁\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": [\n" +
                "              {\n" +
                "                \"examCheckFileUrl\": \"http://192.168.1.237:8001\\\\wwwroot\\\\MDK\\\\ItemImages\\\\2025032112\\\\81e6130d-5e85-42a7-a81a-3a70930614dc_1.jpg\",\n" +
                "                \"examCheckFileType\": \"1\",\n" +
                "                \"examCheckFileName\": \"\"\n" +
                "              }\n" +
                "            ]\n" +
                "          }\n" +
                "        ]\n" +
                "      },\n" +
                "      {\n" +
                "        \"feeItemCode\": \"40417\",\n" +
                "        \"feeItemId\": \"40417\",\n" +
                "        \"feeItemName\": \"乳腺彩超\",\n" +
                "        \"gender\": \"2\",\n" +
                "        \"isState\": \"1\",\n" +
                "        \"sortNo\": \"20\",\n" +
                "        \"describe\": \"\",\n" +
                "        \"examItemInfos\": [\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100344\",\n" +
                "            \"examItemId\": \"97013\",\n" +
                "            \"examItemName\": \"超声\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"双乳增生\\r\\n双乳结节（右乳增生结节不除外，BI-RADS分类：3类）\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"双侧腺体层内回声紊乱，可见不规则偏低及偏强回声区。\\r\\n右乳腺体层内探及两个低回声结节，大者位于9-10点位约0.7*0.4cm，边界清，内回声欠均质。\\r\\n左乳腺体层内探及多个低回声结节，大者位于12-1点位约0.5*0.3cm，边界清，内回声欠均质。\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"李晓梅\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:55:27\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"李晓梅\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": [\n" +
                "              {\n" +
                "                \"examCheckFileUrl\": \"http://192.168.1.237:8001\\\\wwwroot\\\\MDK\\\\ItemImages\\\\2025032012\\\\7ffaabf2-1321-4ede-8351-6ae6acac1287_1.jpg\",\n" +
                "                \"examCheckFileType\": \"1\",\n" +
                "                \"examCheckFileName\": \"\"\n" +
                "              }\n" +
                "            ]\n" +
                "          }\n" +
                "        ]\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"departType\": \"PACS\",\n" +
                "    \"deptCode\": \"K21\",\n" +
                "    \"deptId\": \"K21\",\n" +
                "    \"deptName\": \"CT\",\n" +
                "    \"summary\": \"\",\n" +
                "    \"summaryTime\": \"\",\n" +
                "    \"state\": \"1\",\n" +
                "    \"feeItemInfos\": [\n" +
                "      {\n" +
                "        \"feeItemCode\": \"40616\",\n" +
                "        \"feeItemId\": \"40616\",\n" +
                "        \"feeItemName\": \"胸部CT平扫\",\n" +
                "        \"gender\": \"2\",\n" +
                "        \"isState\": \"1\",\n" +
                "        \"sortNo\": \"21\",\n" +
                "        \"describe\": \"\",\n" +
                "        \"examItemInfos\": [\n" +
                "          {\n" +
                "            \"rptItemCode\": \"100346\",\n" +
                "            \"examItemId\": \"97015\",\n" +
                "            \"examItemName\": \"CT\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"双肺微小结节，低危，建议随诊\\n考虑肝多发囊肿\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"胸廓对称，双肺纹理清晰，双肺多发小结节，最大结节位于右肺上叶尖段（IM13），为磨玻璃结节，大小约6mm×4mm。段以上支气管通畅。双侧肺门不大，纵隔居中，其内未见肿大淋巴结。未见胸腔积液征象，胸壁软组织未见异常。肝内散在类圆形低密度灶，边界清晰。\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0000\",\n" +
                "            \"examItemOperateName\": \"蒋丰洋/潘迪\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:55:37\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"马举铭\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          }\n" +
                "        ]\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"departType\": \"\",\n" +
                "    \"deptCode\": \"K33\",\n" +
                "    \"deptId\": \"K33\",\n" +
                "    \"deptName\": \"骨密度\",\n" +
                "    \"summary\": \"\",\n" +
                "    \"summaryTime\": \"\",\n" +
                "    \"state\": \"1\",\n" +
                "    \"feeItemInfos\": [\n" +
                "      {\n" +
                "        \"feeItemCode\": \"zsgmd\",\n" +
                "        \"feeItemId\": \"zsgmd\",\n" +
                "        \"feeItemName\": \"骨密度（赠）\",\n" +
                "        \"gender\": \"2\",\n" +
                "        \"isState\": \"1\",\n" +
                "        \"sortNo\": \"22\",\n" +
                "        \"describe\": \"\",\n" +
                "        \"examItemInfos\": [\n" +
                "          {\n" +
                "            \"rptItemCode\": \"zsgmd\",\n" +
                "            \"examItemId\": \"zsgmd\",\n" +
                "            \"examItemName\": \"是否检查\",\n" +
                "            \"examItemValue\": \"\",\n" +
                "            \"examItemSummary\": \"是\",\n" +
                "            \"unit\": \"\",\n" +
                "            \"rangeMaxValue\": \"\",\n" +
                "            \"rangeMinValue\": \"\",\n" +
                "            \"rangeValue\": null,\n" +
                "            \"danger\": \"2\",\n" +
                "            \"examItemView\": \"是\",\n" +
                "            \"examItemNote\": \"\",\n" +
                "            \"examItemLisTag\": \"\",\n" +
                "            \"examItemOperateId\": \"U0050\",\n" +
                "            \"examItemOperateName\": \"徐萍\",\n" +
                "            \"examItemOperateTime\": \"2025-03-20 09:27:24\",\n" +
                "            \"examItemSevereLevelId\": \"\",\n" +
                "            \"examItemSevereLevelName\": \"\",\n" +
                "            \"examItemSignId\": \"\",\n" +
                "            \"examItemSignName\": \"徐萍\",\n" +
                "            \"examItemSignPic\": \"\",\n" +
                "            \"examItemCheckUrls\": []\n" +
                "          }\n" +
                "        ]\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "]";
        List<DeptInfoRequest> requests= JSONObject.parseArray(json, DeptInfoRequest.class);
        for(DeptInfoRequest req:requests){
            resetNonLisDeptData(req);
        }
        System.out.println(JSONObject.toJSONString(requests));
    }

    private static boolean checkExamItemMatchKey(String examItemName,String examItemSummary) {
        if (examItemName.contains("既往史")
                || examItemName.contains("烟酒嗜好")
                || examItemName.contains("体育运动")
                || examItemName.contains("家务劳动")
                || examItemName.contains("一般情况")
                || examItemName.contains("职业")
                || examItemName.contains("文化程度")
                || examItemName.contains("是否")
                || examItemName.contains("婚育史")
                || examItemName.contains("其他")
                || examItemSummary.contains("未见明显异常")
                || examItemSummary.contains("未查")
                || examItemSummary.contains("规律")
                || examItemSummary.contains("正常")
                || examItemSummary.equals("-")
                || examItemSummary.equals("/")
                || examItemSummary.equals("否")
                || examItemSummary.equals("是")
                || examItemSummary.equals("随诊")) {
            return true;
        } else {
            return false;
        }
    }

    private static boolean checkExamItemSummaryMatchKey(String examItemName, String examItemSummary) {
        if (examItemSummary.equals("无")
                || examItemSummary.equals("无；")
                || examItemSummary.equals("无;")
                || examItemSummary.contains("未见明显异常")
                || examItemSummary.contains("未查")
                || examItemSummary.contains("规律")
                || examItemSummary.equals("全腹未见异常")
                || examItemSummary.equals("-")
                || examItemSummary.equals("/")
                || examItemSummary.equals("否")
                || examItemSummary.equals("是")
                || examItemSummary.equals("随诊")
                || examItemSummary.equals("光滑")
                || examItemSummary.equals("无上皮内瘤变")
                || examItemSummary.contains("正常")
                || examItemName.contains("烟酒嗜好")
                || examItemName.contains("体育运动")
                || examItemName.contains("家务劳动")
                || examItemName.contains("一般情况")
                || examItemName.contains("职业")
                || examItemName.contains("文化程度")
                || examItemName.contains("是否")
                || examItemName.contains("婚育史")
                || examItemName.contains("其他")
                || NumberUtil.isNumber(examItemSummary)
        ) {
            return true;
        }
        return false;
    }
}


