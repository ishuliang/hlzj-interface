package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.hjk.init.hems.hemsinterface.domain.bo.SyncUserDictRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictVO;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpDictUserHospitalMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpDictUserMapper;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.support.TransactionTemplate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class KangpingUserDictSyncServiceTest {
    @Test
    public void continuesAfterEmptyPageUntilPageNumReachesPageTotal() {
        ExamDataService examDataService = mock(ExamDataService.class);
        when(examDataService.queryUserInfo(org.mockito.Matchers.any(SyncUserDictRequestParam.class)))
                .thenReturn(response(1, "2", Collections.<UserDictVO>emptyList()),
                        response(2, "2", Collections.singletonList(user("U001", "医生"))));
        KangpingUserDictSyncService service = new KangpingUserDictSyncService(
                examDataService, mock(KpDictUserMapper.class), mock(KpDictUserHospitalMapper.class),
                mock(TransactionTemplate.class));

        List<UserDictVO> users = service.queryUsers("U001", null);

        ArgumentCaptor<SyncUserDictRequestParam> requests = ArgumentCaptor.forClass(SyncUserDictRequestParam.class);
        verify(examDataService, times(2)).queryUserInfo(requests.capture());
        assertThat(requests.getAllValues()).extracting(SyncUserDictRequestParam::getPageNum).containsExactly(1, 2);
        assertThat(users).extracting(UserDictVO::getUserCode).containsExactly("U001");
    }

    private KangPingResponse<UserDictRspVO> response(int pageNum, String pageTotal, List<UserDictVO> rows) {
        UserDictRspVO page = new UserDictRspVO();
        page.setPageNum(pageNum);
        page.setPageTotal(pageTotal);
        page.setRows(rows);
        KangPingResponse<UserDictRspVO> response = new KangPingResponse<>();
        response.setCode(200);
        response.setRsp(page);
        return response;
    }

    private UserDictVO user(String userCode, String userName) {
        UserDictVO user = new UserDictVO();
        user.setUserCode(userCode);
        user.setUserName(userName);
        return user;
    }
}
