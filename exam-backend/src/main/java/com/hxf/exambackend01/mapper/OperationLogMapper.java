package com.hxf.exambackend01.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hxf.exambackend01.entity.OperationLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OperationLogMapper extends BaseMapper<OperationLog> {
}
