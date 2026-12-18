package com.hxf.exambackend01.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hxf.exambackend01.dto.OperationLogQueryDTO;
import com.hxf.exambackend01.entity.OperationLog;
import com.hxf.exambackend01.entity.SysUser;
import com.hxf.exambackend01.mapper.OperationLogMapper;
import com.hxf.exambackend01.mapper.SysUserMapper;
import com.hxf.exambackend01.service.OperationLogService;
import com.hxf.exambackend01.util.SecurityUtil;
import com.hxf.exambackend01.vo.OperationLogVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OperationLogServiceImpl implements OperationLogService {

    private final OperationLogMapper operationLogMapper;
    private final SysUserMapper sysUserMapper;

    public OperationLogServiceImpl(OperationLogMapper operationLogMapper, SysUserMapper sysUserMapper) {
        this.operationLogMapper = operationLogMapper;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public void record(String module, String action) {
        record(module, action, null, null);
    }

    @Override
    public void record(String module, String action, String target, String detail) {
        OperationLog log = new OperationLog();
        String username = SecurityUtil.currentUsername();
        String operatorName = "系统";
        if (StringUtils.hasText(username)) {
            operatorName = username;
            SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getUsername, username)
                    .last("limit 1"));
            if (user != null) {
                log.setOperatorId(user.getId());
                if (StringUtils.hasText(user.getRealName())) {
                    operatorName = user.getRealName();
                }
            }
        }
        log.setOperatorName(operatorName);
        log.setModule(module);
        log.setAction(action);
        log.setTarget(StringUtils.hasText(target) ? target : currentTarget());
        log.setDetail(detail);
        log.setIp(currentIp());
        log.setCreatedAt(LocalDateTime.now());
        operationLogMapper.insert(log);
    }

    @Override
    public Page<OperationLogVO> page(OperationLogQueryDTO query) {
        int pageNum = query == null || query.getPageNum() == null ? 1 : query.getPageNum();
        int pageSize = query == null || query.getPageSize() == null ? 10 : query.getPageSize();
        Page<OperationLog> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        if (query != null && StringUtils.hasText(query.getModule())) {
            wrapper.eq(OperationLog::getModule, query.getModule());
        }
        if (query != null && StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(OperationLog::getOperatorName, keyword)
                    .or().like(OperationLog::getModule, keyword)
                    .or().like(OperationLog::getAction, keyword)
                    .or().like(OperationLog::getTarget, keyword)
                    .or().like(OperationLog::getDetail, keyword));
        }
        wrapper.orderByDesc(OperationLog::getCreatedAt).orderByDesc(OperationLog::getId);
        Page<OperationLog> logPage = operationLogMapper.selectPage(page, wrapper);

        Page<OperationLogVO> voPage = new Page<>(logPage.getCurrent(), logPage.getSize(), logPage.getTotal());
        List<OperationLogVO> records = logPage.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());
        voPage.setRecords(records);
        return voPage;
    }

    private OperationLogVO toVO(OperationLog log) {
        OperationLogVO vo = new OperationLogVO();
        vo.setId(log.getId());
        vo.setOperatorId(log.getOperatorId());
        vo.setOperatorName(log.getOperatorName());
        vo.setModule(log.getModule());
        vo.setAction(log.getAction());
        vo.setTarget(log.getTarget());
        vo.setDetail(log.getDetail());
        vo.setIp(log.getIp());
        vo.setCreatedAt(log.getCreatedAt());
        return vo;
    }

    private String currentTarget() {
        HttpServletRequest request = currentRequest();
        return request == null ? null : request.getMethod() + " " + request.getRequestURI();
    }

    private String currentIp() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (StringUtils.hasText(realIp)) {
            return realIp;
        }
        String ip = request.getRemoteAddr();
        return "0:0:0:0:0:0:0:1".equals(ip) ? "127.0.0.1" : ip;
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }
}
