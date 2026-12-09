package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.hjk.init.hems.hemsinterface.domain.bo.SyncUserDictRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpDictUser;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpDictUserHospital;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictVO;
import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpDictUserHospitalMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpDictUserMapper;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.ExamDataService;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@Profile({"shijitan", "shijitan-dev"})
public class KangpingUserDictSyncService {
    private static final int PAGE_SIZE = 20;
    private static final int DEFAULT_BATCH_SIZE = 1000;
    private static final int DEFAULT_ROLE_ID = 10;
    private static final String DEFAULT_PASSWORD = "111111";

    private final ExamDataService examDataService;
    private final KpDictUserMapper userMapper;
    private final KpDictUserHospitalMapper userHospitalMapper;
    private final TransactionTemplate transactionTemplate;

    @Value("${shijitan.user-dict-sync.batch-size:1000}")
    private int batchSize = DEFAULT_BATCH_SIZE;

    @Value("${hospital.operateName:主检系统}")
    private String operateName;

    public KangpingUserDictSyncService(ExamDataService examDataService,
                                       KpDictUserMapper userMapper,
                                       KpDictUserHospitalMapper userHospitalMapper,
                                       TransactionTemplate transactionTemplate) {
        this.examDataService = examDataService;
        this.userMapper = userMapper;
        this.userHospitalMapper = userHospitalMapper;
        this.transactionTemplate = transactionTemplate;
    }

    public synchronized void syncUserDict() {
        syncRows(fetchAllPages());
    }

    public synchronized List<UserDictVO> queryUsers(String userCode, String userName) {
        validateFilter(userCode, userName);
        return fetchAllPages().stream()
                .filter(row -> matches(row, userCode, userName))
                .collect(Collectors.toList());
    }

    public synchronized List<UserDictVO> syncUsers(String userCode, String userName) {
        List<UserDictVO> matches = queryUsers(userCode, userName);
        if (!matches.isEmpty()) {
            syncRows(matches);
        }
        return matches;
    }

    private void syncRows(List<UserDictVO> rows) {
        if (batchSize < 1) {
            throw new IllegalStateException("shijitan.user-dict-sync.batch-size 必须大于 0");
        }
        Map<String, UserAggregate> aggregates = aggregate(rows);
        List<UserAggregate> validUsers = new ArrayList<>();
        int skipped = 0;
        for (UserAggregate user : aggregates.values()) {
            if (user.valid) {
                validUsers.add(user);
            } else {
                skipped++;
                log.warn("用户字典存在冲突字段，跳过同步 userCode={}", user.userCode);
            }
        }

        int synced = 0;
        int failed = 0;
        for (int start = 0; start < validUsers.size(); start += batchSize) {
            int end = Math.min(start + batchSize, validUsers.size());
            List<UserAggregate> batch = validUsers.subList(start, end);
            try {
                BatchResult result = transactionTemplate.execute(status -> persistBatch(batch));
                if (result != null) {
                    synced += result.synced;
                    skipped += result.skipped;
                }
            } catch (RuntimeException failure) {
                failed += batch.size();
                log.error("用户字典批次落库失败 start={} end={} errorType={}",
                        start, end, failure.getClass().getSimpleName());
            }
        }
        log.info("世纪坛用户字典同步完成，拉取行数={}，去重用户数={}，每批上限={}，同步数={}，跳过数={}，失败数={}",
                rows.size(), aggregates.size(), batchSize, synced, skipped, failed);
    }

    private BatchResult persistBatch(List<UserAggregate> batch) {
        List<String> codes = batch.stream().map(user -> user.userCode).collect(Collectors.toList());
        List<KpDictUser> candidates = userMapper.selectSyncCandidates(codes);
        Map<String, KpDictUser> byThirdCode = new LinkedHashMap<>();
        Map<String, KpDictUser> byLoginName = new LinkedHashMap<>();
        for (KpDictUser candidate : candidates) {
            if (StringUtils.hasText(candidate.getThirdIdUser())) {
                byThirdCode.putIfAbsent(candidate.getThirdIdUser(), candidate);
            }
            if (StringUtils.hasText(candidate.getLoginName())) {
                byLoginName.putIfAbsent(candidate.getLoginName(), candidate);
            }
        }

        List<KpDictUser> inserts = new ArrayList<>();
        List<KpDictUser> updates = new ArrayList<>();
        Map<String, Set<String>> initializeHospitals = new LinkedHashMap<>();
        int skipped = 0;
        for (UserAggregate user : batch) {
            KpDictUser existing = byThirdCode.get(user.userCode);
            KpDictUser loginOwner = byLoginName.get(user.userCode);
            if (loginOwner != null && (existing == null || !loginOwner.getIdUser().equals(existing.getIdUser()))) {
                skipped++;
                log.warn("用户登录名已被其他用户使用，跳过同步 userCode={}", user.userCode);
                continue;
            }
            if (existing == null) {
                KpDictUser created = newUser(user);
                inserts.add(created);
                initializeHospitals.put(user.userCode, user.hospitalCodes);
                byLoginName.put(user.userCode, created);
                continue;
            }
            existing.setUserName(user.userName);
            existing.setState("1".equals(user.state) ? "1" : "0");
            if (!Integer.valueOf(1).equals(existing.getHospitalInitialized())) {
                existing.setHospitalInitialized(1);
                initializeHospitals.put(user.userCode, user.hospitalCodes);
            }
            updates.add(existing);
        }

        if (!updates.isEmpty()) {
            userMapper.batchUpdate(updates);
        }
        if (!inserts.isEmpty()) {
            userMapper.batchInsert(inserts);
        }
        if (!initializeHospitals.isEmpty()) {
            initializeHospitalLinks(initializeHospitals, codes);
        }
        return new BatchResult(batch.size() - skipped, skipped);
    }

    private void initializeHospitalLinks(Map<String, Set<String>> hospitalsByCode, List<String> allCodes) {
        Map<String, KpDictUser> usersByCode = userMapper.selectSyncCandidates(allCodes).stream()
                .filter(user -> StringUtils.hasText(user.getThirdIdUser()))
                .collect(Collectors.toMap(KpDictUser::getThirdIdUser, user -> user, (first, ignored) -> first));
        List<Integer> userIds = new ArrayList<>();
        List<KpDictUserHospital> relations = new ArrayList<>();
        for (Map.Entry<String, Set<String>> entry : hospitalsByCode.entrySet()) {
            KpDictUser user = usersByCode.get(entry.getKey());
            if (user == null || user.getIdUser() == null) {
                throw new IllegalStateException("用户落库后未能按人员编码读取主键");
            }
            userIds.add(user.getIdUser());
            for (String hospitalCode : entry.getValue()) {
                KpDictUserHospital relation = new KpDictUserHospital();
                relation.setIdUser(user.getIdUser());
                relation.setHospitalCode(hospitalCode);
                relation.setIdOperate(-2);
                relation.setOperateName(operateName);
                relation.setOperateTime(new java.util.Date());
                relations.add(relation);
            }
        }
        if (!userIds.isEmpty()) {
            userHospitalMapper.deleteByUserIds(userIds);
        }
        if (!relations.isEmpty()) {
            userHospitalMapper.insertBatch(relations);
        }
    }

    private KpDictUser newUser(UserAggregate user) {
        KpDictUser created = new KpDictUser();
        created.setUserName(user.userName);
        created.setLoginName(user.userCode);
        created.setLoginPassword(md5Password(DEFAULT_PASSWORD));
        created.setIdRole(DEFAULT_ROLE_ID);
        created.setState("1".equals(user.state) ? "1" : "0");
        created.setIdOperate(-1);
        created.setOperateName(operateName);
        created.setOperateTime(DateUtil8.getNowTime_EN());
        created.setNote("系统同步");
        created.setSuperUser("0");
        created.setThirdIdUser(user.userCode);
        created.setHospitalInitialized(1);
        return created;
    }

    private List<UserDictVO> fetchAllPages() {
        List<UserDictVO> rows = new ArrayList<>();
        for (int pageNum = 1; ; pageNum++) {
            SyncUserDictRequestParam request = new SyncUserDictRequestParam();
            request.setPageNum(pageNum);
            request.setPageSize(PAGE_SIZE);
            ThirdApiResponse<UserDictRspVO> response = examDataService.queryUserInfo(request);
            if (response == null || response.getCode() == null || response.getCode() != 200
                    || response.getRsp() == null) {
                throw new SecurityFailure(502, "KANGPING_USER_SYNC_FAILED", "体软用户字典分页查询失败");
            }
            List<UserDictVO> page = response.getRsp().getRows();
            if (page != null) {
                rows.addAll(page);
            }
            int pageTotal = parsePageTotal(response.getRsp().getPageTotal());
            if (pageNum >= pageTotal/PAGE_SIZE +1) {
                return rows;
            }
        }
    }

    private int parsePageTotal(String value) {
        if (!StringUtils.hasText(value)) {
            throw new SecurityFailure(502, "KANGPING_USER_SYNC_FAILED", "体软用户字典分页信息缺失");
        }
        try {
            int pageTotal = Integer.parseInt(value.trim());
            if (pageTotal < 0) {
                throw new NumberFormatException("pageTotal must not be negative");
            }
            return pageTotal;
        } catch (NumberFormatException failure) {
            throw new SecurityFailure(502, "KANGPING_USER_SYNC_FAILED", "体软用户字典分页信息无效");
        }
    }

    private Map<String, UserAggregate> aggregate(List<UserDictVO> rows) {
        Map<String, UserAggregate> users = new LinkedHashMap<>();
        for (UserDictVO row : rows) {
            if (row == null || !StringUtils.hasText(row.getUserCode())) {
                continue;
            }
            String userCode = row.getUserCode().trim();
            UserAggregate user = users.computeIfAbsent(userCode, UserAggregate::new);
            user.add(row);
        }
        return users;
    }

    private boolean matches(UserDictVO row, String userCode, String userName) {
        if (row == null) {
            return false;
        }
        return (!StringUtils.hasText(userCode) || userCode.trim().equals(trim(row.getUserCode())))
                && (!StringUtils.hasText(userName) || userName.trim().equals(trim(row.getUserName())));
    }

    private void validateFilter(String userCode, String userName) {
        if (!StringUtils.hasText(userCode) && !StringUtils.hasText(userName)) {
            throw new IllegalArgumentException("userCode 和 userName 至少填写一个");
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String md5Password(String password) {
        try {
            return new BigInteger(1, MessageDigest.getInstance("MD5").digest(password.getBytes()))
                    .toString(16);
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException("MD5 is unavailable", failure);
        }
    }

    private static class BatchResult {
        private final int synced;
        private final int skipped;

        private BatchResult(int synced, int skipped) {
            this.synced = synced;
            this.skipped = skipped;
        }
    }

    private static class UserAggregate {
        private final String userCode;
        private final Set<String> names = new LinkedHashSet<>();
        private final Set<String> states = new LinkedHashSet<>();
        private final Set<String> hospitalCodes = new LinkedHashSet<>();
        private String userName;
        private String state;
        private boolean valid = true;

        private UserAggregate(String userCode) {
            this.userCode = userCode;
        }

        private void add(UserDictVO row) {
            if (StringUtils.hasText(row.getUserName())) {
                names.add(row.getUserName().trim());
            }
            if (StringUtils.hasText(row.getState())) {
                states.add(row.getState().trim());
            }
            if (StringUtils.hasText(row.getHospitalCode())) {
                hospitalCodes.add(row.getHospitalCode().trim());
            }
            valid = names.size() <= 1 && states.size() <= 1;
            userName = names.isEmpty() ? userCode : names.iterator().next();
            state = states.isEmpty() ? "1" : states.iterator().next();
        }
    }
}
