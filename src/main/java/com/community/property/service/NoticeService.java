package com.community.property.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.community.property.common.PageResult;
import com.community.property.entity.Notice;
import com.community.property.enums.NoticeType;
import com.community.property.mapper.NoticeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内通知（演示环境以站内消息代替微信服务通知）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NoticeService {

    private final NoticeMapper noticeMapper;

    public void push(Long receiverId, NoticeType type, String title, String content, Long bizId) {
        if (receiverId == null) {
            return;
        }
        Notice notice = new Notice();
        notice.setReceiverId(receiverId);
        notice.setType(type.name());
        notice.setTitle(title);
        notice.setContent(content);
        notice.setBizId(bizId);
        notice.setReadFlag(0);
        notice.setCreatedAt(LocalDateTime.now());
        noticeMapper.insert(notice);
    }

    public void pushAll(List<Long> receiverIds, NoticeType type, String title, String content, Long bizId) {
        receiverIds.stream().distinct().forEach(id -> push(id, type, title, content, bizId));
    }

    public PageResult<Notice> page(Long receiverId, boolean unreadOnly, long page, long size) {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<Notice>()
                .eq(Notice::getReceiverId, receiverId)
                .eq(unreadOnly, Notice::getReadFlag, 0)
                .orderByDesc(Notice::getCreatedAt);
        Page<Notice> result = noticeMapper.selectPage(Page.of(page, size), wrapper);
        return PageResult.of(result);
    }

    public long unreadCount(Long receiverId) {
        return noticeMapper.selectCount(new LambdaQueryWrapper<Notice>()
                .eq(Notice::getReceiverId, receiverId)
                .eq(Notice::getReadFlag, 0));
    }

    public void markRead(Long receiverId, Long noticeId) {
        Notice notice = noticeMapper.selectById(noticeId);
        if (notice != null && receiverId.equals(notice.getReceiverId())) {
            notice.setReadFlag(1);
            noticeMapper.updateById(notice);
        }
    }

    /**
     * 当日是否已推送过同一业务类型的通知，避免定时任务重复提醒
     */
    public boolean existsToday(Long receiverId, NoticeType type, Long bizId) {
        Long count = noticeMapper.selectCount(new LambdaQueryWrapper<Notice>()
                .eq(Notice::getReceiverId, receiverId)
                .eq(Notice::getType, type.name())
                .eq(bizId != null, Notice::getBizId, bizId)
                .ge(Notice::getCreatedAt, LocalDateTime.now().toLocalDate().atStartOfDay()));
        return count != null && count > 0;
    }
}
