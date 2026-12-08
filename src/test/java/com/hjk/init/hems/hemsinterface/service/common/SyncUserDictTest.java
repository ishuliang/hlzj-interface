package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictVO;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictUserMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class SyncUserDictTest {

    private SyncUserDict syncUserDict;

    @Mock
    private DictUserMapper dictUserMapper;

    @Mock
    private SyncExamDataMapper syncExamDataMapper;

    @Before
    public void setUp() {
        syncUserDict = new SyncUserDict();
        ReflectionTestUtils.setField(syncUserDict, "dictUserMapper", dictUserMapper);
        ReflectionTestUtils.setField(syncUserDict, "syncExamDataMapper", syncExamDataMapper);
    }

    @Test
    public void shouldSyncPositionTypeWhenInsertingNewUser() {
        UserDictVO user = new UserDictVO();
        user.setUserCode("U001");
        user.setUserName("张三");
        user.setLoginName("zhangsan");
        user.setState("1");
        user.setPositionType("主任医师");

        when(syncExamDataMapper.queryUserDictList()).thenReturn(Collections.singletonList(user));
        when(dictUserMapper.queryDictUserByThirdIdUser("U001")).thenReturn(null);

        syncUserDict.execute();

        ArgumentCaptor<DictUser> captor = ArgumentCaptor.forClass(DictUser.class);
        verify(dictUserMapper).insertSelective(captor.capture());
        assertEquals("主任医师", captor.getValue().getPositionType());
        assertEquals("U001", captor.getValue().getThirdIdUser());
    }

    @Test
    public void shouldSyncPositionTypeWhenUpdatingExistingUser() {
        UserDictVO user = new UserDictVO();
        user.setUserCode("U002");
        user.setUserName("李四");
        user.setLoginName("lisi");
        user.setState("2");
        user.setPositionType("护士长");

        DictUser existing = new DictUser();
        existing.setIdUser(2);
        existing.setThirdIdUser("U002");

        when(syncExamDataMapper.queryUserDictList()).thenReturn(Collections.singletonList(user));
        when(dictUserMapper.queryDictUserByThirdIdUser("U002")).thenReturn(existing);

        syncUserDict.execute();

        ArgumentCaptor<DictUser> captor = ArgumentCaptor.forClass(DictUser.class);
        verify(dictUserMapper).updateByPrimaryKey(captor.capture());
        assertEquals("护士长", captor.getValue().getPositionType());
        assertEquals("0", captor.getValue().getIsState());
    }

    @Test
    public void shouldBindThirdIdUserToDefaultAdminInsteadOfInsertingDuplicate() {
        UserDictVO user = new UserDictVO();
        user.setUserCode("1");
        user.setUserName("管理员");
        user.setLoginName("admin");
        user.setState("1");

        DictUser localAdmin = new DictUser();
        localAdmin.setIdUser(1);
        localAdmin.setLoginName("admin");

        when(syncExamDataMapper.queryUserDictList()).thenReturn(Collections.singletonList(user));
        when(dictUserMapper.queryDictUserByThirdIdUser("1")).thenReturn(null);
        when(dictUserMapper.queryUnboundDictUserByLoginName("admin")).thenReturn(Collections.singletonList(localAdmin));

        syncUserDict.execute();

        ArgumentCaptor<DictUser> captor = ArgumentCaptor.forClass(DictUser.class);
        verify(dictUserMapper).updateByPrimaryKeySelective(captor.capture());
        assertEquals(Integer.valueOf(1), captor.getValue().getIdUser());
        assertEquals("1", captor.getValue().getThirdIdUser());
        // 只回填 thirdIdUser，其余字段保持 null，不会被覆盖
        assertEquals(null, captor.getValue().getUsername());
        verify(dictUserMapper, never()).insertSelective(any(DictUser.class));
    }

    @Test
    public void shouldInsertAdminWhenNoUnboundLocalAdminExists() {
        UserDictVO user = new UserDictVO();
        user.setUserCode("1");
        user.setUserName("管理员");
        user.setLoginName("admin");
        user.setState("1");

        when(syncExamDataMapper.queryUserDictList()).thenReturn(Collections.singletonList(user));
        when(dictUserMapper.queryDictUserByThirdIdUser("1")).thenReturn(null);
        when(dictUserMapper.queryUnboundDictUserByLoginName("admin")).thenReturn(Collections.emptyList());

        syncUserDict.execute();

        verify(dictUserMapper).insertSelective(any(DictUser.class));
        verify(dictUserMapper, never()).updateByPrimaryKeySelective(any(DictUser.class));
    }

    @Test
    public void shouldNotLookUpUnboundUserForNonAdminLoginName() {
        UserDictVO user = new UserDictVO();
        user.setUserCode("U003");
        user.setUserName("王五");
        user.setLoginName("wangwu");
        user.setState("1");

        when(syncExamDataMapper.queryUserDictList()).thenReturn(Collections.singletonList(user));
        when(dictUserMapper.queryDictUserByThirdIdUser("U003")).thenReturn(null);

        syncUserDict.execute();

        verify(dictUserMapper, never()).queryUnboundDictUserByLoginName(any());
        verify(dictUserMapper).insertSelective(any(DictUser.class));
    }
}
