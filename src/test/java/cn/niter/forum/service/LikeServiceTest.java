package cn.niter.forum.service;

import cn.niter.forum.dto.ResultDTO;
import cn.niter.forum.dto.ThumbDTO;
import cn.niter.forum.dto.UserDTO;
import cn.niter.forum.enums.LikeTypeEnum;
import cn.niter.forum.exception.CustomizeErrorCode;
import cn.niter.forum.exception.CustomizeException;
import cn.niter.forum.mapper.CommentMapper;
import cn.niter.forum.mapper.NotificationMapper;
import cn.niter.forum.mapper.QuestionMapper;
import cn.niter.forum.mapper.TalkExtMapper;
import cn.niter.forum.mapper.TalkMapper;
import cn.niter.forum.mapper.ThumbExtMapper;
import cn.niter.forum.mapper.ThumbMapper;
import cn.niter.forum.model.Talk;
import cn.niter.forum.model.Thumb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link LikeService} 功能测试（点赞/收藏的 Thumb 业务逻辑）。
 * <p>由于项目没有独立的 ThumbApi，点赞/收藏（Thumb）的核心计数逻辑均位于此 Service，
 * 这里通过 Mockito 隔离全部 Mapper，覆盖参数校验、说说点赞计数、重复点赞与取消收藏等关键路径，
 * 不加载 Spring 上下文。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("LikeService 功能测试（点赞/收藏 Thumb 业务逻辑）")
class LikeServiceTest {

    @Mock
    private ThumbMapper thumbMapper;
    @Mock
    private CommentMapper commentMapper;
    @Mock
    private ThumbExtMapper thumbExtMapper;
    @Mock
    private NotificationMapper notificationMapper;
    @Mock
    private QuestionMapper questionMapper;
    @Mock
    private TalkMapper talkMapper;
    @Mock
    private TalkExtMapper talkExtMapper;

    @InjectMocks
    private LikeService likeService;

    private ThumbDTO talkThumb;

    @BeforeEach
    void setUp() {
        UserDTO user = new UserDTO();
        user.setId(1L);
        user.setName("tester");
        talkThumb = new ThumbDTO();
        talkThumb.setTargetId(100L);
        talkThumb.setType(LikeTypeEnum.TALK.getType());
        talkThumb.setUser(user);
    }

    @Test
    @DisplayName("点赞-目标 id 为空：抛出 TARGET_PARAM_NOT_FOUND")
    void insert_nullTargetId_throws() {
        ThumbDTO dto = new ThumbDTO();
        dto.setType(LikeTypeEnum.TALK.getType());
        dto.setUser(talkThumb.getUser());

        CustomizeException ex = assertThrows(CustomizeException.class, () -> likeService.insert(dto));
        assertEquals(CustomizeErrorCode.TARGET_PARAM_NOT_FOUND.getCode(), ex.getCode());
        verifyZeroInteractions(thumbMapper);
    }

    @Test
    @DisplayName("点赞-类型非法：抛出 TYPE_PARAM_WRONG")
    void insert_invalidType_throws() {
        ThumbDTO dto = new ThumbDTO();
        dto.setTargetId(100L);
        dto.setType(99);
        dto.setUser(talkThumb.getUser());

        CustomizeException ex = assertThrows(CustomizeException.class, () -> likeService.insert(dto));
        assertEquals(CustomizeErrorCode.TYPE_PARAM_WRONG.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("点赞说说-成功：写入点赞记录、增加计数并通知作者")
    void insert_talkLike_success() {
        Talk dbTalk = new Talk();
        dbTalk.setId(100L);
        dbTalk.setCreator(2L); // 与点赞人不同，会生成通知
        when(talkMapper.selectByPrimaryKey(100L)).thenReturn(dbTalk);
        when(thumbMapper.selectByExample(any())).thenReturn(new ArrayList<>());

        Object result = likeService.insert(talkThumb);

        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(200, resultDTO.getCode().intValue());
        assertEquals("喜欢成功！", resultDTO.getMessage());
        verify(thumbMapper).insert(any(Thumb.class));                        // 已写入点赞记录
        verify(talkExtMapper).updateByPrimaryKeySelective(any(Talk.class));  // 已增加说说点赞计数
        verify(notificationMapper).insert(any());                            // 已通知作者
    }

    @Test
    @DisplayName("点赞说说-重复点赞：返回不可重复点赞且不写入")
    void insert_talkLike_duplicate() {
        Talk dbTalk = new Talk();
        dbTalk.setId(100L);
        dbTalk.setCreator(2L);
        when(talkMapper.selectByPrimaryKey(100L)).thenReturn(dbTalk);
        when(thumbMapper.selectByExample(any())).thenReturn(Collections.singletonList(new Thumb()));

        Object result = likeService.insert(talkThumb);

        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(CustomizeErrorCode.CAN_NOT_LIKE_QUESTION_AGAIN.getCode(), resultDTO.getCode());
        verify(thumbMapper, never()).insert(any(Thumb.class));
        verify(talkExtMapper, never()).updateByPrimaryKeySelective(any());
    }

    @Test
    @DisplayName("点赞说说-说说不存在：抛出 TALK_NOT_FOUND")
    void insert_talkLike_talkNotFound() {
        when(talkMapper.selectByPrimaryKey(100L)).thenReturn(null);

        CustomizeException ex = assertThrows(CustomizeException.class, () -> likeService.insert(talkThumb));
        assertEquals(CustomizeErrorCode.TALK_NOT_FOUND.getCode(), ex.getCode());
        verify(thumbMapper, never()).insert(any(Thumb.class));
    }

    @Test
    @DisplayName("取消收藏-成功：删除点赞并对说说计数减一")
    void remove_talk_success() {
        when(thumbMapper.deleteByExample(any())).thenReturn(1);

        Object result = likeService.remove(talkThumb);

        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(200, resultDTO.getCode().intValue());
        verify(talkExtMapper).updateByPrimaryKeySelective(any(Talk.class));
    }

    @Test
    @DisplayName("取消收藏-无可移除：返回错误且不更新计数")
    void remove_nothing() {
        when(thumbMapper.deleteByExample(any())).thenReturn(0);

        Object result = likeService.remove(talkThumb);

        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(5000, resultDTO.getCode().intValue());
        verify(talkExtMapper, never()).updateByPrimaryKeySelective(any());
    }

    @Test
    @DisplayName("查询点赞：返回匹配记录数量")
    void queryLike_returnsCount() {
        when(thumbMapper.selectByExample(any())).thenReturn(Arrays.asList(new Thumb(), new Thumb()));

        int count = likeService.queryLike(100L, LikeTypeEnum.TALK.getType(), 1L);

        assertEquals(2, count);
    }
}
