package cn.niter.forum.api;

import cn.niter.forum.dto.ResultDTO;
import cn.niter.forum.dto.ThumbDTO;
import cn.niter.forum.dto.UserDTO;
import cn.niter.forum.enums.LikeTypeEnum;
import cn.niter.forum.service.LikeService;
import cn.niter.forum.vo.ThumbVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.servlet.http.HttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link LikeApi} 功能测试（点赞/收藏接口）。
 * <p>验证控制器将登录用户写入 {@code ThumbDTO} 并正确委托给 {@code LikeService}，不加载 Spring 上下文。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("LikeApi 功能测试（点赞/收藏接口）")
class LikeApiTest {

    @Mock
    private LikeService likeService;
    @Mock
    private HttpServletRequest request;

    @InjectMocks
    private LikeApi likeApi;

    private UserDTO loginUser;

    @BeforeEach
    void setUp() {
        loginUser = new UserDTO();
        loginUser.setId(1L);
        loginUser.setName("tester");
    }

    private ThumbVO buildVO() {
        ThumbVO vo = new ThumbVO();
        vo.setTargetId(100L);
        vo.setType(LikeTypeEnum.TALK.getType());
        return vo;
    }

    @Test
    @DisplayName("新增收藏：将登录用户与时间写入 ThumbDTO 并交给 LikeService")
    void insert_propagatesLoginUserAndDelegates() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);
        ResultDTO ok = ResultDTO.okOf("点赞/收藏成功！");
        when(likeService.insert(any(ThumbDTO.class))).thenReturn(ok);

        Object result = likeApi.insert(request, buildVO());

        assertSame(ok, result);
        ArgumentCaptor<ThumbDTO> captor = ArgumentCaptor.forClass(ThumbDTO.class);
        verify(likeService).insert(captor.capture());
        ThumbDTO sent = captor.getValue();
        assertEquals(100L, sent.getTargetId().longValue());
        assertEquals(LikeTypeEnum.TALK.getType(), sent.getType());
        assertSame(loginUser, sent.getUser());
        assertNotNull(sent.getGmtCreate());
        assertEquals(sent.getGmtCreate(), sent.getGmtModified());
    }

    @Test
    @DisplayName("取消收藏：将登录用户写入 ThumbDTO 并交给 LikeService")
    void remove_propagatesLoginUserAndDelegates() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);
        ResultDTO ok = ResultDTO.okOf("恭喜您，成功移除1条收藏！");
        when(likeService.remove(any(ThumbDTO.class))).thenReturn(ok);

        Object result = likeApi.removeLikeById(request, buildVO());

        assertSame(ok, result);
        ArgumentCaptor<ThumbDTO> captor = ArgumentCaptor.forClass(ThumbDTO.class);
        verify(likeService).remove(captor.capture());
        ThumbDTO sent = captor.getValue();
        assertEquals(100L, sent.getTargetId().longValue());
        assertSame(loginUser, sent.getUser());
    }
}
